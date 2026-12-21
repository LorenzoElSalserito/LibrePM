package com.lorenzodm.librepm.service.suite;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.core.entity.SuitePeer;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.service.suite.lan.LanAddresses;
import com.lorenzodm.librepm.service.suite.lan.SelfSignedCertificate;
import org.springframework.stereotype.Component;

import javax.net.ssl.*;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * Calls to the other app of the suite. On this computer plain HTTP on loopback; on the local network HTTPS with TLS 1.3
 * only, to a private address, trusting nothing but the certificate whose fingerprint was pinned at pairing (no CA, no
 * host name). Anything else is refused before a request leaves.
 */
@Component
public class SuiteClient {

    private static final Set<String> LOOPBACK = Set.of("127.0.0.1", "localhost", "[::1]", "::1");
    private static final int MAX_BODY = 1 << 20;

    /** The answer of the other app: its status and its JSON body (null when empty or not JSON). */
    public record Answer(int status, JsonNode body) {
        public String code() {
            return body == null || !body.hasNonNull("code") ? null : body.get("code").asText();
        }
    }

    public static final String CERTIFICATE_CHANGED = "SUITE_CERTIFICATE_CHANGED";
    public static final String TLS = "TLSv1.3";
    private static final Duration CONNECT = Duration.ofSeconds(5);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT)
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final ObjectMapper json;
    private final LanAddresses lan;
    private final SuitePeerRepository peers;

    public SuiteClient(ObjectMapper json, LanAddresses lan, SuitePeerRepository peers) {
        this.json = json;
        this.lan = lan;
        this.peers = peers;
    }

    /** The base address normalised, or 400 when it is not http://loopback:port/…/api/suite/v1. */
    public static String requireLoopback(String baseUrl) {
        try {
            URI uri = URI.create(baseUrl == null ? "" : baseUrl.strip());
            if (!"http".equals(uri.getScheme()) || uri.getHost() == null || !LOOPBACK.contains(uri.getHost())
                    || uri.getPort() < 1 || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                    || uri.getPath() == null || !uri.getPath().endsWith("/api/suite/v1")) {
                throw new SuiteException(400, "SUITE_ADDRESS", "The other app is reached on this computer at http://127.0.0.1:<port>/api/suite/v1");
            }
            return uri.toString();
        } catch (IllegalArgumentException e) {
            throw new SuiteException(400, "SUITE_ADDRESS", "The other app is reached on this computer at http://127.0.0.1:<port>/api/suite/v1");
        }
    }

    /** A call to a paired app, at its address and with its pinned certificate; a changed certificate is recorded. */
    public Answer send(SuitePeer peer, String method, String path, String token, Object body) {
        try {
            return send(method, peer.getBaseUrl(), path, token, body, peer.getCertFingerprint());
        } catch (SuiteException e) {
            if (CERTIFICATE_CHANGED.equals(e.code())) peers.markCertificateChanged(peer.getId(), Instant.now());
            throw e;
        }
    }

    /** A call on loopback ({@code pinned} null) or on the local network to the certificate {@code pinned}. */
    public Answer send(String method, String baseUrl, String path, String token, Object body, String pinned) {
        if (pinned == null) return exchange(http, URI.create(requireLoopback(baseUrl) + path), method, token, body, null);
        URI address = URI.create(lan.requireLan(baseUrl));
        InetAddress target = lan.resolve(address.getHost()).get(0);
        URI uri = URI.create("https://" + LanAddresses.host(LanAddresses.literal(target)) + ":" + address.getPort() + address.getRawPath() + path);
        Pinned trust = new Pinned(pinned);
        try (HttpClient pinnedHttp = HttpClient.newBuilder().connectTimeout(CONNECT).followRedirects(HttpClient.Redirect.NEVER)
                .sslContext(context(trust)).sslParameters(new SSLParameters(null, new String[]{TLS})).build()) {
            return exchange(pinnedHttp, uri, method, token, body, trust);
        }
    }

    /** The SHA-256 fingerprint of the certificate the app at this local-network address presents, read with TLS 1.3. */
    public String fingerprintAt(String baseUrl) {
        URI address = URI.create(lan.requireLan(baseUrl));
        InetAddress target = lan.resolve(address.getHost()).get(0);
        Pinned seen = new Pinned(null);
        try (SSLSocket socket = (SSLSocket) context(seen).getSocketFactory().createSocket()) {
            socket.connect(new InetSocketAddress(target, address.getPort()), (int) CONNECT.toMillis());
            socket.setSoTimeout((int) CONNECT.toMillis());
            socket.setEnabledProtocols(new String[]{TLS});
            socket.startHandshake();
            return seen.fingerprint;
        } catch (IOException e) {
            throw new SuiteException(503, "SUITE_UNREACHABLE", "The other app does not answer on the local network");
        }
    }

    private Answer exchange(HttpClient client, URI uri, String method, String token, Object body, Pinned trust) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(15))
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)))
                    .header("Accept", "application/json");
            if (body != null) request.header("Content-Type", "application/json");
            if (token != null) request.header("Authorization", "Suite " + token);
            HttpResponse<byte[]> response = client.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
            byte[] bytes = response.body();
            JsonNode parsed = null;
            if (bytes != null && bytes.length > 0 && bytes.length <= MAX_BODY) {
                try {
                    parsed = json.readTree(bytes);
                } catch (IOException notJson) {
                    parsed = null;
                }
            }
            return new Answer(response.statusCode(), parsed);
        } catch (IOException e) {
            if (trust != null && trust.mismatch) {
                throw new SuiteException(502, CERTIFICATE_CHANGED, "The other app presents another certificate: pair the apps again");
            }
            throw new SuiteException(503, "SUITE_UNREACHABLE", "The other app does not answer");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SuiteException(503, "SUITE_UNREACHABLE", "The other app does not answer");
        }
    }

    private static SSLContext context(Pinned trust) {
        try {
            SSLContext context = SSLContext.getInstance(TLS);
            context.init(null, new TrustManager[]{trust}, null);
            return context;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Trusts only the certificate with the pinned fingerprint; with none pinned it records the certificate seen. As an
     * extended trust manager it is not wrapped by the JDK, so no host name is checked: the fingerprint is the identity.
     */
    private static final class Pinned extends X509ExtendedTrustManager {
        private final String pinned;
        volatile String fingerprint;
        volatile boolean mismatch;

        Pinned(String pinned) {
            this.pinned = pinned;
        }

        private void check(X509Certificate[] chain) throws CertificateException {
            if (chain == null || chain.length == 0) throw new CertificateException("No certificate");
            fingerprint = SelfSignedCertificate.fingerprint(chain[0]);
            if (pinned != null && !pinned.equalsIgnoreCase(fingerprint)) {
                mismatch = true;
                throw new CertificateException("The certificate is not the one pinned at pairing");
            }
        }

        @Override public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException { check(chain); }
        @Override public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket) throws CertificateException { check(chain); }
        @Override public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine) throws CertificateException { check(chain); }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException { throw new CertificateException("Not a server"); }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket) throws CertificateException { throw new CertificateException("Not a server"); }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine) throws CertificateException { throw new CertificateException("Not a server"); }
        @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
    }
}

package com.lorenzodm.librepm.service.webhook;

import com.lorenzodm.librepm.service.suite.lan.SelfSignedCertificate;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.Test;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.TrustManagerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A delivery goes to the address that was checked, never to a second resolution of the host name. */
class PinnedPostTest {

    @Test
    void theRequestGoesToTheCheckedAddressWithTheHostNameInTheHeader() throws Exception {
        List<String> seen = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            seen.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " + exchange.getRequestHeaders().getFirst("Host")
                    + " " + exchange.getRequestHeaders().getFirst("X-LibrePM-Event")
                    + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(202, -1);
            exchange.close();
        });
        server.start();
        try {
            int port = server.getAddress().getPort();
            // A name that resolves nowhere: the delivery still arrives, because the name is never resolved again.
            URI target = URI.create("http://hooks.rebind.invalid:" + port + "/in?x=1");
            int status = PinnedPost.send(target, InetAddress.getLoopbackAddress(), Map.of("X-LibrePM-Event", "task.updated"),
                    "{\"a\":1}".getBytes(StandardCharsets.UTF_8), Duration.ofSeconds(5), Duration.ofSeconds(5));

            assertThat(status).isEqualTo(202);
            assertThat(seen).containsExactly("POST /in?x=1 hooks.rebind.invalid:" + port + " task.updated {\"a\":1}");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void anHttpsTargetChecksTheCertificateAgainstTheHostNameNotTheAddress() throws Exception {
        // Both certificates are trusted: only the name in them decides, while the connection goes to the loopback address.
        SelfSignedCertificate.Issued right = SelfSignedCertificate.issue("hooks.example.org", Instant.now());
        SelfSignedCertificate.Issued wrong = SelfSignedCertificate.issue("other.example.org", Instant.now());
        SSLContext previous = SSLContext.getDefault();
        SSLContext.setDefault(trusting(right.certificate(), wrong.certificate()));
        HttpsServer server = https(right);
        HttpsServer impostor = https(wrong);
        try {
            URI target = URI.create("https://hooks.example.org:" + server.getAddress().getPort() + "/in");
            assertThat(PinnedPost.send(target, InetAddress.getLoopbackAddress(), Map.of(), new byte[0],
                    Duration.ofSeconds(5), Duration.ofSeconds(5))).isEqualTo(204);

            URI misnamed = URI.create("https://hooks.example.org:" + impostor.getAddress().getPort() + "/in");
            assertThatThrownBy(() -> PinnedPost.send(misnamed, InetAddress.getLoopbackAddress(), Map.of(), new byte[0],
                    Duration.ofSeconds(5), Duration.ofSeconds(5))).isInstanceOf(SSLHandshakeException.class);
        } finally {
            SSLContext.setDefault(previous);
            server.stop(0);
            impostor.stop(0);
        }
    }

    private static HttpsServer https(SelfSignedCertificate.Issued identity) throws Exception {
        KeyStore keys = KeyStore.getInstance("PKCS12");
        keys.load(null, null);
        keys.setKeyEntry("server", identity.key(), new char[0], new Certificate[]{identity.certificate()});
        KeyManagerFactory managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        managers.init(keys, new char[0]);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(managers.getKeyManagers(), null, null);
        HttpsServer server = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(context));
        server.createContext("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        return server;
    }

    private static SSLContext trusting(Certificate... certificates) throws Exception {
        KeyStore trusted = KeyStore.getInstance("PKCS12");
        trusted.load(null, null);
        for (int i = 0; i < certificates.length; i++) trusted.setCertificateEntry("trusted-" + i, certificates[i]);
        TrustManagerFactory managers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        managers.init(trusted);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, managers.getTrustManagers(), null);
        return context;
    }

    @Test
    void theHeadIsOneRequestAndTheStatusIsReadFromTheFirstLine() throws Exception {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("X-LibrePM-Delivery", "abc");
        assertThat(PinnedPost.head(URI.create("https://h.example.org"), "h.example.org", 443, true, headers, 7))
                .isEqualTo("POST / HTTP/1.1\r\nHost: h.example.org\r\nX-LibrePM-Delivery: abc\r\nContent-Length: 7\r\nConnection: close\r\n\r\n");
        assertThatThrownBy(() -> PinnedPost.head(URI.create("https://h.example.org"), "h.example.org", 443, true,
                Map.of("X-Bad", "a\r\nInjected: 1"), 0)).isInstanceOf(IllegalArgumentException.class);

        assertThat(PinnedPost.status(stream("HTTP/1.1 204 No Content\r\n\r\n"))).isEqualTo(204);
        assertThatThrownBy(() -> PinnedPost.status(stream("SSH-2.0-OpenSSH\r\n"))).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> PinnedPost.status(stream("HTTP/1.1 200"))).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> PinnedPost.status(stream("x".repeat(9000)))).isInstanceOf(IOException.class);
    }

    private static ByteArrayInputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.US_ASCII));
    }
}

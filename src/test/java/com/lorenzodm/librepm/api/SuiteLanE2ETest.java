package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.service.suite.lan.SelfSignedCertificate;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import javax.net.ssl.*;
import java.io.IOException;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The suite on the local network: off by default, a TLS 1.3 connector that answers only the suite routes, pairing in
 * both directions with each certificate's fingerprint pinned, a changed certificate refused, "Regenerate" ending the
 * pairings. The connector listens on this computer's loopback ({@code librepm.suite.lan.loopback-for-tests}), as a test
 * machine may have no local network. {@link SuiteLanMariaDbE2ETest} runs the same scenarios on MariaDB.
 */
class SuiteLanE2ETest {

    static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    static final String ASSOCIAGO_TOKEN = "associago-calls-librepm-with-this-token-0123456789";
    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    static HttpsServer associago;
    static String associagoFingerprint;
    static final List<JsonNode> pairBodies = new CopyOnWriteArrayList<>();
    static volatile String answeredFingerprint;
    final HttpClient http = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() throws Exception {
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false", "LIBREPM_SECRET_KEY=" + KEY, "librepm.suite.outbox-delay-ms=86400000",
                        "librepm.suite.lan.loopback-for-tests=true")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @BeforeAll
    static void startAssociaGo() throws Exception {
        associago = associago(0);
    }

    /** A stand-in AssociaGo on HTTPS with its own certificate: it pairs with the code ABCDEFGH and exports one reference. */
    static HttpsServer associago(int port) throws Exception {
        SelfSignedCertificate.Issued issued = SelfSignedCertificate.issue("associago-test", Instant.now());
        associagoFingerprint = SelfSignedCertificate.fingerprint(issued.certificate());
        KeyStore keys = KeyStore.getInstance("PKCS12");
        keys.load(null, null);
        keys.setKeyEntry("suite", issued.key(), "x".toCharArray(), new Certificate[]{issued.certificate()});
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        factory.init(keys, "x".toCharArray());
        SSLContext tls = SSLContext.getInstance("TLSv1.3");
        tls.init(factory.getKeyManagers(), null, null);
        HttpsServer server = HttpsServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(tls) {
            @Override
            public void configure(HttpsParameters parameters) {
                SSLParameters only13 = tls.getDefaultSSLParameters();
                only13.setProtocols(new String[]{"TLSv1.3"});
                parameters.setSSLParameters(only13);
            }
        });
        server.createContext("/api/suite/v1/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] request = exchange.getRequestBody().readAllBytes();
            int status = 200;
            String answer;
            if (path.endsWith("/pair") && "POST".equals(exchange.getRequestMethod())) {
                pairBodies.add(new ObjectMapper().readTree(request));
                answer = "{\"schema\":1,\"app\":\"associago\",\"label\":\"Circolo di esempio\",\"token\":\"" + ASSOCIAGO_TOKEN
                        + "\",\"certFingerprint\":\"" + Objects.requireNonNullElse(answeredFingerprint, associagoFingerprint) + "\"}";
            } else if (path.endsWith("/export/refs")) {
                answer = "{\"items\":[{\"type\":\"event\",\"id\":\"42\",\"label\":\"Cena sociale\",\"state\":\"PLANNED\"}],\"next_cursor\":null}";
            } else {
                status = 204;
                answer = "";
            }
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server;
    }

    @AfterAll
    static void stopAssociaGo() {
        if (associago != null) associago.stop(0);
    }

    @AfterAll
    static void stop() throws Exception {
        if (context != null) context.close();
    }

    @BeforeEach
    void fresh() throws Exception {
        SuitePeerRepository peers = context.getBean(SuitePeerRepository.class);
        peers.findByRevokedAtIsNull().forEach(p -> { p.setRevokedAt(Instant.now()); peers.save(p); });
        send("PUT", "/api/suite/lan", user("Fresh"), Map.of("enabled", false), 200);
        // Each scenario starts from an installation that never turned the local network on.
        Files.deleteIfExists(data.resolve("suite-lan.json"));
        Files.deleteIfExists(data.resolve("suite-lan.p12"));
        pairBodies.clear();
        answeredFingerprint = null;
    }

    @Test
    void theConnectorIsOffUntilTurnedOnAndThenAnswersOnlyTheSuiteWithTls13() throws Exception {
        String actor = user("Segreteria");
        int port = freePort();
        JsonNode off = send("GET", "/api/suite/lan", actor, null, 200);
        assertFalse(off.get("enabled").asBoolean());
        assertFalse(off.get("listening").asBoolean());
        assertEquals(47812, off.get("port").asInt());
        assertTrue(textOf(off.get("candidates")).contains("127.0.0.1"));
        // Off, no pairing goes to the local network.
        assertEquals("SUITE_LAN_OFF", send("POST", "/api/suite/pair", actor, Map.of("code", "ABCDEFGH",
                "suiteBaseUrl", "https://127.0.0.1:" + associago.getAddress().getPort() + "/api/suite/v1"), 409).get("code").asText());

        // Turning it on needs the warning read and one of this computer's addresses.
        Map<String, Object> on = new HashMap<>(Map.of("enabled", true, "address", "127.0.0.1", "port", port));
        assertEquals("SUITE_LAN_WARNING", send("PUT", "/api/suite/lan", actor, on, 400).get("code").asText());
        on.put("acknowledged", true);
        on.put("address", "8.8.8.8");
        assertEquals("SUITE_ADDRESS", send("PUT", "/api/suite/lan", actor, on, 400).get("code").asText());
        on.put("address", "127.0.0.1");
        on.put("port", 80);
        assertEquals("SUITE_LAN_PORT", send("PUT", "/api/suite/lan", actor, on, 400).get("code").asText());
        assertRefused(port);
        on.put("port", port);
        JsonNode lan = send("PUT", "/api/suite/lan", actor, on, 200);
        assertTrue(lan.get("listening").asBoolean());
        assertEquals("https://127.0.0.1:" + port + "/api/suite/v1", lan.get("baseUrl").asText());
        assertTrue(lan.get("fingerprint").asText().matches("^([0-9A-F]{4} ){15}[0-9A-F]{4}$"), lan.toString());
        assertTrue(Instant.parse(lan.get("expiresAt").asText()).isAfter(Instant.now().plusSeconds(4L * 365 * 86400)));
        assertFalse(lan.get("expiresSoon").asBoolean());
        String fingerprint = lan.get("fingerprint").asText().replace(" ", "");

        // TLS 1.3 shows the pinned certificate; TLS 1.2 is refused.
        assertEquals(fingerprint, presented(port, "TLSv1.3"));
        assertThrows(IOException.class, () -> presented(port, "TLSv1.2"));

        // Only the suite routes exist there: the profile header and the app's own routes open nothing.
        String lanBase = "https://127.0.0.1:" + port;
        assertEquals(404, lanCall("GET", lanBase + "/api/projects", fingerprint, Map.of("X-User-Id", actor), null).statusCode());
        assertEquals(404, lanCall("GET", lanBase + "/api/health", fingerprint, Map.of(), null).statusCode());
        assertEquals(404, lanCall("GET", lanBase + "/api/suite/lan", fingerprint, Map.of("X-User-Id", actor), null).statusCode());
        assertEquals(404, lanCall("GET", lanBase + "/api/local/v1/me", fingerprint, Map.of(), null).statusCode());
        assertEquals(401, lanCall("GET", lanBase + "/api/suite/v1/search?q=x", fingerprint,
                Map.of("X-User-Id", actor, "Cookie", "JSESSIONID=whatever"), null).statusCode());
        // POST /pair exists there only while a code is open.
        assertEquals(404, lanCall("POST", lanBase + "/api/suite/v1/pair", fingerprint, Map.of(), Map.of("schema", 1)).statusCode());
        send("POST", "/api/suite/pairing-code", actor, null, 200);
        assertEquals(400, lanCall("POST", lanBase + "/api/suite/v1/pair", fingerprint, Map.of(), Map.of("schema", 1)).statusCode());
        // The loopback connector of the app does not change.
        assertEquals(200, call("GET", "/api/suite", actor, null).statusCode());

        assertFalse(send("PUT", "/api/suite/lan", actor, Map.of("enabled", false), 200).get("listening").asBoolean());
        assertRefused(port);
        // The settings and the certificate stay in the data folder, the key sealed.
        String settings = Files.readString(data.resolve("suite-lan.json"));
        assertTrue(Files.isRegularFile(data.resolve("suite-lan.p12")));
        assertFalse(settings.contains("BEGIN"), settings);
        assertTrue(settings.contains("\"keystore\""), settings);
    }

    @Test
    void librePmTypesTheCodeOfAssociaGoAfterComparingItsFingerprintAndPinsIt() throws Exception {
        String owner = user("Coordinatrice");
        int port = freePort();
        String own = turnOn(owner, port);
        String address = "https://127.0.0.1:" + associago.getAddress().getPort() + "/api/suite/v1";

        // The fingerprint read on the network is the one AssociaGo shows; another one confirmed is refused.
        assertEquals(SelfSignedCertificate.grouped(associagoFingerprint),
                send("POST", "/api/suite/lan/fingerprint", owner, Map.of("suiteBaseUrl", address), 200).get("certFingerprint").asText());
        assertEquals("SUITE_ADDRESS", send("POST", "/api/suite/lan/fingerprint", owner,
                Map.of("suiteBaseUrl", "https://8.8.8.8:47811/api/suite/v1"), 400).get("code").asText());
        String other = SelfSignedCertificate.fingerprint(SelfSignedCertificate.issue("other", Instant.now()).certificate());
        assertEquals("SUITE_FINGERPRINT", send("POST", "/api/suite/pair", owner,
                Map.of("code", "ABCDEFGH", "suiteBaseUrl", address, "certFingerprint", other), 400).get("code").asText());
        assertEquals("SUITE_FINGERPRINT", send("POST", "/api/suite/pair", owner,
                Map.of("code", "ABCDEFGH", "suiteBaseUrl", address), 400).get("code").asText());
        assertTrue(pairBodies.isEmpty());

        // AssociaGo answering with another fingerprint than its certificate's is refused.
        answeredFingerprint = other;
        assertEquals("SUITE_PAIRING_REQUEST", send("POST", "/api/suite/pair", owner,
                Map.of("code", "ABCDEFGH", "suiteBaseUrl", address, "certFingerprint", SelfSignedCertificate.grouped(associagoFingerprint)), 400)
                .get("code").asText());
        answeredFingerprint = null;
        pairBodies.clear();

        JsonNode peer = send("POST", "/api/suite/pair", owner,
                Map.of("code", "ABCDEFGH", "suiteBaseUrl", address, "certFingerprint", SelfSignedCertificate.grouped(associagoFingerprint)), 200);
        assertTrue(peer.get("lan").asBoolean());
        assertEquals(SelfSignedCertificate.grouped(associagoFingerprint), peer.get("certFingerprint").asText());
        assertFalse(peer.get("certificateChanged").asBoolean());
        // The body has the shape of the contract, with LibrePM's own address and fingerprint.
        JsonNode body = pairBodies.get(0);
        JsonNode contract = json.readTree(getClass().getResourceAsStream("/contracts/suite-pairing-lan.json"));
        assertEquals(fields(contract.get("request")), fields(body));
        assertEquals(fields(contract.get("response")), fields(json.readTree("{\"schema\":1,\"app\":\"\",\"label\":\"\",\"token\":\"\",\"certFingerprint\":\"\"}")));
        assertEquals("https://127.0.0.1:" + port + "/api/suite/v1", body.get("suiteBaseUrl").asText());
        assertEquals(own, body.get("certFingerprint").asText());

        // Calls go to the pinned certificate; when AssociaGo shows another one they are refused and the card says so.
        assertEquals(200, call("POST", "/api/suite/adoption/fetch", owner, null).statusCode());
        int associagoPort = associago.getAddress().getPort();
        associago.stop(0);
        associago = associago(associagoPort);
        assertEquals("SUITE_CERTIFICATE_CHANGED", send("POST", "/api/suite/adoption/fetch", owner, null, 502).get("code").asText());
        assertTrue(send("GET", "/api/suite", owner, null, 200).get("peer").get("certificateChanged").asBoolean());
    }

    @Test
    void associaGoTypesTheCodeOfLibrePmOnTheNetworkAndRegenerateEndsThePairing() throws Exception {
        String owner = user("Tesoriere");
        int port = freePort();
        String own = turnOn(owner, port);
        String lanBase = "https://127.0.0.1:" + port + "/api/suite/v1";
        String associagoUrl = "https://127.0.0.1:" + associago.getAddress().getPort() + "/api/suite/v1";

        JsonNode code = send("POST", "/api/suite/pairing-code", owner, null, 200);
        assertEquals(lanBase, code.get("lanBaseUrl").asText());
        assertEquals(SelfSignedCertificate.grouped(own), code.get("certFingerprint").asText());
        Map<String, Object> request = new LinkedHashMap<>(Map.of("schema", 1, "code", code.get("code").asText(), "app", "associago",
                "label", "Circolo di esempio", "suiteBaseUrl", associagoUrl, "token", ASSOCIAGO_TOKEN));
        // Without its fingerprint, or from a public address, the request is refused.
        assertEquals(400, lanCall("POST", lanBase + "/pair", own, Map.of(), request).statusCode());
        request.put("certFingerprint", associagoFingerprint);
        request.put("suiteBaseUrl", "https://8.8.8.8:47811/api/suite/v1");
        HttpResponse<String> publicAddress = lanCall("POST", lanBase + "/pair", own, Map.of(), request);
        assertEquals(400, publicAddress.statusCode());
        assertEquals("SUITE_ADDRESS", json.readTree(publicAddress.body()).get("code").asText());
        request.put("suiteBaseUrl", associagoUrl);
        HttpResponse<String> paired = lanCall("POST", lanBase + "/pair", own, Map.of(), request);
        assertEquals(200, paired.statusCode(), paired.body());
        JsonNode answer = json.readTree(paired.body());
        assertEquals(own, answer.get("certFingerprint").asText());
        String token = answer.get("token").asText();

        // The code is used: /pair is gone again from the network; the token reads the suite.
        assertEquals(404, lanCall("POST", lanBase + "/pair", own, Map.of(), request).statusCode());
        assertEquals(200, lanCall("GET", lanBase + "/search?q=x", own, Map.of("Authorization", "Suite " + token), null).statusCode());
        JsonNode peer = send("GET", "/api/suite", owner, null, 200).get("peer");
        assertTrue(peer.get("lan").asBoolean());
        assertEquals(SelfSignedCertificate.grouped(associagoFingerprint), peer.get("certFingerprint").asText());

        // Regenerate: a new certificate, the pairing on the network ends.
        JsonNode regenerated = send("POST", "/api/suite/lan/regenerate", owner, null, 200);
        String renewed = regenerated.get("fingerprint").asText().replace(" ", "");
        assertNotEquals(own, renewed);
        assertTrue(regenerated.get("listening").asBoolean());
        assertEquals(renewed, presented(port, "TLSv1.3"));
        assertTrue(send("GET", "/api/suite", owner, null, 200).get("peer").isNull());
        assertEquals(401, lanCall("GET", lanBase + "/search?q=x", renewed, Map.of("Authorization", "Suite " + token), null).statusCode());
    }

    String turnOn(String actor, int port) throws Exception {
        JsonNode lan = send("PUT", "/api/suite/lan", actor,
                Map.of("enabled", true, "address", "127.0.0.1", "port", port, "acknowledged", true), 200);
        assertTrue(lan.get("listening").asBoolean(), lan.toString());
        return lan.get("fingerprint").asText().replace(" ", "");
    }

    static Set<String> fields(JsonNode node) {
        Set<String> names = new TreeSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            return socket.getLocalPort();
        }
    }

    static void assertRefused(int port) {
        assertThrows(IOException.class, () -> {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress("127.0.0.1", port), 2000);
            }
        });
    }

    /** The fingerprint of the certificate the connector presents with this protocol. */
    static String presented(int port, String protocol) throws Exception {
        Trust trust = new Trust(null);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, new TrustManager[]{trust}, null);
        try (SSLSocket socket = (SSLSocket) context.getSocketFactory().createSocket("127.0.0.1", port)) {
            socket.setEnabledProtocols(new String[]{protocol});
            socket.setSoTimeout(5000);
            socket.startHandshake();
            return trust.seen;
        }
    }

    HttpResponse<String> lanCall(String method, String url, String fingerprint, Map<String, String> headers, Object body) throws Exception {
        SSLContext context = SSLContext.getInstance("TLSv1.3");
        context.init(null, new TrustManager[]{new Trust(fingerprint)}, null);
        try (HttpClient client = HttpClient.newBuilder().sslContext(context).build()) {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
            if (body != null) request.header("Content-Type", "application/json");
            headers.forEach(request::header);
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    /** Trusts only the certificate with this fingerprint (any, when null), and remembers the one seen. */
    static final class Trust extends X509ExtendedTrustManager {
        final String pinned;
        volatile String seen;

        Trust(String pinned) {
            this.pinned = pinned;
        }

        void check(X509Certificate[] chain) throws CertificateException {
            seen = SelfSignedCertificate.fingerprint(chain[0]);
            if (pinned != null && !pinned.equals(seen)) throw new CertificateException("Not the pinned certificate");
        }

        @Override public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException { check(chain); }
        @Override public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket) throws CertificateException { check(chain); }
        @Override public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine) throws CertificateException { check(chain); }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType) { }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket) { }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine) { }
        @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
    }

    static String textOf(JsonNode node) {
        return node == null ? "" : node.toString();
    }

    String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "lan-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    HttpResponse<String> call(String method, String path, String actor, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpResponse<String> response = call(method, path, actor, body);
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

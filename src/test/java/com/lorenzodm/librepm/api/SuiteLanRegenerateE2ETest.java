package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.core.entity.SuitePeer;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.service.suite.lan.SelfSignedCertificate;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Regenerate" on one computer ends only the local-network pairings made with that computer's certificate: with a
 * MariaDB database shared by several computers, the pairings of the others stay. Pairings made before the certificate
 * was recorded on them count as this computer's. {@link SuiteLanRegenerateMariaDbE2ETest} runs it on MariaDB.
 */
class SuiteLanRegenerateE2ETest {

    static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    static HttpsServer associago;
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
        associago = SuiteLanE2ETest.associago(0);
    }

    @AfterAll
    static void stopAssociaGo() {
        if (associago != null) associago.stop(0);
    }

    @AfterAll
    static void stop() throws Exception {
        if (context != null) context.close();
    }

    @Test
    void regenerateEndsOnlyThePairingsOfThisComputersCertificate() throws Exception {
        String owner = send("POST", "/api/users", null, Map.of("username", "lan-" + UUID.randomUUID(),
                "displayName", "Coordinatrice", "password", "password123"), 201).get("id").asText();
        JsonNode lan = send("PUT", "/api/suite/lan", owner,
                Map.of("enabled", true, "address", "127.0.0.1", "port", SuiteLanE2ETest.freePort(), "acknowledged", true), 200);
        assertTrue(lan.get("listening").asBoolean(), lan.toString());
        String own = lan.get("fingerprint").asText().replace(" ", "");

        String address = "https://127.0.0.1:" + associago.getAddress().getPort() + "/api/suite/v1";
        String paired = send("POST", "/api/suite/pair", owner, Map.of("code", "ABCDEFGH", "suiteBaseUrl", address,
                "certFingerprint", SelfSignedCertificate.grouped(SuiteLanE2ETest.associagoFingerprint)), 200).get("id").asText();

        SuitePeerRepository peers = context.getBean(SuitePeerRepository.class);
        assertEquals(own, peers.findById(paired).orElseThrow().getLocalCertFingerprint(), "the pairing records this computer's certificate");

        String otherComputer = SelfSignedCertificate.fingerprint(SelfSignedCertificate.issue("other-computer", Instant.now()).certificate());
        String ofAnotherComputer = peer(peers, owner, SuiteLanE2ETest.associagoFingerprint, otherComputer);
        String recordedBefore = peer(peers, owner, SuiteLanE2ETest.associagoFingerprint, null);
        String onThisComputer = peer(peers, owner, null, null);

        JsonNode regenerated = send("POST", "/api/suite/lan/regenerate", owner, null, 200);
        assertNotEquals(own, regenerated.get("fingerprint").asText().replace(" ", ""));

        assertNotNull(peers.findById(paired).orElseThrow().getRevokedAt(), "made with the replaced certificate");
        assertNotNull(peers.findById(recordedBefore).orElseThrow().getRevokedAt(), "made before the certificate was recorded");
        assertNull(peers.findById(ofAnotherComputer).orElseThrow().getRevokedAt(), "made with another computer's certificate");
        assertNull(peers.findById(onThisComputer).orElseThrow().getRevokedAt(), "a pairing on this computer, without the network");

        send("PUT", "/api/suite/lan", owner, Map.of("enabled", false), 200);
    }

    static String peer(SuitePeerRepository peers, String owner, String certFingerprint, String localCertFingerprint) {
        SuitePeer peer = new SuitePeer();
        peer.setApp("associago");
        peer.setBaseUrl("https://192.168.1.20:47811/api/suite/v1");
        peer.setInboundTokenHash(UUID.randomUUID().toString().replace("-", "") + "00000000000000000000000000000000");
        peer.setOutboundToken("sealed");
        peer.setOwnerUserId(owner);
        peer.setCertFingerprint(certFingerprint);
        peer.setLocalCertFingerprint(localCertFingerprint);
        return peers.save(peer).getId();
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

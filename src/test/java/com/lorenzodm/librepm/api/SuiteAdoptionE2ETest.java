package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.DataReviewItemRepository;
import com.lorenzodm.librepm.repository.SuiteLinkRepository;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The adoption with AssociaGo: the profile that paired reads AssociaGo's references page by page, chooses what each
 * type becomes, and settles the proposals in "Complete the data"; nothing is linked on its own and nobody else sees
 * the proposals. {@link SuiteAdoptionMariaDbE2ETest} runs the same scenarios on MariaDB.
 */
class SuiteAdoptionE2ETest {

    static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    static final String ASSOCIAGO_TOKEN = "associago-calls-librepm-with-this-token-0123456789";
    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    static HttpServer associago;
    static final List<String> exportCalls = new CopyOnWriteArrayList<>();
    static volatile boolean refuse;
    final HttpClient http = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() throws Exception {
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false", "LIBREPM_SECRET_KEY=" + KEY, "librepm.suite.outbox-delay-ms=86400000")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    /** A stand-in AssociaGo: it pairs with the code ABCDEFGH and exports its references in two pages. */
    @BeforeAll
    static void startAssociaGo() throws Exception {
        associago = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        associago.createContext("/api/suite/v1/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String query = Objects.toString(exchange.getRequestURI().getRawQuery(), "");
            exchange.getRequestBody().readAllBytes();
            int status = 200;
            String answer;
            if (path.endsWith("/pair")) {
                answer = "{\"schema\":1,\"app\":\"associago\",\"label\":\"Circolo di esempio\",\"token\":\"" + ASSOCIAGO_TOKEN + "\"}";
            } else if (path.endsWith("/export/refs")) {
                exportCalls.add(exchange.getRequestHeaders().getFirst("Authorization") + " " + query);
                if (refuse) {
                    status = 401;
                    answer = "{\"code\":\"SUITE_TOKEN\",\"message\":\"Unknown token\"}";
                } else if (!query.contains("cursor=")) {
                    answer = """
                            {"items":[
                              {"type":"member","id":"7","code":"2026-0007","label":"Rossi Anna","state":"ACTIVE","updated_at":"2026-12-01T10:00:00Z"},
                              {"type":"member","id":"8","code":"2026-0008","label":"Bianchi Luca","state":"ACTIVE","updated_at":"2026-12-01T10:05:00Z"},
                              {"type":"event","id":"42","code":null,"label":"Cena sociale","state":"PLANNED","updated_at":"2026-12-02T18:30:00Z"},
                              {"type":"event","id":"bad id!","label":"Refused id","updated_at":"2026-12-02T18:31:00Z"},
                              {"type":"event","id":"44","label":"  ","updated_at":"2026-12-02T18:32:00Z"}
                            ],"next_cursor":"cGFnZTI"}""";
                } else {
                    answer = """
                            {"items":[
                              {"type":"event","id":"43","label":"Festa d’Estate","state":"PLANNED","updated_at":"2026-12-03T09:00:00Z"},
                              {"type":"assembly","id":"3","label":"Assemblea 2026","state":"HELD","updated_at":"2026-12-04T09:00:00Z"}
                            ],"next_cursor":null}""";
                }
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
        associago.start();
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
    void fresh() {
        SuitePeerRepository peers = context.getBean(SuitePeerRepository.class);
        peers.findByRevokedAtIsNull().forEach(p -> { p.setRevokedAt(Instant.now()); peers.save(p); });
        context.getBean(DataReviewItemRepository.class).deleteAll(context.getBean(DataReviewItemRepository.class).findAll().stream()
                .filter(item -> "SUITE_LINK_PROPOSAL".equals(item.getKind())).toList());
        context.getBean(SuiteLinkRepository.class).deleteAll();
        exportCalls.clear();
        refuse = false;
    }

    @Test
    void theProfileThatPairedReadsTheReferencesAndChoosesWhatEachTypeBecomes() throws Exception {
        String owner = user("Coordinatrice");
        String teammate = user("Anna Rossi");
        String stranger = user("Bianchi Luca");
        assertEquals("SUITE_NOT_PAIRED", send("POST", "/api/suite/adoption/fetch", owner, null, 404).get("code").asText());
        pair(owner);
        assertEquals("SUITE_FORBIDDEN", send("POST", "/api/suite/adoption/fetch", teammate, null, 403).get("code").asText());

        // Two pages, with the token of the pairing; malformed and unnamed references are left out.
        JsonNode types = send("POST", "/api/suite/adoption/fetch", owner, null, 200).get("types");
        assertEquals(List.of("Suite " + ASSOCIAGO_TOKEN + " limit=200", "Suite " + ASSOCIAGO_TOKEN + " limit=200&cursor=cGFnZTI"), exportCalls);
        assertEquals("[{\"type\":\"assembly\",\"count\":1,\"linked\":0,\"proposed\":0,\"suggested\":\"REFERENCE\"},"
                + "{\"type\":\"event\",\"count\":2,\"linked\":0,\"proposed\":0,\"suggested\":\"PROJECT\"},"
                + "{\"type\":\"member\",\"count\":2,\"linked\":0,\"proposed\":0,\"suggested\":\"PERSON\"}]", types.toString());

        // Names match without accents, case or punctuation, a person also as "last first"; only a single match counts.
        String festa = project(owner, "Festa d'estate");
        String cena1 = project(owner, "Cena Sociale");
        project(owner, "cena sociale");
        send("POST", "/api/users/" + owner + "/projects/" + festa + "/members", owner, Map.of("userId", teammate, "role", "EDITOR"), 200);
        assertEquals(400, call("POST", "/api/suite/adoption/proposals", owner, Map.of("choices", Map.of("event", "REFERENCE"))).statusCode());
        assertEquals(400, call("POST", "/api/suite/adoption/proposals", owner, Map.of("choices", Map.of("event", "MERGE"))).statusCode());
        JsonNode proposed = send("POST", "/api/suite/adoption/proposals", owner,
                Map.of("choices", Map.of("event", "PROJECT", "member", "PERSON", "assembly", "REFERENCE")), 200);
        assertEquals(4, proposed.get("proposals").asInt());
        assertEquals(2, proposed.get("matched").asInt());
        assertEquals(0, send("POST", "/api/suite/adoption/proposals", owner, Map.of("choices", Map.of("event", "PROJECT", "member", "PERSON")), 200).get("proposals").asInt());

        // The proposals are the owner's: nobody else sees them, even in the projects they share.
        assertEquals(0, send("GET", "/api/v1/data-review", teammate, null, 200).size());
        Map<String, JsonNode> cases = new HashMap<>();
        send("GET", "/api/v1/data-review", owner, null, 200).forEach(item -> cases.put(item.get("label").asText(), item));
        assertEquals(Set.of("Cena sociale", "Festa d’Estate", "Rossi Anna", "Bianchi Luca"), cases.keySet());
        JsonNode festaCase = cases.get("Festa d’Estate");
        assertEquals("SUITE_LINK_PROPOSAL", festaCase.get("kind").asText());
        assertEquals("[\"LINK\",\"REFERENCE\"]", festaCase.get("actions").toString());
        assertEquals("PROJECT", festaCase.get("target").asText());
        assertEquals(festa, festaCase.get("relatedId").asText());
        assertEquals("Festa d'estate", festaCase.get("targetName").asText());
        assertEquals("event", festaCase.get("suiteLink").get("type").asText());
        assertTrue(festaCase.get("canResolve").asBoolean());
        assertTrue(cases.get("Cena sociale").get("relatedId").isNull());
        assertEquals(3, cases.get("Cena sociale").get("choices").size());
        assertEquals(teammate, cases.get("Rossi Anna").get("relatedId").asText());
        assertTrue(cases.get("Bianchi Luca").get("relatedId").isNull());
        assertFalse(textOf(cases.get("Bianchi Luca").get("choices")).contains(stranger), "a person outside the owner's projects is not offered");

        // LINK needs a target the owner may use; REFERENCE leaves the reference as it is.
        String foreign = project(stranger, "Cena sociale del vicino");
        assertEquals(403, call("POST", resolve(cases.get("Cena sociale")), owner, Map.of("action", "LINK", "targetId", foreign)).statusCode());
        assertEquals(400, call("POST", resolve(cases.get("Cena sociale")), owner, Map.of("action", "LINK")).statusCode());
        assertEquals(400, call("POST", resolve(cases.get("Bianchi Luca")), owner, Map.of("action", "LINK", "targetId", stranger)).statusCode());
        assertEquals(400, call("POST", resolve(festaCase), owner, Map.of("action", "CONFIRM")).statusCode());
        assertEquals(404, call("POST", resolve(festaCase), teammate, Map.of("action", "LINK", "targetId", festa)).statusCode());
        send("POST", resolve(festaCase), owner, Map.of("action", "LINK", "targetId", festa), 200);
        send("POST", resolve(cases.get("Cena sociale")), owner, Map.of("action", "LINK", "targetId", cena1), 200);
        send("POST", resolve(cases.get("Rossi Anna")), owner, Map.of("action", "LINK", "targetId", teammate), 200);
        JsonNode kept = send("POST", resolve(cases.get("Bianchi Luca")), owner, Map.of("action", "REFERENCE"), 200);
        assertEquals("REFERENCE", kept.get("resolution").get("action").asText());
        assertEquals(409, call("POST", resolve(festaCase), owner, Map.of("action", "LINK", "targetId", festa)).statusCode());

        // The project shows what it is linked to, to whoever reads it; the counts follow.
        JsonNode linked = send("GET", "/api/projects/" + festa + "/suite-links", teammate, null, 200);
        assertEquals(1, linked.size());
        assertEquals("Festa d’Estate", linked.get(0).get("label").asText());
        assertEquals("associago", linked.get(0).get("app").asText());
        assertEquals(403, call("GET", "/api/projects/" + festa + "/suite-links", stranger, null).statusCode());
        Map<String, JsonNode> counts = new HashMap<>();
        send("GET", "/api/suite/adoption", owner, null, 200).get("types").forEach(t -> counts.put(t.get("type").asText(), t));
        assertEquals(2, counts.get("event").get("linked").asInt());
        assertEquals(1, counts.get("member").get("linked").asInt());
        assertEquals(1, counts.get("member").get("proposed").asInt());
        JsonNode resolved = send("GET", "/api/v1/data-review?status=RESOLVED", owner, null, 200);
        assertEquals(4, resolved.size());
        JsonNode resolvedFesta = null;
        for (JsonNode item : resolved) if ("Festa d’Estate".equals(item.get("label").asText())) resolvedFesta = item;
        assertNotNull(resolvedFesta);
        assertEquals("Festa d'estate", resolvedFesta.get("targetName").asText());
        assertNull(resolvedFesta.get("choices"));
    }

    @Test
    void aRefusedPairingIsSaidAndNothingIsRead() throws Exception {
        String owner = user("Owner");
        pair(owner);
        refuse = true;
        assertEquals("SUITE_REFUSED", send("POST", "/api/suite/adoption/fetch", owner, null, 502).get("code").asText());
        assertEquals(0, send("GET", "/api/suite/adoption", owner, null, 200).get("types").size());
    }

    void pair(String owner) throws Exception {
        String address = "http://127.0.0.1:" + associago.getAddress().getPort() + "/api/suite/v1";
        send("POST", "/api/suite/pair", owner, Map.of("code", "ABCDEFGH", "suiteBaseUrl", address), 200);
    }

    static String resolve(JsonNode item) {
        return "/api/v1/data-review/" + item.get("id").asText() + "/resolve";
    }

    static String textOf(JsonNode node) {
        return node == null ? "" : node.toString();
    }

    String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "adoption-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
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

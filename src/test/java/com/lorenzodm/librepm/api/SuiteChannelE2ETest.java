package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.SuitePairingFailureRepository;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The suite channel with AssociaGo on the same computer, against the contract fixtures copied unchanged from
 * AssociaGo: pairing in both directions with its code rules, the read routes limited to what the profile that paired
 * reads, events received once, events sent through the outbox to a stand-in AssociaGo, and unpairing.
 * {@link SuiteChannelMariaDbE2ETest} runs the same scenarios on MariaDB.
 */
class SuiteChannelE2ETest {

    static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    static HttpServer associago;
    static final List<Map<String, String>> received = new CopyOnWriteArrayList<>();
    static volatile int eventStatus = 200;
    static final String ASSOCIAGO_TOKEN = "associago-calls-librepm-with-this-token-0123456789";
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
        startAssociaGo();
    }

    /** A stand-in for AssociaGo: it answers the pairing with the fixture's shape and records the events it receives. */
    static void startAssociaGo() throws Exception {
        associago = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ObjectMapper mapper = new ObjectMapper();
        associago.createContext("/api/suite/v1/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] body = exchange.getRequestBody().readAllBytes();
            int status = 200;
            String answer;
            if (path.endsWith("/pair") && "POST".equals(exchange.getRequestMethod())) {
                JsonNode request = mapper.readTree(body);
                if (!"ABCDEFGH".equals(request.path("code").asText())) {
                    status = 400;
                    answer = "{\"code\":\"SUITE_PAIRING_CODE\",\"message\":\"Wrong code\"}";
                } else {
                    received.add(Map.of("kind", "pair", "token", request.path("token").asText(), "url", request.path("suiteBaseUrl").asText()));
                    answer = "{\"schema\":1,\"app\":\"associago\",\"label\":\"Circolo di esempio\",\"token\":\"" + ASSOCIAGO_TOKEN + "\"}";
                }
            } else if (path.endsWith("/events")) {
                received.add(Map.of("kind", "event", "auth", String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")),
                        "body", new String(body, StandardCharsets.UTF_8)));
                status = eventStatus;
                answer = status == 200 ? "{\"outcome\":\"APPLIED\"}" : "{\"code\":\"BUSY\",\"message\":\"Try later\"}";
            } else {
                received.add(Map.of("kind", exchange.getRequestMethod() + " " + path,
                        "auth", String.valueOf(exchange.getRequestHeaders().getFirst("Authorization"))));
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
    static void stop() throws Exception {
        if (associago != null) associago.stop(0);
        if (context != null) context.close();
    }

    @BeforeEach
    void unpaired() {
        context.getBean(SuitePairingFailureRepository.class).deleteAll();
        SuitePeerRepository peers = context.getBean(SuitePeerRepository.class);
        peers.findByRevokedAtIsNull().forEach(p -> { p.setRevokedAt(Instant.now()); peers.save(p); });
        received.clear();
        eventStatus = 200;
    }

    @Test
    void associaGoPairsWithTheCodeLibrePmShowsAndReadsOnlyWhatThatProfileReads() throws Exception {
        String owner = user("Owner");
        String stranger = user("Stranger");
        String project = project(owner, "Festa d'estate");
        String hidden = project(stranger, "Private plan");
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Book the band", "deadline", LocalDate.now().plusDays(10).toString()), 201).get("id").asText();
        send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Opening", "type", "MILESTONE", "deadline", LocalDate.now().plusDays(20).toString()), 201);

        // Nothing is reachable before pairing, and the profile header is not a way in.
        assertEquals(401, call("GET", "/api/suite/v1/search?q=a", null, null, null).statusCode());
        HttpResponse<String> withProfile = call("GET", "/api/suite/v1/search?q=a", owner, null, null);
        assertEquals(401, withProfile.statusCode());
        assertEquals("SUITE_UNAUTHORIZED", json.readTree(withProfile.body()).get("code").asText());

        JsonNode code = send("POST", "/api/suite/pairing-code", owner, null, 200);
        assertTrue(code.get("code").asText().matches("^[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{8}$"));
        ObjectNode pairing = (ObjectNode) fixture("suite-pairing.json").get("request").deepCopy();
        pairing.put("app", "associago");
        pairing.put("code", code.get("code").asText());
        JsonNode answer = suite("POST", "/pair", null, pairing, 200);
        JsonNode shape = fixture("suite-pairing.json").get("response");
        assertEquals(fields(shape), fields(answer));
        assertEquals("librepm", answer.get("app").asText());
        String token = answer.get("token").asText();
        assertTrue(token.length() >= 43);
        // A code is used once.
        assertEquals("SUITE_PAIRING_CODE", suite("POST", "/pair", null, pairing, 400).get("code").asText());

        JsonNode ref = suite("GET", "/refs/project/" + project, token, null, 200);
        assertEquals(fields(fixture("suite-ref.json")), fields(ref));
        assertEquals("librepm://open/project/" + project, ref.get("url").asText());
        assertTrue(ref.get("code").asText().matches("^LPM-\\d{4}-\\d{3}$"));
        assertEquals("SUITE_NOT_FOUND", suite("GET", "/refs/project/" + hidden, token, null, 404).get("code").asText());
        assertEquals("task", suite("GET", "/refs/task/" + task, token, null, 200).get("type").asText());

        JsonNode found = suite("GET", "/search?q=" + enc("band"), token, null, 200);
        assertEquals(1, found.size());
        assertEquals(task, found.get(0).get("id").asText());
        assertEquals(0, suite("GET", "/search?q=" + enc("Private"), token, null, 200).size());
        assertEquals("SUITE_REQUEST", suite("GET", "/search?q=", token, null, 400).get("code").asText());

        JsonNode page = suite("GET", "/export/refs", token, null, 200);
        Set<String> itemFields = fields(fixture("suite-export-page.json").get("items").get(0));
        List<String> types = new ArrayList<>();
        for (JsonNode item : page.get("items")) {
            assertEquals(itemFields, fields(item), "export items carry only the contract fields");
            assertNotEquals(hidden, item.get("id").asText());
            types.add(item.get("type").asText());
        }
        assertTrue(types.containsAll(List.of("project", "task", "milestone")));
        assertTrue(page.get("next_cursor").isNull());

        JsonNode agenda = suite("GET", "/agenda?from=" + LocalDate.now() + "&to=" + LocalDate.now().plusDays(30), token, null, 200).get("items");
        assertEquals(List.of("deadline", "milestone"), List.of(agenda.get(0).get("kind").asText(), agenda.get(1).get("kind").asText()));
        assertEquals(fields(fixture("suite-ref.json")), fields(agenda.get(0).get("ref")));
        assertEquals("SUITE_REQUEST", suite("GET", "/agenda?from=2026-01-01&to=2027-06-01", token, null, 400).get("code").asText());

        // The same app pairs once: another code is refused while the pairing lasts.
        pairing.put("code", send("POST", "/api/suite/pairing-code", owner, null, 200).get("code").asText());
        assertEquals("SUITE_ALREADY_PAIRED", suite("POST", "/pair", null, pairing, 409).get("code").asText());

        // AssociaGo unpairs with its token, and the token stops working.
        suite("DELETE", "/pair", token, null, 204);
        assertEquals(401, call("GET", "/api/suite/v1/search?q=a", null, null, token).statusCode());
    }

    @Test
    void theExportPagesFollowTheCursorAndRefuseMalformedOnes() throws Exception {
        String owner = user("Owner");
        String project = project(owner, "Paged");
        for (int i = 0; i < 5; i++) {
            send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Task " + i), 201);
        }
        String token = pairByCode(owner);
        Set<String> seen = new LinkedHashSet<>();
        String cursor = null;
        int pages = 0;
        do {
            JsonNode page = suite("GET", "/export/refs?types=task,project&limit=2" + (cursor == null ? "" : "&cursor=" + cursor), token, null, 200);
            assertTrue(page.get("items").size() <= 2);
            for (JsonNode item : page.get("items")) assertTrue(seen.add(item.get("type").asText() + ":" + item.get("id").asText()));
            cursor = page.get("next_cursor").isNull() ? null : page.get("next_cursor").asText();
            pages++;
        } while (cursor != null && pages < 10);
        assertEquals(6, seen.size());
        assertEquals(3, pages);
        assertEquals(0, suite("GET", "/export/refs?types=task&updated_since=" + enc(Instant.now().plusSeconds(3600).toString()), token, null, 200).get("items").size());
        assertEquals(0, suite("GET", "/export/refs?types=member", token, null, 200).get("items").size());
        assertEquals("SUITE_REQUEST", suite("GET", "/export/refs?limit=201", token, null, 400).get("code").asText());
        assertEquals("SUITE_REQUEST", suite("GET", "/export/refs?cursor=not-a-cursor", token, null, 400).get("code").asText());
        assertEquals("SUITE_REQUEST", suite("GET", "/export/refs?types=Bad!", token, null, 400).get("code").asText());
    }

    @Test
    void wrongCodesLockPairingAndCancelTheOpenCode() throws Exception {
        String owner = user("Owner");
        String good = send("POST", "/api/suite/pairing-code", owner, null, 200).get("code").asText();
        ObjectNode request = (ObjectNode) fixture("suite-pairing.json").get("request").deepCopy();
        request.put("app", "associago");
        request.put("suiteBaseUrl", "http://example.org/api/suite/v1");
        request.put("code", good);
        assertEquals("SUITE_ADDRESS", suite("POST", "/pair", null, request, 400).get("code").asText());
        request.put("suiteBaseUrl", "http://127.0.0.1:18080/api/suite/v1");
        request.put("token", "short");
        assertEquals("SUITE_PAIRING_REQUEST", suite("POST", "/pair", null, request, 400).get("code").asText());
        request.set("token", fixture("suite-pairing.json").get("request").get("token"));
        request.put("code", "ZZZZZZZZ");
        for (int i = 0; i < 4; i++) assertEquals("SUITE_PAIRING_CODE", suite("POST", "/pair", null, request, 400).get("code").asText());
        assertEquals("SUITE_PAIRING_LOCKED", suite("POST", "/pair", null, request, 429).get("code").asText());
        request.put("code", good);
        assertEquals("SUITE_PAIRING_LOCKED", suite("POST", "/pair", null, request, 429).get("code").asText());
        // Once the lock passes, the code shown before it no longer works: the lock cancelled it.
        context.getBean(SuitePairingFailureRepository.class).deleteAll();
        assertEquals("SUITE_PAIRING_CODE", suite("POST", "/pair", null, request, 400).get("code").asText());
    }

    @Test
    void librePmPairsWithTheCodeAssociaGoShowsAndSendsItsEventsThroughTheOutbox() throws Exception {
        String owner = user("Owner");
        String other = user("Other");
        String address = "http://127.0.0.1:" + associago.getAddress().getPort() + "/api/suite/v1";
        assertEquals("SUITE_PAIRING_CODE", send("POST", "/api/suite/pair", owner, Map.of("code", "WRNGCDZZ", "suiteBaseUrl", address), 400).get("code").asText());
        assertEquals("SUITE_ADDRESS", send("POST", "/api/suite/pair", owner, Map.of("code", "ABCDEFGH", "suiteBaseUrl", "https://example.org/api/suite/v1"), 400).get("code").asText());
        JsonNode peer = send("POST", "/api/suite/pair", owner, Map.of("code", "abcdefgh", "suiteBaseUrl", address), 200);
        assertEquals("associago", peer.get("app").asText());
        assertEquals("Circolo di esempio", peer.get("label").asText());
        String librepmToken = received.get(0).get("token");
        assertEquals(base + "/api/suite/v1", received.get(0).get("url"));
        // The token LibrePM handed over is the one AssociaGo now uses to read.
        assertEquals(200, call("GET", "/api/suite/v1/search?q=x", null, null, librepmToken).statusCode());

        JsonNode status = send("GET", "/api/suite", other, null, 200);
        assertFalse(status.get("peer").get("pairedByMe").asBoolean());
        assertTrue(send("GET", "/api/suite", owner, null, 200).get("peer").get("pairedByMe").asBoolean());

        // A project the profile that paired can read is announced; one it cannot read is not.
        String project = project(owner, "Summer fair");
        project(other, "Not shared");
        JsonNode outbox = send("GET", "/api/suite", owner, null, 200).get("outbox");
        assertEquals(1, outbox.size());
        assertEquals("WAITING", outbox.get(0).get("state").asText());
        JsonNode first = send("POST", "/api/suite/outbox/" + outbox.get(0).get("id").asText() + "/retry", owner, null, 200).get("outbox").get(0);
        assertEquals("DELIVERED", first.get("state").asText());
        Map<String, String> delivered = received.stream().filter(r -> "event".equals(r.get("kind"))).findFirst().orElseThrow();
        assertEquals("Suite " + ASSOCIAGO_TOKEN, delivered.get("auth"));
        JsonNode event = json.readTree(delivered.get("body"));
        JsonNode contract = fixture("suite-event-project-created.json");
        assertEquals(fields(contract), fields(event));
        assertEquals(fields(contract.get("payload").get("refs").get(0)), fields(event.get("payload").get("refs").get(0)));
        assertEquals("librepm:project.created:" + project + ":1", event.get("event_key").asText());
        assertEquals("project.created", event.get("type").asText());

        // A refused delivery waits a minute and keeps its error; a completed deliverable is announced too.
        eventStatus = 503;
        String deliverable = send("POST", "/api/users/" + owner + "/projects/" + project + "/deliverables", owner,
                Map.of("name", "Poster"), 201).get("id").asText();
        send("PUT", "/api/users/" + owner + "/projects/" + project + "/deliverables/" + deliverable, owner, Map.of("progress", 100), 200);
        JsonNode waiting = send("GET", "/api/suite", owner, null, 200).get("outbox").get(0);
        assertEquals("librepm:deliverable.completed:" + deliverable + ":1", waiting.get("eventKey").asText());
        JsonNode retried = send("POST", "/api/suite/outbox/" + waiting.get("id").asText() + "/retry", owner, null, 200).get("outbox").get(0);
        assertEquals("WAITING", retried.get("state").asText());
        assertEquals(1, retried.get("attempts").asInt());
        assertEquals("BUSY", retried.get("lastError").asText());
        assertTrue(Instant.parse(retried.get("nextAttemptAt").asText()).isAfter(Instant.now().plusSeconds(30)));

        // A reporting period sent to the funder is heard as a published report, once, with the project's reference.
        String grants = "/api/projects/" + project + "/grants/reporting-periods";
        String period = send("POST", grants, owner, Map.of("name", "Q1", "periodStart", "2026-01-01", "periodEnd", "2026-03-31"), 200).get("id").asText();
        send("PUT", grants + "/" + period, owner, Map.of("status", "SUBMITTED"), 200);
        send("PUT", grants + "/" + period, owner, Map.of("status", "ACCEPTED"), 200);
        List<JsonNode> reports = new ArrayList<>();
        send("GET", "/api/suite", owner, null, 200).get("outbox").forEach(e -> { if ("report.published".equals(e.get("type").asText())) reports.add(e); });
        assertEquals(1, reports.size());
        assertEquals("librepm:report.published:" + period + ":1", reports.get(0).get("eventKey").asText());

        // Only the profile that paired unpairs; AssociaGo is told, and the pairing ends here.
        String peerId = peer.get("id").asText();
        assertEquals("SUITE_FORBIDDEN", send("DELETE", "/api/suite/peers/" + peerId, other, null, 403).get("code").asText());
        send("DELETE", "/api/suite/peers/" + peerId, owner, null, 204);
        assertTrue(received.stream().anyMatch(r -> ("DELETE /api/suite/v1/pair").equals(r.get("kind")) && ("Suite " + ASSOCIAGO_TOKEN).equals(r.get("auth"))));
        assertTrue(send("GET", "/api/suite", owner, null, 200).get("peer").isNull());
        assertEquals(401, call("GET", "/api/suite/v1/search?q=x", null, null, librepmToken).statusCode());
    }

    @Test
    void eventsFromAssociaGoAreKeptOnceAndTheirReferencesCached() throws Exception {
        String owner = user("Owner");
        String token = pairByCode(owner);
        ObjectNode event = json.createObjectNode();
        event.put("schema", 1);
        event.put("event_key", "associago:event.created:42:1");
        event.put("type", "event.created");
        event.put("occurred_at", "2026-12-17T10:00:00Z");
        event.putObject("payload").putArray("refs").add(fixture("suite-ref.json"));
        assertEquals("APPLIED", suite("POST", "/events", token, event, 200).get("outcome").asText());
        assertEquals("DUPLICATE", suite("POST", "/events", token, event, 200).get("outcome").asText());

        ObjectNode plain = event.deepCopy();
        plain.put("event_key", "associago:member.updated:7:3");
        plain.put("type", "member.updated");
        plain.putObject("payload").put("note", "nothing to link");
        assertEquals("IGNORED", suite("POST", "/events", token, plain, 200).get("outcome").asText());

        // A key in another app's name, a missing instant or another schema is malformed.
        ObjectNode forged = event.deepCopy();
        forged.put("event_key", "librepm:project.created:1:1");
        assertEquals("SUITE_EVENT", suite("POST", "/events", token, forged, 400).get("code").asText());
        ObjectNode undated = event.deepCopy();
        undated.put("event_key", "associago:event.created:43:1");
        undated.remove("occurred_at");
        assertEquals("SUITE_EVENT", suite("POST", "/events", token, undated, 400).get("code").asText());
        assertEquals(401, call("POST", "/api/suite/v1/events", null, event, null).statusCode());
    }

    String pairByCode(String owner) throws Exception {
        ObjectNode request = (ObjectNode) fixture("suite-pairing.json").get("request").deepCopy();
        request.put("app", "associago");
        request.put("code", send("POST", "/api/suite/pairing-code", owner, null, 200).get("code").asText());
        return suite("POST", "/pair", null, request, 200).get("token").asText();
    }

    JsonNode fixture(String name) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/contracts/" + name)) {
            return json.readTree(in);
        }
    }

    static Set<String> fields(JsonNode node) {
        Set<String> out = new TreeSet<>();
        node.fieldNames().forEachRemaining(out::add);
        return out;
    }

    static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "suite-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
    }

    JsonNode suite(String method, String path, String token, Object body, int expected) throws Exception {
        HttpResponse<String> response = call(method, "/api/suite/v1" + path, null, body, token);
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }

    HttpResponse<String> call(String method, String path, String actor, Object body, String suiteToken) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        if (suiteToken != null) request.header("Authorization", "Suite " + suiteToken);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpResponse<String> response = call(method, path, actor, body, null);
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

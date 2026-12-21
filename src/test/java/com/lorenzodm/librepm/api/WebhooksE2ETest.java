package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.WebhookDeliveryRepository;
import com.lorenzodm.librepm.repository.WebhookEndpointRepository;
import com.lorenzodm.librepm.service.webhook.Webhooks;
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
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Outbound webhooks of a profile, against a real receiver: the destination rules, the secret shown once and kept
 * sealed, events of the projects the profile reads only, the signature the receiver recomputes, references without
 * descriptions, retries with the failure kept, a manual retry, the test delivery and removal with the profile.
 */
class WebhooksE2ETest {

    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    static HttpServer receiver;
    static String hook;
    static final LinkedBlockingQueue<Received> received = new LinkedBlockingQueue<>();
    static final AtomicInteger answer = new AtomicInteger(200);
    final HttpClient http = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

    record Received(String path, Map<String, String> headers, String body) {}

    @BeforeAll
    static void start() throws Exception {
        startReceiver();
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false", "LIBREPM_SECRET_KEY=" + newKey())
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    static String newKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    /** The receiver of the webhooks: keeps what arrives and answers with {@link #answer}. */
    static void startReceiver() throws Exception {
        receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        receiver.createContext("/", exchange -> {
            Map<String, String> headers = new HashMap<>();
            exchange.getRequestHeaders().forEach((name, values) -> headers.put(name.toLowerCase(Locale.ROOT), values.get(0)));
            received.add(new Received(exchange.getRequestURI().getPath(), headers,
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            exchange.sendResponseHeaders(answer.get(), -1);
            exchange.close();
        });
        receiver.start();
        hook = "http://127.0.0.1:" + receiver.getAddress().getPort();
    }

    @AfterAll
    static void stop() throws Exception {
        if (context != null) context.close();
        if (receiver != null) receiver.stop(0);
    }

    @BeforeEach
    void clear() {
        received.clear();
        answer.set(200);
    }

    @Test
    void aDestinationFollowsTheNetworkRulesAndItsSecretIsShownOnce() throws Exception {
        String owner = user("Owner");
        Map<String, Object> inside = new HashMap<>(Map.of("name", "Local script", "url", hook + "/in", "events", List.of("task.completed")));
        assertTrue(send("POST", "/api/outbound-webhooks", owner, inside, 400).toString().contains("private network"));
        send("POST", "/api/outbound-webhooks", owner, Map.of("name", "Plain", "url", "http://93.184.216.34/in", "events", List.of("task.completed")), 400);
        send("POST", "/api/outbound-webhooks", owner, Map.of("name", "Nothing", "url", hook, "events", List.of(), "allowPrivateNetwork", true), 400);
        send("POST", "/api/outbound-webhooks", owner, Map.of("name", "Odd", "url", hook, "events", List.of("user.deleted"), "allowPrivateNetwork", true), 400);
        send("POST", "/api/outbound-webhooks", owner, Map.of("name", " ", "url", hook, "events", List.of("task.completed"), "allowPrivateNetwork", true), 400);

        inside.put("allowPrivateNetwork", true);
        JsonNode created = send("POST", "/api/outbound-webhooks", owner, inside, 201);
        String secret = created.get("secret").asText();
        assertTrue(secret.matches("^whsec_[A-Za-z0-9_-]{43}$"), secret);
        assertEquals(List.of("task.completed"), strings(created.get("events")));

        JsonNode status = send("GET", "/api/outbound-webhooks", owner, null, 200);
        assertTrue(status.get("secretsAvailable").asBoolean());
        assertEquals(Webhooks.EVENTS, strings(status.get("events")));
        assertEquals(1, status.get("endpoints").size());
        assertFalse(status.toString().contains(secret), "the secret is shown only when created");
        String stored = context.getBean(WebhookEndpointRepository.class).findById(created.get("id").asText()).orElseThrow().getSecret();
        assertFalse(stored.contains(secret), "the secret is kept sealed");

        // Another profile neither sees nor removes it.
        String other = user("Other");
        assertEquals(0, send("GET", "/api/outbound-webhooks", other, null, 200).get("endpoints").size());
        send("DELETE", "/api/outbound-webhooks/" + created.get("id").asText(), other, null, 404);
        send("POST", "/api/outbound-webhooks/" + created.get("id").asText() + "/test", other, null, 404);
    }

    @Test
    void eventsOfReadableProjectsArriveSignedWithReferencesOnly() throws Exception {
        String owner = user("Owner");
        String stranger = user("Stranger");
        JsonNode endpoint = endpoint(owner, "/owner", List.of("project.created", "task.created", "task.completed"));
        endpoint(stranger, "/stranger", List.of("project.created", "task.created", "task.completed"));
        String secret = endpoint.get("secret").asText();

        String project = project(owner, "Spring fair");
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Book the hall", "description", "Call the parish office"), 201).get("id").asText();
        send("PATCH", "/api/users/" + owner + "/projects/" + project + "/tasks/" + task + "/status", owner, Map.of("statusId", doneStatus()), 200);
        // Back and done again: the completion is sent once.
        send("PATCH", "/api/users/" + owner + "/projects/" + project + "/tasks/" + task + "/status", owner, Map.of("statusId", openStatus()), 200);
        send("PATCH", "/api/users/" + owner + "/projects/" + project + "/tasks/" + task + "/status", owner, Map.of("statusId", doneStatus()), 200);

        assertTrue(received.isEmpty(), "events wait in the queue until the delivery round");
        context.getBean(Webhooks.class).deliverDue();
        List<Received> got = new ArrayList<>(received);
        assertEquals(List.of("project.created", "task.created", "task.completed"), got.stream().map(r -> r.headers().get("x-librepm-event")).toList());
        assertTrue(got.stream().allMatch(r -> r.path().equals("/owner")), "the stranger's destination hears nothing of a project it cannot read");

        for (Received r : got) {
            long timestamp = Long.parseLong(r.headers().get("x-librepm-timestamp"));
            assertEquals(Webhooks.signature(secret, timestamp, r.body()), r.headers().get("x-librepm-signature"));
            assertTrue(r.headers().get("x-librepm-signature").matches("^sha256=[0-9a-f]{64}$"));
            assertEquals("application/json", r.headers().get("content-type"));
            JsonNode body = json.readTree(r.body());
            assertEquals(r.headers().get("x-librepm-delivery"), body.get("id").asText());
            assertEquals(project, body.at("/data/project/id").asText());
            assertTrue(body.at("/data/project/code").asText().matches("^LPM-\\d{4}-\\d{3}$"));
            assertFalse(r.body().contains("parish"), "descriptions do not travel");
        }
        JsonNode completed = json.readTree(got.get(2).body());
        assertEquals(task, completed.at("/data/subject/id").asText());
        assertEquals("task", completed.at("/data/subject/type").asText());
        assertEquals("Book the hall", completed.at("/data/subject/label").asText());

        // Sent once: another round has nothing to send.
        received.clear();
        context.getBean(Webhooks.class).deliverDue();
        assertTrue(received.isEmpty());
        JsonNode deliveries = send("GET", "/api/outbound-webhooks", owner, null, 200).get("deliveries");
        assertEquals(3, deliveries.size());
        for (JsonNode d : deliveries) assertEquals("DELIVERED", d.get("state").asText());
    }

    @Test
    void aFailedDeliveryKeepsItsErrorWaitsAndCanBeRetried() throws Exception {
        String owner = user("Owner");
        JsonNode endpoint = endpoint(owner, "/flaky", List.of("project.created"));
        answer.set(500);
        project(owner, "Autumn market");
        Webhooks webhooks = context.getBean(Webhooks.class);
        webhooks.deliverDue();
        assertEquals(1, received.size());

        JsonNode delivery = send("GET", "/api/outbound-webhooks", owner, null, 200).get("deliveries").get(0);
        assertEquals("WAITING", delivery.get("state").asText());
        assertEquals(1, delivery.get("attempts").asInt());
        assertEquals(500, delivery.get("lastStatus").asInt());
        assertEquals("HTTP 500", delivery.get("lastError").asText());
        assertEquals("Local script", delivery.get("endpointName").asText());

        // Not due yet: the next round waits.
        received.clear();
        webhooks.deliverDue();
        assertTrue(received.isEmpty());

        answer.set(204);
        JsonNode retried = send("POST", "/api/outbound-webhooks/deliveries/" + delivery.get("id").asText() + "/retry", owner, null, 200);
        assertEquals("DELIVERED", retried.get("state").asText());
        assertEquals(1, received.size());
        send("POST", "/api/outbound-webhooks/deliveries/" + delivery.get("id").asText() + "/retry", owner, null, 404);

        // The test delivery goes now and shows how it went.
        received.clear();
        JsonNode test = send("POST", "/api/outbound-webhooks/" + endpoint.get("id").asText() + "/test", owner, null, 200);
        assertEquals("DELIVERED", test.get("state").asText());
        assertEquals("webhook.test", received.take().headers().get("x-librepm-event"));
        answer.set(404);
        JsonNode missed = send("POST", "/api/outbound-webhooks/" + endpoint.get("id").asText() + "/test", owner, null, 200);
        assertEquals("WAITING", missed.get("state").asText());
        assertEquals("HTTP 404", missed.get("lastError").asText());
    }

    @Test
    void destinationsGoAwayWithTheirDeliveriesAndWithTheProfile() throws Exception {
        String owner = user("Owner");
        JsonNode first = endpoint(owner, "/a", List.of("project.created"));
        endpoint(owner, "/b", List.of("project.created"));
        project(owner, "Winter fair");
        WebhookDeliveryRepository deliveries = context.getBean(WebhookDeliveryRepository.class);
        WebhookEndpointRepository endpoints = context.getBean(WebhookEndpointRepository.class);
        assertEquals(2, deliveries.findAll().stream().filter(d -> endpoints.findById(d.getEndpointId())
                .map(e -> e.getOwnerUserId().equals(owner)).orElse(false)).count());

        send("DELETE", "/api/outbound-webhooks/" + first.get("id").asText(), owner, null, 204);
        assertTrue(deliveries.findAll().stream().noneMatch(d -> d.getEndpointId().equals(first.get("id").asText())));
        assertEquals(1, send("GET", "/api/outbound-webhooks", owner, null, 200).get("endpoints").size());

        send("DELETE", "/api/bootstrap/profiles/" + owner, owner, null, 204);
        assertEquals(0, endpoints.findByOwnerUserIdOrderByCreatedAtAsc(owner).size());
        context.getBean(Webhooks.class).deliverDue();
        assertTrue(received.isEmpty(), "nothing is sent for a profile that is gone");
    }

    JsonNode endpoint(String owner, String path, List<String> events) throws Exception {
        return send("POST", "/api/outbound-webhooks", owner,
                Map.of("name", "Local script", "url", hook + path, "events", events, "allowPrivateNetwork", true), 201);
    }

    String doneStatus() throws Exception {
        return status("DONE");
    }

    String openStatus() throws Exception {
        return status("TODO");
    }

    String status(String category) throws Exception {
        for (JsonNode s : send("GET", "/api/task-statuses", null, null, 200)) {
            if (category.equals(s.get("category").asText())) return s.get("id").asText();
        }
        throw new AssertionError("No status of category " + category);
    }

    String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "hook-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }

    static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asText()));
        return out;
    }
}

package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.core.entity.WebhookDelivery;
import com.lorenzodm.librepm.core.entity.WebhookEndpoint;
import com.lorenzodm.librepm.repository.WebhookDeliveryRepository;
import com.lorenzodm.librepm.repository.WebhookEndpointRepository;
import com.lorenzodm.librepm.service.webhook.Webhooks;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * A destination whose address cannot even be parsed (stored before the current rules, or edited in the database)
 * fails its own delivery as unreachable; the deliveries queued after it still leave in the same round.
 */
class WebhookQueueContinuesE2ETest {

    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    static HttpServer receiver;
    static final AtomicInteger arrived = new AtomicInteger();
    final HttpClient http = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() throws Exception {
        receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        receiver.createContext("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            arrived.incrementAndGet();
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        receiver.start();
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false", "LIBREPM_SECRET_KEY=" + Base64.getEncoder().encodeToString(key))
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
        if (receiver != null) receiver.stop(0);
    }

    @Test
    void aMalformedAddressFailsOnlyItsOwnDelivery() throws Exception {
        String owner = send("POST", "/api/users", null, Map.of("username", "queue-" + UUID.randomUUID(),
                "displayName", "Queue", "password", "password123"), 201).get("id").asText();
        String good = send("POST", "/api/outbound-webhooks", owner, Map.of("name", "Receiver",
                "url", "http://127.0.0.1:" + receiver.getAddress().getPort() + "/in", "events", List.of("task.completed"),
                "allowPrivateNetwork", true), 201).get("id").asText();

        WebhookEndpointRepository endpoints = context.getBean(WebhookEndpointRepository.class);
        WebhookEndpoint receiverEndpoint = endpoints.findById(good).orElseThrow();
        WebhookEndpoint broken = new WebhookEndpoint();
        broken.setOwnerUserId(owner);
        broken.setName("Broken");
        broken.setUrl("http://bad host/in");
        broken.setSecret(receiverEndpoint.getSecret());
        broken.setEvents("task.completed");
        broken.setAllowPrivateNetwork(true);
        endpoints.save(broken);

        WebhookDeliveryRepository deliveries = context.getBean(WebhookDeliveryRepository.class);
        String first = deliveries.save(delivery(broken.getId(), "first")).getId();
        Thread.sleep(20);
        String second = deliveries.save(delivery(good, "second")).getId();

        context.getBean(Webhooks.class).deliverDue();

        WebhookDelivery failed = deliveries.findById(first).orElseThrow();
        assertEquals("UNREACHABLE", failed.getLastError());
        assertEquals(1, failed.getAttempts());
        assertNull(failed.getDeliveredAt());
        WebhookDelivery delivered = deliveries.findById(second).orElseThrow();
        assertNotNull(delivered.getDeliveredAt(), "the delivery after the broken one still leaves");
        assertEquals(204, delivered.getLastStatus());
        assertEquals(1, arrived.get());
    }

    static WebhookDelivery delivery(String endpoint, String key) {
        WebhookDelivery delivery = new WebhookDelivery();
        delivery.setEndpointId(endpoint);
        delivery.setEventKey("queue-" + key);
        delivery.setType("task.completed");
        delivery.setPayload("{\"id\":\"queue-" + key + "\"}");
        return delivery;
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

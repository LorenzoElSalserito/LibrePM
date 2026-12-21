package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A task editor opened before time was recorded may send Actual Hours cleared: the save succeeds and the hours stay
 * the sum of the recorded time, on a real SQLite database built by the migrations.
 */
class TaskRecordedEffortE2ETest {

    @TempDir static Path data;
    private static ConfigurableApplicationContext context;
    private static String base;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() {
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false")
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
    }

    @Test
    void clearingActualHoursOnATaskWithRecordedTimeKeepsTheRecordedSum() throws Exception {
        String owner = send("POST", "/api/users", null, Map.of("username", "effort-" + UUID.randomUUID(),
                "displayName", "Titolare", "password", "password123"), 201, null).get("id").asText();
        String tasks = "/api/users/" + owner + "/projects/"
                + send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Ore"), 201, null).get("id").asText() + "/tasks";
        String task = send("POST", tasks, owner, Map.of("title", "Con tempo"), 201, null).get("id").asText();
        send("POST", "/api/time-entries", owner, Map.of("taskId", task, "entryDate", "2030-01-10", "durationMinutes", 90), 201, null);

        send("PUT", tasks + "/" + task, owner, Map.of("title", "Rinominato"), 200, "actualEffortHours");
        JsonNode saved = send("GET", tasks + "/" + task, owner, null, 200, null);
        assertEquals("Rinominato", saved.get("title").asText());
        assertEquals(1.5, saved.get("actualEffortHours").asDouble());
        assertEquals(90, saved.get("actualEffort").asInt());

        // Without recorded time the field is still cleared as asked.
        String plain = send("POST", tasks, owner, Map.of("title", "Senza tempo", "actualEffortHours", 2), 201, null).get("id").asText();
        send("PUT", tasks + "/" + plain, owner, Map.of("title", "Senza tempo"), 200, "actualEffortHours");
        assertTrue(send("GET", tasks + "/" + plain, owner, null, 200, null).get("actualEffortHours").isNull());
    }

    private JsonNode send(String method, String path, String actor, Object body, int expected, String clearFields) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        if (clearFields != null) request.header("X-LibrePM-Clear-Fields", clearFields);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

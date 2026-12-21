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

/**
 * A task known only by its id (a suite deep link) leads to its project in one request, and only for someone who reads
 * that project. Real application on SQLite.
 */
class TaskLocationE2ETest {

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
    void aTaskLeadsToItsProjectForWhoeverReadsIt() throws Exception {
        String owner = person("Titolare");
        String viewer = person("Lettrice");
        String stranger = person("Estranea");
        String project = project(owner);
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Collegata"), 201)
                .get("id").asText();
        project(stranger);

        assertEquals(project, send("GET", "/api/users/" + owner + "/tasks/" + task + "/project", owner, null, 200).get("projectId").asText());
        assertEquals(project, send("GET", "/api/users/" + viewer + "/tasks/" + task + "/project", viewer, null, 200).get("projectId").asText());
        // Someone outside the project, or a task that does not exist: the same answer, nothing leaks.
        JsonNode outside = send("GET", "/api/users/" + stranger + "/tasks/" + task + "/project", stranger, null, 404);
        JsonNode missing = send("GET", "/api/users/" + stranger + "/tasks/" + UUID.randomUUID() + "/project", stranger, null, 404);
        assertEquals(missing.get("message").asText(), outside.get("message").asText());
        // The header names the caller too: a reader cannot ask on behalf of someone who does not read the project.
        send("GET", "/api/users/" + viewer + "/tasks/" + task + "/project", stranger, null, 404);
    }

    private String person(String label) throws Exception {
        String username = "loc" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return send("POST", "/api/users", null, Map.of("username", username, "displayName", label, "password", "password123"), 201)
                .get("id").asText();
    }

    private String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Collegamenti"), 201).get("id").asText();
    }

    private JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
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

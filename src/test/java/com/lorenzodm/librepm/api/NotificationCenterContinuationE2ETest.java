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
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The notification center read in pieces while notifications are removed in between, and notifications that lead to an
 * item deleted since. Real application on SQLite.
 */
class NotificationCenterContinuationE2ETest {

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
    void readingOnAfterTheLastOneShownSkipsNothingThatWasRemovedInBetween() throws Exception {
        String owner = person("Titolare");
        String dev = person("Sviluppatrice");
        String project = project(owner);
        member(owner, project, dev);
        for (int i = 0; i < 6; i++) task(owner, project, "Compito " + i, dev);

        List<String> everything = ids(center(dev, "?types=TASK_ASSIGNED&size=50").get("items"));
        assertEquals(6, everything.size());

        JsonNode first = center(dev, "?types=TASK_ASSIGNED&size=2");
        List<String> shown = ids(first.get("items"));
        assertEquals(everything.subList(0, 2), shown);
        // Removing the first one shown moves the others up one place: the second page by number would skip one.
        send("DELETE", "/api/notifications/" + shown.get(0), dev, null, 204);
        JsonNode last = first.get("items").get(1);
        JsonNode next = center(dev, "?types=TASK_ASSIGNED&size=2&after="
                + URLEncoder.encode(last.get("createdAt").asText(), StandardCharsets.UTF_8) + "&afterId=" + last.get("id").asText());
        assertEquals(everything.subList(2, 4), ids(next.get("items")));
        assertEquals(5, next.get("total").asInt());
        assertEquals(everything.subList(3, 5), ids(center(dev, "?types=TASK_ASSIGNED&size=2&page=1").get("items")));

        send("GET", "/api/notifications?after=2026-12-20T10:00:00Z", dev, null, 400);
    }

    @Test
    void aDeletedItemTakesItsNotificationsWithIt() throws Exception {
        String owner = person("Titolare");
        String dev = person("Sviluppatrice");
        String devName = username(dev);
        String project = project(owner);
        member(owner, project, dev);

        String task = task(owner, project, "Da togliere", dev);
        String kept = task(owner, project, "Da tenere", dev);
        String page = send("POST", "/api/projects/" + project + "/wiki", owner,
                Map.of("title", "Accoglienza", "content", "Ciao @" + devName), 200).get("id").asText();
        String note = send("POST", "/api/projects/" + project + "/notes", owner,
                Map.of("title", "Verbale", "content", "Grazie @" + devName), 201).get("id").asText();
        assertEquals(2, center(dev, "?types=TASK_ASSIGNED").get("total").asInt());
        assertEquals(2, center(dev, "?types=MENTION").get("total").asInt());

        send("DELETE", "/api/users/" + owner + "/projects/" + project + "/tasks/" + task, owner, null, 204);
        send("DELETE", "/api/projects/" + project + "/wiki/" + page, owner, null, 204);
        send("DELETE", "/api/notes/" + note, owner, null, 204);

        JsonNode assigned = center(dev, "?types=TASK_ASSIGNED");
        assertEquals(1, assigned.get("total").asInt());
        assertEquals(kept, assigned.get("items").get(0).get("referenceId").asText());
        assertEquals(0, center(dev, "?types=MENTION").get("total").asInt());
    }

    private JsonNode center(String person, String query) throws Exception {
        return send("GET", "/api/notifications" + query, person, null, 200);
    }

    private static List<String> ids(JsonNode items) {
        List<String> ids = new ArrayList<>();
        items.forEach(item -> ids.add(item.get("id").asText()));
        return ids;
    }

    private final Map<String, String> usernames = new HashMap<>();

    private String person(String label) throws Exception {
        String username = "cont" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String id = send("POST", "/api/users", null, Map.of("username", username, "displayName", label, "password", "password123"), 201)
                .get("id").asText();
        usernames.put(id, username);
        return id;
    }

    private String username(String id) {
        return usernames.get(id);
    }

    private String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Centro"), 201).get("id").asText();
    }

    private void member(String owner, String project, String person) throws Exception {
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", person, "role", "EDITOR"), 200);
    }

    private String task(String owner, String project, String title, String assignee) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", title, "assignedToId", assignee), 201).get("id").asText();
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

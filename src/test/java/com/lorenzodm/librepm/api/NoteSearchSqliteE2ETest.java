package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoteSearchSqliteE2ETest {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @TempDir
    Path temporaryDirectory;

    @Test
    void searchKeepsOwnerBoundarySoftDeleteAndLiteralContainsOnRealSqlite() throws Exception {
        Path data = temporaryDirectory.resolve("notes");
        Files.createDirectories(data);
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"))) {
            String base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
            String alice = post(base, "/users", null, Map.of("username", "note-search-alice", "displayName", "Alice", "password", "password123"), 201).get("id").asText();
            String bob = post(base, "/users", null, Map.of("username", "note-search-bob", "displayName", "Bob", "password", "password123"), 201).get("id").asText();
            String shared = post(base, "/users/" + alice + "/projects", alice, Map.of("name", "Shared notes"), 201).get("id").asText();
            String privateProject = post(base, "/users/" + bob + "/projects", bob, Map.of("name", "Bob private notes"), 201).get("id").asText();
            post(base, "/users/" + alice + "/projects/" + shared + "/members", alice, Map.of("userId", bob, "role", "EDITOR"), 200);

            String byTitle = note(base, shared, alice, "NeEdLe title", "Plain body");
            String byContent = note(base, shared, alice, "Content match", "Prefix NEEDLE suffix");
            String removed = note(base, shared, alice, "Needle removed", "Needle removed body");
            String unrelated = note(base, shared, alice, "Unrelated", "Ordinary body");
            String foreignPrivate = note(base, privateProject, bob, "Bob private", "Needle private body");
            String foreignShared = note(base, shared, bob, "Bob shared", "Needle shared body");
            send(HttpRequest.newBuilder(URI.create(base + "/notes/" + removed)).DELETE(), alice, 204);

            assertEquals(Set.of(byTitle, byContent), ids(search(base, alice, "needle")));
            assertEquals(Set.of(byTitle, byContent), ids(search(base, alice, "NEEDLE")));
            assertEquals(Set.of(foreignPrivate, foreignShared), ids(search(base, bob, "needle")));
            assertEquals(Set.of(byTitle, byContent, unrelated), ids(search(base, alice, "  ")));

            // Readable collaboration does not widen the legacy owner-only search.
            assertEquals(foreignShared, send(HttpRequest.newBuilder(URI.create(base + "/notes/" + foreignShared)).GET(), alice, 200).get("id").asText());

            String literal = note(base, shared, alice, "Literal%_!", "Literal symbols");
            note(base, shared, alice, "LiteralXY!", "Not a literal match");
            assertEquals(Set.of(literal), ids(search(base, alice, "literal%_!")));
            assertEquals(Set.of(literal), ids(search(base, alice, "%")));
            assertEquals(Set.of(literal), ids(search(base, alice, "_")));
        }
    }

    private String note(String base, String project, String user, String title, String content) throws Exception {
        return post(base, "/projects/" + project + "/notes", user, Map.of("title", title, "content", content), 201).get("id").asText();
    }

    private JsonNode search(String base, String user, String query) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + "/notes?search=" + URLEncoder.encode(query, StandardCharsets.UTF_8))).GET(), user, 200);
    }

    private JsonNode post(String base, String path, String user, Object body, int expected) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + path)).POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))), user, expected);
    }

    private JsonNode send(HttpRequest.Builder request, String user, int expected) throws Exception {
        request.header("Content-Type", "application/json");
        if (user != null) request.header("X-User-Id", user);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), () -> request.build().method() + " " + request.build().uri() + " -> " + response.body());
        return response.body().isBlank() ? json.nullNode() : json.readTree(response.body());
    }

    private Set<String> ids(JsonNode notes) {
        Set<String> ids = new HashSet<>();
        notes.forEach(note -> ids.add(note.get("id").asText()));
        return ids;
    }
}

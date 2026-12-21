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

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The file vault of a project on a real SQLite database: versions of an attachment, earlier versions kept on this
 * computer, the integrity check against the recorded SHA-256, permissions and the removal of a file with its history.
 */
class FileVaultE2ETest {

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
    void aFileKeepsItsVersionsAndTheEarlierOnesStayOnThisComputer() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Archivio");
        String asset = upload("/api/projects/" + project + "/assets", owner, "piano.txt", "prima stesura", null, 201).get("id").asText();
        String vault = "/api/projects/" + project + "/assets/" + asset;

        JsonNode only = send("GET", vault + "/versions", owner, 200);
        assertEquals(1, only.size(), "a file never replaced has the version it was uploaded with");
        assertEquals(1, only.get(0).get("versionNumber").asInt());
        assertTrue(only.get(0).get("current").asBoolean());
        assertEquals(sha256("prima stesura"), only.get(0).get("checksum").asText());

        upload(vault + "/versions", owner, "piano.txt", "x", "c".repeat(1_001), 400);
        upload(vault + "/versions", owner, "piano.txt", "", null, 400);
        JsonNode second = upload(vault + "/versions", owner, "piano-v2.txt", "seconda stesura", "dopo la riunione", 201);
        assertEquals(2, second.get("versionNumber").asInt());
        assertEquals("Titolare", second.get("uploadedBy").asText());
        assertEquals("dopo la riunione", second.get("comment").asText());

        JsonNode versions = send("GET", vault + "/versions", owner, 200);
        assertEquals(List.of(2, 1), List.of(versions.get(0).get("versionNumber").asInt(), versions.get(1).get("versionNumber").asInt()));
        assertFalse(versions.get(1).get("current").asBoolean());
        assertTrue(versions.get(1).get("availableHere").asBoolean());
        JsonNode current = send("GET", "/api/assets/" + asset, owner, 200);
        assertEquals("piano-v2.txt", current.get("fileName").asText());
        assertEquals(sha256("seconda stesura"), current.get("checksum").asText());
        assertEquals("seconda stesura", text("/api/assets/" + asset + "/download", owner, 200));
        assertEquals("prima stesura", text(vault + "/versions/1/download", owner, 200));
        text(vault + "/versions/9/download", owner, 404);

        JsonNode check = send("GET", vault + "/integrity", owner, 200);
        assertEquals("INTACT", check.get("status").asText());
        assertEquals(sha256("seconda stesura"), check.get("expected").asText());
        assertEquals("INTACT", check.get("versions").get(0).get("status").asText());

        // Bytes changed on this disk, an earlier version gone: the check says so instead of trusting the records.
        Files.writeString(local(current.get("filePath").asText()), "manomesso");
        Files.delete(local(firstPath(asset)));
        check = send("GET", vault + "/integrity", owner, 200);
        assertEquals("CHANGED", check.get("status").asText());
        assertEquals(sha256("manomesso"), check.get("actual").asText());
        assertEquals("MISSING", check.get("versions").get(0).get("status").asText());
        assertFalse(send("GET", vault + "/versions", owner, 200).get(1).get("availableHere").asBoolean());
        text(vault + "/versions/1/download", owner, 404);
    }

    @Test
    void readersCheckFilesWritersAddVersionsAndAFileGoesWithItsHistory() throws Exception {
        String owner = user("Titolare");
        String viewer = user("Revisore");
        String project = project(owner, "Permessi");
        String other = project(owner, "Altro");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        String asset = upload("/api/projects/" + project + "/assets", owner, "bilancio.csv", "a;b", null, 201).get("id").asText();
        String vault = "/api/projects/" + project + "/assets/" + asset;

        assertEquals(1, send("GET", vault + "/versions", viewer, 200).size());
        assertEquals("INTACT", send("GET", vault + "/integrity", viewer, 200).get("status").asText());
        upload(vault + "/versions", viewer, "bilancio.csv", "c;d", null, 403);
        send("GET", "/api/projects/" + other + "/assets/" + asset + "/versions", owner, 404);
        send("GET", "/api/projects/" + other + "/assets/" + asset + "/integrity", owner, 404);
        String stranger = user("Estraneo");
        send("GET", vault + "/integrity", stranger, 403);
        upload(vault + "/versions", stranger, "bilancio.csv", "c;d", null, 403);

        // A catalog member writes tasks but not the project: new versions of a task's files only.
        String member = user("Membro");
        String members = "/api/users/" + owner + "/projects/" + project + "/members";
        send("POST", members, owner, Map.of("userId", member, "role", "EDITOR"), 200);
        send("PATCH", members + "/" + member + "/role", owner, Map.of("systemRoleId", "role-member"), 200);
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Inventario"), 201).get("id").asText();
        String taskFile = upload("/api/tasks/" + task + "/assets", owner, "elenco.csv", "x", null, 201).get("id").asText();
        assertEquals(2, upload("/api/projects/" + project + "/assets/" + taskFile + "/versions", member, "elenco.csv", "y", null, 201)
                .get("versionNumber").asInt());
        upload(vault + "/versions", member, "bilancio.csv", "c;d", null, 403);

        upload(vault + "/versions", owner, "bilancio.csv", "c;d", null, 201);
        Path first = local(firstPath(asset));
        assertTrue(Files.isRegularFile(first));
        send("DELETE", "/api/assets/" + asset, owner, 204);
        assertFalse(Files.exists(first), "the earlier versions kept here go with the file");
        send("GET", vault + "/versions", owner, 404);
    }

    /** The stored path of version 1: the API never shows where files live. */
    private String firstPath(String asset) {
        return context.getBean(com.lorenzodm.librepm.repository.AssetVersionRepository.class)
                .findByAssetIdOrderByVersionNumberDesc(asset).getLast().getFilePath();
    }

    private Path local(String relativePath) {
        return data.resolve("assets").resolve(relativePath);
    }

    private static String sha256(String text) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "vault-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
    }

    private JsonNode upload(String path, String actor, String name, String content, String comment, int expected) throws Exception {
        String boundary = "vault" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name
                + "\"\r\nContent-Type: text/plain\r\n\r\n" + content + "\r\n").getBytes(StandardCharsets.UTF_8));
        if (comment != null) {
            body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"comment\"\r\n\r\n" + comment + "\r\n")
                    .getBytes(StandardCharsets.UTF_8));
        }
        body.writeBytes(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", actor)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), "POST " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }

    private String text(String path, String actor, int expected) throws Exception {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).header("X-User-Id", actor).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), "GET " + path + ": " + response.body());
        return response.body();
    }

    private JsonNode send(String method, String path, String actor, int expected) throws Exception {
        return send(method, path, actor, null, expected);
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

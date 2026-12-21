package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The workspace as a package on a real SQLite database: the ZIP carries a manifest with counts and SHA-256; a package
 * changed after the export, or with files added or missing, is refused before anything is written. After an import,
 * what was saved is compared with the file and every difference becomes a recovery case, closed only after the
 * corrected value passes a new check; leaving it for later keeps it open.
 */
class WorkspacePackageE2ETest {

    @TempDir static Path data;
    private static ConfigurableApplicationContext context;
    private static String base;
    private static JdbcTemplate jdbc;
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
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    @Test
    void aPackageIsCheckedWholeAndDifferencesAreRecoveredOneByOne() throws Exception {
        String owner = user("pkg.titolare", "Titolare");
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Bilancio"), 201).get("id").asText();
        send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Chiudere i conti"), 201);

        byte[] pkg = download("/api/users/" + owner + "/workspace/package", owner);
        Map<String, byte[]> files = unzip(pkg);
        assertEquals(Set.of("manifest.json", "workspace.json"), files.keySet());
        JsonNode manifest = json.readTree(files.get("manifest.json"));
        assertEquals("librepm-workspace-package", manifest.get("format").asText());
        assertEquals(1, manifest.get("counts").get("projects").asInt());
        assertEquals(1, manifest.get("counts").get("tasks").asInt());
        JsonNode listed = manifest.get("files").get(0);
        assertEquals("workspace.json", listed.get("name").asText());
        assertEquals(sha256(files.get("workspace.json")), listed.get("sha256").asText());

        // Into another profile: refused whole when the package was changed, added to or cut.
        String other = user("pkg.altro", "Altro");
        String path = "/api/users/" + other + "/workspace/package";
        Map<String, byte[]> changed = new LinkedHashMap<>(files);
        changed.put("workspace.json", new String(files.get("workspace.json"), StandardCharsets.UTF_8)
                .replace("Chiudere i conti", "Chiudere i cont!").getBytes(StandardCharsets.UTF_8));
        assertEquals("PACKAGE_CHECKSUM", upload(path, other, UUID.randomUUID().toString(), "p.zip", zip(changed), 400).get("message").asText());
        Map<String, byte[]> added = new LinkedHashMap<>(files);
        added.put("extra.txt", "x".getBytes(StandardCharsets.UTF_8));
        assertEquals("PACKAGE_EXTRA_FILE", upload(path, other, UUID.randomUUID().toString(), "p.zip", zip(added), 400).get("message").asText());
        assertEquals("PACKAGE_NO_MANIFEST", upload(path, other, UUID.randomUUID().toString(), "p.zip",
                zip(Map.of("workspace.json", files.get("workspace.json"))), 400).get("message").asText());
        assertEquals("PACKAGE_UNREADABLE", upload(path, other, UUID.randomUUID().toString(), "p.zip", "not a zip".getBytes(StandardCharsets.UTF_8), 400).get("message").asText());
        assertEquals(0, projects(other));

        upload(path, other, null, "p.zip", pkg, 400);
        String key = UUID.randomUUID().toString();
        JsonNode imported = upload(path, other, key, "p.zip", pkg, 200);
        assertEquals(imported, upload(path, other, key, "p.zip", pkg, 200), "the same key returns the first result");
        assertEquals(1, projects(other), "a repeated request does not import twice");
        assertEquals(1, imported.get("summary").get("projects").asInt());
        assertEquals(1, imported.get("summary").get("tasks").asInt());
        assertEquals(0, imported.get("recoveryCases").asInt(), "a faithful package leaves nothing to recover");
        assertEquals(0, send("GET", "/api/import-recovery", other, null, 200).size());

        // A file whose values could not all be saved: a name too long, a tag another profile already uses.
        send("POST", "/api/tags", other, Map.of("name", "riservato", "color", "#336699"), 201);
        String third = user("pkg.terzo", "Terzo");
        String longName = "Progetto " + "molto ".repeat(40) + "lungo";
        Map<String, Object> doc = Map.of("format", "librepm-workspace", "formatVersion", 1, "projects", List.of(Map.of(
                "ref", "p1", "name", longName,
                "tasks", List.of(Map.of("ref", "t1", "title", "Verifica", "tags", List.of("riservato"))))));
        JsonNode summary = send("POST", "/api/users/" + third + "/workspace/import", third, doc, 200);
        assertEquals(1, summary.get("projects").asInt());
        JsonNode cases = send("GET", "/api/import-recovery", third, null, 200);
        assertEquals(2, cases.size(), cases.toString());
        JsonNode name = find(cases, "name");
        JsonNode tag = find(cases, "tag");
        assertEquals(longName, name.get("expected").asText());
        assertEquals(200, name.get("actual").asText().length());
        assertEquals(200, name.get("limit").asInt());
        assertEquals("riservato", tag.get("expected").asText());
        assertTrue(tag.get("actual").isNull());
        assertEquals("OPEN", name.get("status").asText());

        String resolve = "/api/import-recovery/" + name.get("id").asText() + "/resolve";
        assertEquals("RECOVERY_VALUE_TOO_LONG", send("POST", resolve, third, Map.of("value", longName, "seen", name.get("actual").asText()), 400).get("message").asText());
        assertEquals("RECOVERY_VALUE_REQUIRED", send("POST", resolve, third, Map.of("value", " ", "seen", name.get("actual").asText()), 400).get("message").asText());
        assertEquals("RECOVERY_CHANGED", send("POST", resolve, third, Map.of("value", "Progetto lungo", "seen", "un altro valore"), 409).get("message").asText());
        send("POST", resolve, other, Map.of("value", "Progetto lungo", "seen", name.get("actual").asText()), 404);
        JsonNode done = send("POST", resolve, third, Map.of("value", "Progetto lungo", "seen", name.get("actual").asText()), 200);
        assertEquals("RESOLVED", done.get("status").asText());
        assertEquals("Progetto lungo", done.get("actual").asText());
        assertEquals("Progetto lungo", jdbc.queryForObject("SELECT name FROM projects WHERE id = ?", String.class, name.get("entityId").asText()));
        assertEquals("RESOLVED", send("POST", resolve, third, Map.of("value", "Progetto lungo", "seen", name.get("actual").asText()), 200).get("status").asText(),
                "the same correction sent again changes nothing");
        assertEquals("RECOVERY_ALREADY_RESOLVED", send("POST", resolve, third, Map.of("value", "Altro nome", "seen", "Progetto lungo"), 409).get("message").asText());

        // The tag is someone else's name: refused, the case stays open; another name passes the check.
        String resolveTag = "/api/import-recovery/" + tag.get("id").asText() + "/resolve";
        assertEquals("RECOVERY_TAG_TAKEN", send("POST", resolveTag, third, Map.of("value", "riservato"), 409).get("message").asText());
        assertEquals(1, send("GET", "/api/import-recovery", third, null, 200).size(), "a case left for later stays open");
        assertEquals("RESOLVED", send("POST", resolveTag, third, Map.of("value", "riservato-terzo"), 200).get("status").asText());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM task_tags tt JOIN tags t ON t.id = tt.tag_id WHERE tt.task_id = ? AND t.name = 'riservato-terzo'",
                Integer.class, tag.get("entityId").asText()));
        assertEquals(0, send("GET", "/api/import-recovery", third, null, 200).size());

        // A case whose project is deleted goes with it.
        send("POST", "/api/users/" + third + "/workspace/import", third, doc, 200);
        assertEquals(2, send("GET", "/api/import-recovery", third, null, 200).size());
        String second = find(send("GET", "/api/import-recovery", third, null, 200), "name").get("projectId").asText();
        send("DELETE", "/api/users/" + third + "/projects/" + second, third, null, 204);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM import_recovery_cases WHERE project_id = ?", Integer.class, second));
        assertEquals(0, send("GET", "/api/import-recovery", third, null, 200).size());

        // Every correction leaves a trace in the history of what it changed.
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM audit_events WHERE entity_type = 'Project' AND entity_id = ? AND action = 'UPDATED'",
                Integer.class, name.get("entityId").asText()));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM audit_events WHERE entity_type = 'Task' AND entity_id = ? AND action = 'UPDATED'",
                Integer.class, tag.get("entityId").asText()));

        // A value changed elsewhere after the import is shown as it is now, so the case can still be closed;
        // a value that comes to match the file closes the case by itself.
        send("POST", "/api/users/" + third + "/workspace/import", third, doc, 200);
        JsonNode later = find(send("GET", "/api/import-recovery", third, null, 200), "name");
        jdbc.update("UPDATE projects SET name = ? WHERE id = ?", "Rinominato altrove", later.get("entityId").asText());
        JsonNode refreshed = find(send("GET", "/api/import-recovery", third, null, 200), "name");
        assertEquals("Rinominato altrove", refreshed.get("actual").asText());
        String resolveLater = "/api/import-recovery/" + later.get("id").asText() + "/resolve";
        assertEquals("RECOVERY_CHANGED", send("POST", resolveLater, third, Map.of("value", "Nome breve", "seen", later.get("actual").asText()), 409).get("message").asText());
        jdbc.update("UPDATE projects SET name = ? WHERE id = ?", longName, later.get("entityId").asText());
        assertEquals(1, send("GET", "/api/import-recovery", third, null, 200).size(), "only the tag case is left");
        assertEquals("RESOLVED", jdbc.queryForObject("SELECT status FROM import_recovery_cases WHERE id = ?", String.class, later.get("id").asText()));
    }

    @Test
    void aManifestListingAFileTwiceIsRefusedBeforeHashingIt() throws Exception {
        String owner = user("pkg.manifesto", "Manifesto");
        send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Archivio"), 201);
        Map<String, byte[]> files = unzip(download("/api/users/" + owner + "/workspace/package", owner));
        ObjectNode manifest = (ObjectNode) json.readTree(files.get("manifest.json"));
        JsonNode entry = manifest.get("files").get(0);

        String other = user("pkg.ricevente", "Ricevente");
        String path = "/api/users/" + other + "/workspace/package";
        ArrayNode twice = json.createArrayNode().add(entry).add(entry);
        ArrayNode many = json.createArrayNode();
        for (int i = 0; i < 2000; i++) many.add(entry);
        for (ArrayNode listed : List.of(twice, many)) {
            Map<String, byte[]> changed = new LinkedHashMap<>(files);
            changed.put("manifest.json", json.writeValueAsBytes(manifest.deepCopy().set("files", listed)));
            long started = System.nanoTime();
            assertEquals("PACKAGE_UNREADABLE", upload(path, other, UUID.randomUUID().toString(), "p.zip", zip(changed), 400).get("message").asText());
            assertTrue(System.nanoTime() - started < 5_000_000_000L, "refused without hashing the file again and again");
        }
        Map<String, byte[]> folder = new LinkedHashMap<>(files);
        folder.put("d/", new byte[1_000_000]);
        assertEquals("PACKAGE_UNREADABLE", upload(path, other, UUID.randomUUID().toString(), "p.zip", zip(folder), 400).get("message").asText(),
                "a folder carrying data is refused, not inflated and skipped");
        assertEquals(0, projects(other), "nothing is written");
        assertEquals(1, upload(path, other, UUID.randomUUID().toString(), "p.zip", zip(files), 200).get("summary").get("projects").asInt());
    }

    private static JsonNode find(JsonNode cases, String field) {
        for (JsonNode c : cases) if (field.equals(c.get("field").asText())) return c;
        throw new AssertionError("no case for " + field + ": " + cases);
    }

    private static int projects(String owner) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE owner_id = ?", Integer.class, owner);
    }

    private static String sha256(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    }

    private static Map<String, byte[]> unzip(byte[] data) throws Exception {
        Map<String, byte[]> out = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new java.io.ByteArrayInputStream(data))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) out.put(e.getName(), zip.readAllBytes());
        }
        return out;
    }

    private byte[] download(String path, String actor) throws Exception {
        HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).header("X-User-Id", actor).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode(), path);
        assertTrue(response.headers().firstValue("Content-Disposition").orElse("").contains(".zip"));
        return response.body();
    }

    private static byte[] zip(Map<String, byte[]> entries) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private String user(String username, String name) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", username, "displayName", name, "password", "password123"), 201).get("id").asText();
    }

    private JsonNode upload(String path, String actor, String key, String fileName, byte[] file, int expected) throws Exception {
        String boundary = "librepm" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + fileName
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(file);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", actor);
        if (key != null) request.header("Idempotency-Key", key);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), path + ": " + response.body());
        return json.readTree(response.body());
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

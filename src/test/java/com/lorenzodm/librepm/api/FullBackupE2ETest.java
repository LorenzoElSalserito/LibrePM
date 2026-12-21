package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.LibrePMApplication;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The full backup: one ZIP with the manifest first, the database and every attachment, each with its size and SHA-256.
 * A restore checks every file before staging anything and refuses a changed, cut or padded backup; after the restart
 * the data and the attachments are those of the backup, file for file, and the replaced ones are kept aside.
 */
class FullBackupE2ETest {

    @TempDir Path data;
    ConfigurableApplicationContext context;
    String base;
    final HttpClient http = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

    void start() {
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

    @AfterEach
    void stop() {
        if (context != null) context.close();
    }

    @Test
    void theBackupIsCheckedWholeAndRestoresDataAndAttachmentsFileForFile() throws Exception {
        start();
        String owner = send("POST", "/api/users", null, Map.of("username", "backup-" + UUID.randomUUID(),
                "displayName", "Archivista", "password", "password123"), 201).get("id").asText();
        send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Prima del backup"), 201);
        Path assets = data.resolve("assets");
        Files.createDirectories(assets.resolve("p1"));
        Files.writeString(assets.resolve("p1/verbale.txt"), "Verbale dell'assemblea");
        Files.write(assets.resolve("p1/foto.bin"), new byte[200_000]);

        Map<String, byte[]> backup = unzip(download("/api/db/export?format=zip&includeAssets=true"));
        List<String> names = List.copyOf(backup.keySet());
        assertEquals("manifest.json", names.get(0), "the manifest comes first, so a restore checks while it reads");
        JsonNode manifest = json.readTree(backup.get("manifest.json"));
        assertEquals("librepm-full-backup", manifest.get("format").asText());
        assertTrue(manifest.get("includesAssets").asBoolean());
        Map<String, String> listed = new LinkedHashMap<>();
        for (JsonNode file : manifest.get("files")) {
            byte[] content = backup.get(file.get("name").asText());
            assertNotNull(content, file.toString());
            assertEquals(content.length, file.get("bytes").asLong());
            assertEquals(sha256(content), file.get("sha256").asText());
            listed.put(file.get("name").asText(), file.get("sha256").asText());
        }
        assertEquals(List.of("db/librepm.db", "assets/p1/foto.bin", "assets/p1/verbale.txt"), List.copyOf(listed.keySet()));

        // Changed, cut, padded or reordered backups are refused, and nothing is staged.
        Map<String, byte[]> changed = new LinkedHashMap<>(backup);
        changed.put("assets/p1/verbale.txt", "Verbale cambiato!!!!!".getBytes(StandardCharsets.UTF_8));
        assertRefused(zip(changed), 400, "BACKUP_CHECKSUM");
        Map<String, byte[]> longer = new LinkedHashMap<>(backup);
        longer.put("assets/p1/foto.bin", new byte[200_001]);
        assertRefused(zip(longer), 400, "BACKUP_CHECKSUM");
        Map<String, byte[]> cut = new LinkedHashMap<>(backup);
        cut.remove("assets/p1/foto.bin");
        assertRefused(zip(cut), 400, "BACKUP_MISSING_FILE");
        Map<String, byte[]> extra = new LinkedHashMap<>(backup);
        extra.put("assets/p1/aggiunto.txt", new byte[3]);
        assertRefused(zip(extra), 400, "BACKUP_EXTRA_FILE");
        Map<String, byte[]> manifestLast = new LinkedHashMap<>(backup);
        manifestLast.put("manifest.json", manifestLast.remove("manifest.json"));
        assertRefused(zip(manifestLast), 400, "BACKUP_NO_MANIFEST");
        ObjectNode escaping = manifest.deepCopy();
        ((ObjectNode) escaping.get("files").get(2)).put("name", "assets/../../config/evil.txt");
        Map<String, byte[]> outside = new LinkedHashMap<>(backup);
        outside.put("manifest.json", json.writeValueAsBytes(escaping));
        assertRefused(zip(outside), 400, "BACKUP_UNREADABLE");
        ObjectNode newer = ((ObjectNode) manifest.deepCopy()).put("formatVersion", 99);
        Map<String, byte[]> fromTheFuture = new LinkedHashMap<>(backup);
        fromTheFuture.put("manifest.json", json.writeValueAsBytes(newer));
        assertRefused(zip(fromTheFuture), 400, "BACKUP_NEWER");
        ObjectNode twice = manifest.deepCopy();
        ((ArrayNode) twice.get("files")).add(twice.get("files").get(1).deepCopy());
        Map<String, byte[]> repeated = new LinkedHashMap<>(backup);
        repeated.put("manifest.json", json.writeValueAsBytes(twice));
        assertRefused(zip(repeated), 400, "BACKUP_UNREADABLE");
        assertRefused("not a zip".getBytes(StandardCharsets.UTF_8), 400, "BACKUP_NO_MANIFEST");

        // After the backup: one more project and attachment, one attachment changed.
        send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Dopo il backup"), 201);
        Files.writeString(assets.resolve("p1/verbale.txt"), "Verbale riscritto dopo il backup");
        Files.writeString(assets.resolve("p1/nuovo.txt"), "Nato dopo il backup");

        JsonNode restored = send("POST", "/api/db/restore", zip(backup), 200);
        assertEquals(3, restored.get("files").asInt());
        assertTrue(restored.get("includesAssets").asBoolean());
        assertTrue(Files.exists(data.resolve("config/db-import/pending.marker")));

        context.close();
        context = null;
        start();

        assertEquals(List.of("Prima del backup"), projectNames(owner));
        try (Stream<Path> files = Files.walk(assets)) {
            Map<String, String> now = new LinkedHashMap<>();
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                now.put("assets/" + assets.relativize(file).toString().replace('\\', '/'), sha256(Files.readAllBytes(file)));
            }
            Map<String, String> expected = new LinkedHashMap<>(listed);
            expected.remove("db/librepm.db");
            assertEquals(expected, now, "the attachments are those of the backup, file for file");
        }
        try (Stream<Path> kept = Files.list(data.resolve("config/backup"))) {
            Path aside = kept.filter(p -> p.getFileName().toString().startsWith("assets-before-import-")).findFirst().orElseThrow();
            assertEquals("Nato dopo il backup", Files.readString(aside.resolve("p1/nuovo.txt")), "the replaced attachments are kept aside");
        }
        assertFalse(Files.exists(data.resolve("config/db-import/pending-assets")));

        // A new backup lists the same attachments with the same hashes (the database was checked above by its projects).
        JsonNode again = json.readTree(unzip(download("/api/db/export?format=zip&includeAssets=true")).get("manifest.json"));
        for (JsonNode file : again.get("files")) {
            if (!file.get("name").asText().equals("db/librepm.db")) assertEquals(listed.get(file.get("name").asText()), file.get("sha256").asText());
        }
    }

    @Test
    void aBackupWithoutAttachmentsKeepsTheCurrentOnesAndAnOrdinaryImportDropsStagedAttachments() throws Exception {
        start();
        Path assets = data.resolve("assets");
        Files.createDirectories(assets);
        Files.writeString(assets.resolve("resta.txt"), "Resta");

        Map<String, byte[]> withAssets = unzip(download("/api/db/export?format=zip&includeAssets=true"));
        Map<String, byte[]> databaseOnly = unzip(download("/api/db/export?format=zip&includeAssets=false"));
        JsonNode manifest = json.readTree(databaseOnly.get("manifest.json"));
        assertFalse(manifest.get("includesAssets").asBoolean());
        assertEquals(1, manifest.get("files").size());

        // A backup that claims to carry no attachments but lists one is refused.
        ObjectNode sneaky = json.readTree(withAssets.get("manifest.json")).deepCopy();
        sneaky.put("includesAssets", false);
        Map<String, byte[]> claimed = new LinkedHashMap<>(withAssets);
        claimed.put("manifest.json", json.writeValueAsBytes(sneaky));
        assertRefused(zip(claimed), 400, "BACKUP_UNREADABLE");

        send("POST", "/api/db/restore", zip(withAssets), 200);
        assertTrue(Files.isDirectory(data.resolve("config/db-import/pending-assets")));
        // A database alone, restored after it, does not bring the attachments staged before.
        send("POST", "/api/db/restore", zip(databaseOnly), 200);
        assertFalse(Files.exists(data.resolve("config/db-import/pending-assets")));

        context.close();
        context = null;
        start();
        assertEquals("Resta", Files.readString(assets.resolve("resta.txt")));
    }

    void assertRefused(byte[] body, int status, String code) throws Exception {
        assertEquals(code, send("POST", "/api/db/restore", body, status).get("message").asText());
        assertFalse(Files.exists(data.resolve("config/db-import/pending.marker")), "nothing staged for " + code);
        try (Stream<Path> left = Files.exists(data.resolve("config/db-import")) ? Files.list(data.resolve("config/db-import")) : Stream.empty()) {
            assertEquals(List.of(), left.map(p -> p.getFileName().toString()).filter(n -> n.startsWith("restore-")).toList(), "staging removed");
        }
    }

    List<String> projectNames(String owner) throws Exception {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + "/api/users/" + owner + "/projects"))
                .header("X-User-Id", owner).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        JsonNode body = json.readTree(response.body());
        JsonNode list = body.isArray() ? body : body.get("content");
        return java.util.stream.StreamSupport.stream(list.spliterator(), false).map(p -> p.get("name").asText()).sorted().toList();
    }

    byte[] download(String path) throws Exception {
        HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode());
        return response.body();
    }

    JsonNode send(String method, String path, Object body, int expected) throws Exception {
        return send(method, path, null, body, expected);
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path));
        if (body instanceof byte[] bytes) {
            request.method(method, HttpRequest.BodyPublishers.ofByteArray(bytes)).header("Content-Type", "application/octet-stream");
        } else {
            request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
            if (body != null) request.header("Content-Type", "application/json");
        }
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }

    static Map<String, byte[]> unzip(byte[] data) throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(data))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) files.put(entry.getName(), zip.readAllBytes());
        }
        return files;
    }

    static byte[] zip(Map<String, byte[]> files) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    static String sha256(byte[] content) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    }
}

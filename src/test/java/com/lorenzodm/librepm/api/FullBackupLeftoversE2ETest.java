package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.bootstrap.PendingDbImportRunListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What a full backup leaves behind: no copy of the data in the exports folder once downloaded, no backup that could
 * never be restored, no size check fooled by huge declared sizes, and at the next start never the database of a
 * backup without its attachments.
 */
class FullBackupLeftoversE2ETest {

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
    void aDownloadedBackupLeavesNoCopyAndABackupThatCouldNotComeBackIsNotWritten() throws Exception {
        start();
        Path assets = data.resolve("assets");
        Files.createDirectories(assets.resolve("p1"));
        Files.writeString(assets.resolve("p1/verbale.txt"), "Verbale");
        for (int i = 0; i < 6; i++) {
            assertTrue(unzip(download("/api/db/export?format=zip&includeAssets=true", 200)).containsKey("assets/p1/verbale.txt"));
        }
        assertEquals(List.of(), exportsFolder(), "every backup copy goes away with its download");

        // A file put in the attachments folder by hand with a name a restore refuses: no backup rather than a useless one.
        Files.writeString(assets.resolve("p1/domanda?.txt"), "Perché?");
        assertTrue(new String(download("/api/db/export?format=zip&includeAssets=true", 409)).contains("BACKUP_ASSET_NAME"));
        assertEquals(List.of(), exportsFolder(), "nothing left by the refused backup");
        // Without the attachments the database alone is still saved.
        assertEquals(List.of("manifest.json", "db/librepm.db"),
                List.copyOf(unzip(download("/api/db/export?format=zip&includeAssets=false", 200)).keySet()));
    }

    @Test
    void declaredSizesThatOverflowAreRefusedBeforeAnythingIsUnpacked() throws Exception {
        start();
        Map<String, byte[]> backup = unzip(download("/api/db/export?format=zip&includeAssets=true", 200));
        ObjectNode manifest = (ObjectNode) json.readTree(backup.get("manifest.json"));
        ArrayNode files = (ArrayNode) manifest.get("files");
        ((ObjectNode) files.get(0)).put("bytes", Long.MAX_VALUE);
        files.addObject().put("name", "assets/huge.bin").put("bytes", Long.MAX_VALUE).put("sha256", "0".repeat(64));
        Map<String, byte[]> crafted = new LinkedHashMap<>(backup);
        crafted.put("manifest.json", json.writeValueAsBytes(manifest));

        HttpResponse<String> refused = http.send(HttpRequest.newBuilder(URI.create(base + "/api/db/restore"))
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofByteArray(zip(crafted))).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(400, refused.statusCode());
        assertEquals("BACKUP_UNREADABLE", json.readTree(refused.body()).get("message").asText());
        assertFalse(Files.exists(data.resolve("config/db-import/pending.marker")));
    }

    @Test
    void whenTheAttachmentsCannotBeAppliedTheDatabaseIsNotSwappedEither() throws Exception {
        Path importDir = Files.createDirectories(data.resolve("config/db-import"));
        Path db = data.resolve("librepm.db");
        byte[] current = sqlite("current");
        Files.write(db, current);
        Files.write(importDir.resolve("pending-librepm.db"), sqlite("from the backup"));
        Files.writeString(importDir.resolve("pending.marker"), "PENDING");
        Files.createDirectories(importDir.resolve("pending-assets/p1"));
        Files.writeString(importDir.resolve("pending-assets/p1/a.txt"), "a");
        // The attachments folder sits under a regular file: it cannot be created, so the attachments cannot be applied.
        Path blocker = Files.writeString(data.resolve("not-a-folder"), "x");

        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "librepm.data.path", data.toString(), "librepm.assets.storage-path", blocker.resolve("assets").toString())));
        new PendingDbImportRunListener(null, new String[0]).environmentPrepared(null, environment);

        assertArrayEquals(current, Files.readAllBytes(db), "the current database stays");
        assertTrue(Files.exists(importDir.resolve("pending-librepm.db")), "the backup stays staged for the next start");
        assertTrue(Files.exists(importDir.resolve("pending.marker")));
        assertEquals("a", Files.readString(importDir.resolve("pending-assets/p1/a.txt")));
    }

    /** A file that starts like a SQLite database, which is all the start-up swap looks at. */
    private static byte[] sqlite(String rest) {
        byte[] header = "SQLite format 3\u0000".getBytes(StandardCharsets.ISO_8859_1);
        byte[] tail = rest.getBytes(StandardCharsets.UTF_8);
        byte[] all = new byte[header.length + tail.length];
        System.arraycopy(header, 0, all, 0, header.length);
        System.arraycopy(tail, 0, all, header.length, tail.length);
        return all;
    }

    private List<String> exportsFolder() throws Exception {
        Path exports = data.resolve("config/exports");
        if (!Files.exists(exports)) return List.of();
        try (Stream<Path> files = Files.list(exports)) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".zip")).toList();
        }
    }

    private byte[] download(String path, int expected) throws Exception {
        HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(expected, response.statusCode(), path);
        return response.body();
    }

    private static Map<String, byte[]> unzip(byte[] bytes) throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) files.put(entry.getName(), zip.readAllBytes());
        }
        return files;
    }

    private static byte[] zip(Map<String, byte[]> files) throws Exception {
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
}

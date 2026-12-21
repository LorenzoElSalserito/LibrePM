package com.lorenzodm.librepm.api;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.migration.SqliteToMariaDbMigrator;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The imports on MariaDB made from a SQLite workspace: Jira issues and a ZIP of Markdown pages, each once whatever the
 * retries; a workspace package exported and imported into another profile; a difference found after an import kept
 * as a recovery case and closed only after the corrected value passes the check.
 */
class ImportsMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private String api;

    @Test
    void importsPackagesAndRecoveryWorkOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_imports_e2e") + "?createDatabaseIfNotExist=true";
            DriverManagerDataSource source = new DriverManagerDataSource(url, "root", "");
            new SqliteToMariaDbMigrator().migrate(sqlite, source, false);
            Path data = temporaryDirectory.resolve("mariadb-client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"))) {
                api = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
                JdbcTemplate jdbc = new JdbcTemplate(source);
                String owner = user("import.db", "Segreteria");
                String project = send("POST", "/users/" + owner + "/projects", owner, Map.of("name", "Sito"), 201).get("id").asText();

                String key = UUID.randomUUID().toString();
                for (int i = 0; i < 2; i++) {
                    assertEquals(3, upload("/projects/" + project + "/external-import", owner, key, "issues.csv", resource("jira-issues.csv"), 201)
                            .get("imported").asInt());
                }
                assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM tasks WHERE project_id = ?", Integer.class, project));

                Map<String, byte[]> pages = new LinkedHashMap<>();
                pages.put("guida/README.md", "# Guida\n\nIndice.".getBytes(StandardCharsets.UTF_8));
                pages.put("guida/avvio.md", "# Avvio\n\nPrimi passi.".getBytes(StandardCharsets.UTF_8));
                key = UUID.randomUUID().toString();
                for (int i = 0; i < 2; i++) {
                    assertEquals(2, upload("/projects/" + project + "/wiki-import", owner, key, "guida.zip", zip(pages), 201).get("imported").asInt());
                }
                assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM wiki_pages WHERE project_id = ? AND parent_id IS NOT NULL",
                        Integer.class, project));

                byte[] pkg = download("/users/" + owner + "/workspace/package", owner);
                String other = user("import.altro.db", "Archivio");
                JsonNode imported = upload("/users/" + other + "/workspace/package", other, UUID.randomUUID().toString(), "w.zip", pkg, 200);
                assertEquals(1, imported.get("summary").get("projects").asInt());
                assertEquals(3, imported.get("summary").get("tasks").asInt());
                assertEquals(0, imported.get("recoveryCases").asInt());

                String longName = "Archivio " + "storico ".repeat(30);
                Map<String, Object> doc = Map.of("format", "librepm-workspace", "formatVersion", 1,
                        "projects", List.of(Map.of("name", longName, "tasks", List.of())));
                send("POST", "/users/" + other + "/workspace/import", other, doc, 200);
                JsonNode cases = send("GET", "/import-recovery", other, null, 200);
                assertEquals(1, cases.size(), cases.toString());
                JsonNode open = cases.get(0);
                assertEquals(longName.strip(), open.get("expected").asText().strip());
                String resolve = "/import-recovery/" + open.get("id").asText() + "/resolve";
                assertEquals("RESOLVED", send("POST", resolve, other, Map.of("value", "Archivio storico", "seen", open.get("actual").asText()), 200)
                        .get("status").asText());
                assertEquals("Archivio storico", jdbc.queryForObject("SELECT name FROM projects WHERE id = ?", String.class,
                        open.get("entityId").asText()));
                assertEquals(0, send("GET", "/import-recovery", other, null, 200).size());
            }
        } finally {
            database.stop();
        }
    }

    private static byte[] resource(String name) throws Exception {
        try (InputStream in = ImportsMariaDbE2ETest.class.getResourceAsStream("/imports/" + name)) {
            assertNotNull(in, name);
            return in.readAllBytes();
        }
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
        return send("POST", "/users", null, Map.of("username", username, "displayName", name, "password", "password123"), 201).get("id").asText();
    }

    private byte[] download(String path, String actor) throws Exception {
        HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(api + path)).header("X-User-Id", actor).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode(), path);
        return response.body();
    }

    private JsonNode upload(String path, String actor, String key, String fileName, byte[] file, int expected) throws Exception {
        String boundary = "librepm" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + fileName
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(file);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(api + path))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", actor)
                .header("Idempotency-Key", key).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), path + ": " + response.body());
        return json.readTree(response.body());
    }

    private JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(api + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

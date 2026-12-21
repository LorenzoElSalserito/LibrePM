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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Columns whose names or sizes are delicate on MariaDB: {@code lag}/{@code lead} (window function names)
 * in task dependencies, and the unique {@code assets.file_path}, indexable in utf8mb4 up to 191 characters.
 */
class MariaDbSchemaPortabilityE2ETest {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @TempDir
    Path temporaryDirectory;

    @Test
    void dependencyLagLeadAndLongAssetPathsWorkOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder();
        configuration.setPort(0);
        configuration.setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile());
        configuration.setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_schema_e2e") + "?createDatabaseIfNotExist=true";
            var dataSource = new DriverManagerDataSource(url, "root", "");
            new SqliteToMariaDbMigrator().migrate(sqlite, dataSource, false);
            Path data = temporaryDirectory.resolve("client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--server.port=0", "--librepm.data.path=" + data, "--logging.file.name=" + data.resolve("backend.log"))) {
                String base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
                String owner = post(base, "/users", null, Map.of("username", "schema" + System.nanoTime(),
                        "displayName", "Owner", "password", "password123"), 201).get("id").asText();
                String project = post(base, "/users/" + owner + "/projects", owner, Map.of("name", "Schema"), 201).get("id").asText();
                String tasks = "/users/" + owner + "/projects/" + project + "/tasks";
                String first = post(base, tasks, owner, Map.of("title", "First"), 201).get("id").asText();
                String second = post(base, tasks, owner, Map.of("title", "Second"), 201).get("id").asText();

                String dependencies = "/users/" + owner + "/projects/" + project + "/dependencies";
                JsonNode created = post(base, dependencies, owner, Map.of("predecessorId", first, "successorId", second,
                        "type", "FINISH_TO_START", "lag", 90, "lead", 30), 200);
                JsonNode listed = send(HttpRequest.newBuilder(URI.create(base + dependencies)).GET(), owner, 200).get(0);
                assertEquals(created.get("id").asText(), listed.get("id").asText());
                assertEquals(90, listed.get("lag").asInt());
                assertEquals(30, listed.get("lead").asInt());

                // A file name of 200 characters still uploads: the stored path fits the indexed column.
                String longName = "è".repeat(100) + "x".repeat(96) + ".txt";
                assertEquals(200, longName.length());
                JsonNode asset = upload(base + "/projects/" + project + "/assets", owner, longName, 201);
                assertEquals(longName, asset.get("fileName").asText());
                upload(base + "/projects/" + project + "/assets", owner, longName, 201);
                for (String path : new JdbcTemplate(dataSource).queryForList("SELECT file_path FROM assets", String.class)) {
                    assertTrue(path.length() <= 191, path);
                    assertTrue(path.endsWith(".txt"), path);
                }
            }

            JdbcTemplate sql = new JdbcTemplate(dataSource);
            String owner = sql.queryForObject("SELECT id FROM users LIMIT 1", String.class);
            String widest = "assets/" + "è".repeat(184);
            assertEquals(191, widest.length());
            sql.update("INSERT INTO assets (id, file_name, file_path, size_bytes, owner_id, created_at) VALUES (?,?,?,1,?,NOW())",
                    "widest-path", "wide.txt", widest, owner);
            assertEquals(widest, sql.queryForObject("SELECT file_path FROM assets WHERE id='widest-path'", String.class));
            assertThrows(Exception.class, () -> sql.update(
                    "INSERT INTO assets (id, file_name, file_path, size_bytes, owner_id, created_at) VALUES (?,?,?,1,?,NOW())",
                    "duplicate-path", "wide.txt", widest, owner), "file_path stays unique");
        } finally {
            database.stop();
        }
    }

    private JsonNode upload(String url, String user, String fileName, int status) throws Exception {
        String boundary = "librepm" + System.nanoTime();
        byte[] head = ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + fileName
                + "\"\r\nContent-Type: text/plain\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] tail = ("hello\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] body = new byte[head.length + tail.length];
        System.arraycopy(head, 0, body, 0, head.length);
        System.arraycopy(tail, 0, body, head.length, tail.length);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("X-User-Id", user)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body)).build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response::body);
        return json.readTree(response.body());
    }

    private JsonNode post(String base, String path, String user, Object body, int status) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + path))
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))), user, status);
    }

    private JsonNode send(HttpRequest.Builder request, String user, int status) throws Exception {
        request.header("Content-Type", "application/json");
        if (user != null) request.header("X-User-Id", user);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), () -> request.build().uri() + " -> " + response.body());
        return response.body().isBlank() ? json.nullNode() : json.readTree(response.body());
    }
}

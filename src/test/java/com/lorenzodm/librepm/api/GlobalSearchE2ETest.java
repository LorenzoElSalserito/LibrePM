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
import org.springframework.jdbc.datasource.DriverManagerDataSource;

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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Global search (command palette) on the two real databases: SQLite with FTS5, and a shared MariaDB,
 * where FTS5 does not exist. Same results, membership boundary, and no LIKE wildcard injection.
 */
class GlobalSearchE2ETest {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @TempDir
    Path temporaryDirectory;

    @Test
    void searchWorksOnSqlite() throws Exception {
        Path data = temporaryDirectory.resolve("sqlite");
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
            scenario(base(context), false);
        }
    }

    @Test
    void searchWorksOnSharedMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder();
        configuration.setPort(0);
        configuration.setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile());
        configuration.setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_search_e2e") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
            Path data = temporaryDirectory.resolve("client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--server.port=0", "--librepm.data.path=" + data, "--logging.file.name=" + data.resolve("backend.log"))) {
                scenario(base(context), true);
            }
        } finally {
            database.stop();
        }
    }

    private void scenario(String base, boolean likeEngine) throws Exception {
        long stamp = System.nanoTime();
        String alice = user(base, "alice" + stamp);
        String bob = user(base, "bob" + stamp);
        String carol = user(base, "carol" + stamp);
        String shared = post(base, "/users/" + alice + "/projects", alice, Map.of("name", "Shared"), 201).get("id").asText();
        String hidden = post(base, "/users/" + carol + "/projects", carol, Map.of("name", "Hidden"), 201).get("id").asText();
        post(base, "/users/" + alice + "/projects/" + shared + "/members", alice, Map.of("userId", bob, "role", "VIEWER"), 200);

        String task = post(base, "/users/" + alice + "/projects/" + shared + "/tasks", alice,
                Map.of("title", "Budget review", "description", "Quarterly numbers"), 201).get("id").asText();
        String memo = post(base, "/projects/" + shared + "/notes", alice,
                Map.of("title", "Budget memo", "content", "Offer 50% with discount_code"), 201).get("id").asText();
        String secret = post(base, "/projects/" + hidden + "/notes", carol,
                Map.of("title", "Budget secret", "content", "Not for Alice"), 201).get("id").asText();

        JsonNode found = search(base, alice, "budget", "");
        assertEquals(Set.of(memo), ids(found.get("notes")));
        assertEquals(Set.of(task), ids(found.get("tasks")));
        assertEquals("TASK", found.get("tasks").get(0).get("entityType").asText());

        // Members of the project see its content; others see only their own projects.
        assertEquals(Set.of(memo), ids(search(base, bob, "BUDGET", "").get("notes")));
        assertEquals(Set.of(secret), ids(search(base, carol, "budget", "").get("notes")));
        assertTrue(search(base, alice, "budget", "&projectId=" + hidden).isEmpty());

        // Every word must match; text in the body counts.
        JsonNode both = search(base, alice, "budget memo", "");
        assertEquals(Set.of(memo), ids(both.get("notes")));
        assertTrue(both.get("tasks").isEmpty());
        assertEquals(Set.of(task), ids(search(base, alice, "quarterly", "&types=tasks").get("tasks")));
        assertEquals(Set.of(memo), ids(search(base, alice, "discount_code", "").get("notes")));

        if (likeEngine) {
            // The user's % and _ are literal characters, not wildcards.
            assertEquals(Set.of(memo), ids(search(base, alice, "%", "").get("notes")));
            assertEquals(Set.of(memo), ids(search(base, alice, "_", "").get("notes")));
            assertTrue(search(base, alice, "discountXcode", "").get("notes").isEmpty());
        }

        // Blank queries return nothing, the limit is clamped, and identity is required.
        assertTrue(search(base, alice, "   ", "").isEmpty());
        assertEquals(1, search(base, alice, "budget", "&limit=0").get("notes").size());
        assertEquals(1, search(base, alice, "budget", "&limit=100000").get("notes").size());
        send(HttpRequest.newBuilder(URI.create(base + "/search?q=budget")).GET(), null, 400);
    }

    private JsonNode search(String base, String user, String query, String extra) throws Exception {
        String url = base + "/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8) + extra;
        return send(HttpRequest.newBuilder(URI.create(url)).GET(), user, 200);
    }

    private String user(String base, String username) throws Exception {
        return post(base, "/users", null, Map.of("username", username, "displayName", username, "password", "password123"), 201).get("id").asText();
    }

    private static String base(ConfigurableApplicationContext context) {
        return "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
    }

    private static Set<String> ids(JsonNode array) {
        Set<String> ids = new HashSet<>();
        array.forEach(node -> ids.add(node.get("id").asText()));
        return ids;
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

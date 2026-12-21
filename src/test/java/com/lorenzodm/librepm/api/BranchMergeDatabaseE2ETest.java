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
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BranchMergeDatabaseE2ETest {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    @TempDir Path temporaryDirectory;

    @Test
    void sqliteAppliesTaskFieldsAtomicallyAndSerializesConcurrentMerge() throws Exception {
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
            verify(base(context));
        }
    }

    @Test
    void mariadbAppliesTaskFieldsAtomicallyAndSerializesConcurrentMerge() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_branch_e2e") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
            Path data = temporaryDirectory.resolve("mariadb-client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"))) {
                verify(base(context));
            }
        } finally {
            database.stop();
        }
    }

    private void verify(String api) throws Exception {
        String actor = send(api, "POST", "/users", null, Map.of("username", "branch-" + UUID.randomUUID(),
                "displayName", "Branch DB", "password", "password123"), 201).get("id").asText();
        String project = send(api, "POST", "/users/" + actor + "/projects", actor, Map.of("name", "Real merge"), 201).get("id").asText();
        String tasks = "/users/" + actor + "/projects/" + project + "/tasks";
        String changes = "/projects/" + project + "/changes";
        String task = send(api, "POST", tasks, actor, Map.of("title", "Original", "description", "Clear me"), 201).get("id").asText();
        String branch = send(api, "POST", changes + "/branches", actor, Map.of("name", "Scenario"), 200).get("id").asText();
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("title", "Applied <literal>");
        values.put("description", null);
        String mod = changes + "/branches/" + branch + "/modifications";
        JsonNode proposed = send(api, "POST", mod, actor, Map.of("entityType", "TASK", "entityId", task,
                "modificationType", "MODIFY", "newValueJson", json.writeValueAsString(values)), 200);
        assertEquals("Original", json.readTree(proposed.get("oldValueJson").asText()).get("title").asText());
        send(api, "PUT", changes + "/branches/" + branch, actor, Map.of("status", "MERGED"), 409);
        JsonNode merged = send(api, "POST", changes + "/branches/" + branch + "/merge", actor, null, 200);
        assertEquals("MERGED", merged.get("status").asText());
        assertTrue(merged.get("mergeVerified").asBoolean());
        JsonNode applied = send(api, "GET", tasks + "/" + task, actor, null, 200);
        assertEquals("Applied <literal>", applied.get("title").asText());
        assertTrue(applied.get("description").isNull());
        JsonNode logs = send(api, "GET", changes + "/decisions", actor, null, 200);
        assertEquals(1, logs.size());
        assertTrue(logs.get(0).get("immutable").asBoolean());
        assertEquals(actor, logs.get(0).get("decidedBy").asText());
        send(api, "PUT", changes + "/decisions/" + logs.get(0).get("id").asText(), actor, Map.of("decision", "Forged"), 409);
        send(api, "POST", mod, actor, Map.of("entityType", "TASK", "entityId", task, "newValueJson", "{\"title\":\"Forged\"}"), 409);

        String concurrent = send(api, "POST", changes + "/branches", actor, Map.of("name", "Concurrent"), 200).get("id").asText();
        String concurrentMod = changes + "/branches/" + concurrent + "/modifications";
        send(api, "POST", concurrentMod, actor, Map.of("entityType", "TASK", "entityId", task, "newValueJson", "{\"title\":\"Once\"}"), 200);
        CountDownLatch start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var action = (java.util.concurrent.Callable<Integer>) () -> {
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return request(api, "POST", changes + "/branches/" + concurrent + "/merge", actor, null).statusCode();
            };
            var first = workers.submit(action);
            var second = workers.submit(action);
            start.countDown();
            List<Integer> statuses = new ArrayList<>(List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)));
            Collections.sort(statuses);
            assertEquals(List.of(200, 409), statuses);
        }
        assertEquals("Once", send(api, "GET", tasks + "/" + task, actor, null, 200).get("title").asText());
        assertEquals(2, send(api, "GET", changes + "/decisions", actor, null, 200).size());
        send(api, "POST", changes + "/branches/" + concurrent + "/merge", actor, null, 409);
        assertEquals(1, send(api, "GET", concurrentMod, actor, null, 200).size());
    }

    private String base(ConfigurableApplicationContext context) {
        return "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
    }

    private HttpResponse<String> request(String base, String method, String path, String actor, Object body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(30));
        if (actor != null) builder.header("X-User-Id", actor);
        if (body != null) builder.header("Content-Type", "application/json");
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode send(String base, String method, String path, String actor, Object body, int expected) throws Exception {
        HttpResponse<String> response = request(base, method, path, actor, body);
        assertEquals(expected, response.statusCode(), response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

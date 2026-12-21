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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class IdempotentMutationsDatabaseE2ETest {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    @TempDir Path temporaryDirectory;

    @Test
    void sqliteReplaysMutationsWithoutDuplicatingData() throws Exception {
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
            verify(context);
        }
    }

    @Test
    void mariadbReplaysMutationsWithoutDuplicatingData() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").target("65").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_idempotency_e2e") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
            Path data = temporaryDirectory.resolve("mariadb-client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"))) {
                verify(context);
            }
        } finally {
            database.stop();
        }
    }

    private void verify(ConfigurableApplicationContext context) throws Exception {
        String api = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
        var db = context.getBean(org.springframework.jdbc.core.JdbcTemplate.class);
        String actor = user(api, "Owner");
        String viewer = user(api, "Viewer");
        String stranger = user(api, "Stranger");
        String editor = user(api, "Editor");
        String project = send(api, "POST", "/users/" + actor + "/projects", actor, Map.of("name", "Idempotent mutations"), null, 201).get("id").asText();
        String members = "/users/" + actor + "/projects/" + project + "/members";
        send(api, "POST", members, actor, Map.of("userId", viewer, "role", "VIEWER"), null, 200);
        String tasks = "/users/" + actor + "/projects/" + project + "/tasks";
        String key = UUID.randomUUID().toString();
        String firstTag = send(api, "POST", "/tags", actor, Map.of("name", "First receipt tag"), null, 201).get("id").asText();
        String secondTag = send(api, "POST", "/tags", actor, Map.of("name", "Second receipt tag"), null, 201).get("id").asText();
        String privateTag = send(api, "POST", "/tags", stranger, Map.of("name", "Private stranger receipt tag"), null, 201).get("id").asText();
        Map<String, Object> body = Map.of("title", "Once", "assignedToId", viewer, "tagIds", List.of(firstTag));
        String task = send(api, "POST", tasks, actor, body, key, 201).get("id").asText();
        assertEquals(task, send(api, "POST", tasks, actor, body, key, 201).get("id").asText());
        send(api, "POST", tasks, actor, Map.of("title", "Different"), key, 409);
        send(api, "POST", tasks, actor, body, "bad-key", 400);
        assertEquals(1, count(db, "SELECT COUNT(*) FROM tasks WHERE project_id = ?", project));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM audit_events WHERE entity_id = ? AND action = 'CREATED'", task));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM notifications WHERE reference_id = ? AND type = 'TASK_ASSIGNED'", task));
        JsonNode createdWithTag = send(api, "GET", tasks + "/" + task, actor, null, null, 200);
        assertEquals(firstTag, createdWithTag.get("tags").get(0).get("id").asText());
        assertEquals(1, count(db, "SELECT COUNT(*) FROM task_tags WHERE task_id = ? AND created_at IS NOT NULL", task));
        int receiptsBeforeRejectedTag = db.queryForObject("SELECT COUNT(*) FROM idempotent_operations", Integer.class);
        int auditBeforeRejectedTag = count(db, "SELECT COUNT(*) FROM audit_events WHERE user_id = ?", actor);
        Map<String, Object> privateTagCreate = Map.of("title", "Must not exist", "assignedToId", viewer, "tagIds", List.of(privateTag));
        send(api, "POST", tasks, actor, privateTagCreate, UUID.randomUUID().toString(), 404);
        send(api, "POST", tasks, actor, privateTagCreate, null, 404);
        send(api, "PUT", tasks + "/" + task, actor,
                Map.of("title", "Must roll back private tag", "tagIds", List.of(privateTag)), null, 404);
        assertEquals(1, count(db, "SELECT COUNT(*) FROM tasks WHERE project_id = ?", project));
        assertEquals(receiptsBeforeRejectedTag, db.queryForObject("SELECT COUNT(*) FROM idempotent_operations", Integer.class));
        assertEquals(auditBeforeRejectedTag, count(db, "SELECT COUNT(*) FROM audit_events WHERE user_id = ?", actor));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM notifications WHERE reference_id = ? AND type = 'TASK_ASSIGNED'", task));
        assertEquals("Once", send(api, "GET", tasks + "/" + task, actor, null, null, 200).get("title").asText());
        assertEquals(firstTag, db.queryForObject("SELECT tag_id FROM task_tags WHERE task_id = ?", String.class, task));
        assertEquals(0, count(db, "SELECT COUNT(*) FROM task_tags WHERE tag_id = ?", privateTag));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM notifications WHERE recipient_id = ?", viewer));

        JsonNode multipleTags = send(api, "PUT", tasks + "/" + task, actor, Map.of("tagIds", List.of(firstTag, secondTag)), null, 200);
        assertEquals(2, multipleTags.get("tags").size());
        assertEquals(2, count(db, "SELECT COUNT(*) FROM task_tags WHERE task_id = ? AND created_at IS NOT NULL", task));
        JsonNode changedTags = send(api, "PUT", tasks + "/" + task, actor, Map.of("tagIds", List.of(secondTag)), null, 200);
        assertEquals(1, changedTags.get("tags").size());
        assertEquals(secondTag, changedTags.get("tags").get(0).get("id").asText());
        assertEquals(secondTag, db.queryForObject("SELECT tag_id FROM task_tags WHERE task_id = ?", String.class, task));
        JsonNode removedTags = send(api, "PUT", tasks + "/" + task, actor, Map.of("tagIds", List.of()), null, 200);
        assertTrue(removedTags.get("tags").isEmpty());
        assertEquals(0, count(db, "SELECT COUNT(*) FROM task_tags WHERE task_id = ?", task));
        JsonNode replayAfterTagRemoval = send(api, "POST", tasks, actor, body, key, 201);
        assertTrue(replayAfterTagRemoval.get("tags").isEmpty(), "Replay must not restore old tag associations");
        send(api, "POST", members, actor, Map.of("userId", editor, "role", "EDITOR"), null, 200);
        String editorTasks = "/users/" + editor + "/projects/" + project + "/tasks";
        String editorTag = send(api, "POST", "/tags", editor, Map.of("name", "Editor receipt tag"), null, 201).get("id").asText();
        send(api, "PUT", tasks + "/" + task, actor, Map.of("tagIds", List.of(firstTag)), null, 200);
        JsonNode preservedOwnerTag = send(api, "PUT", editorTasks + "/" + task, editor,
                Map.of("title", "Once", "tagIds", List.of(firstTag)), null, 200);
        assertEquals(firstTag, preservedOwnerTag.get("tags").get(0).get("id").asText());
        JsonNode combinedOwnerAndEditorTags = send(api, "PUT", editorTasks + "/" + task, editor,
                Map.of("tagIds", List.of(firstTag, editorTag)), null, 200);
        assertEquals(2, combinedOwnerAndEditorTags.get("tags").size());
        send(api, "PUT", editorTasks + "/" + task, editor, Map.of("title", "Must roll back owner private tag", "tagIds", List.of(secondTag, editorTag)), null, 404);
        assertEquals(2, count(db, "SELECT COUNT(*) FROM task_tags WHERE task_id = ?", task));
        assertEquals("Once", send(api, "GET", tasks + "/" + task, actor, null, null, 200).get("title").asText());
        JsonNode removedSharedOwnerTag = send(api, "PUT", editorTasks + "/" + task, editor,
                Map.of("tagIds", List.of(editorTag)), null, 200);
        assertEquals(editorTag, removedSharedOwnerTag.get("tags").get(0).get("id").asText());
        send(api, "PUT", editorTasks + "/" + task, editor, Map.of("tagIds", List.of(firstTag, editorTag)), null, 404);
        send(api, "POST", editorTasks, editor, Map.of("title", "Forbidden owner tag copy", "tagIds", List.of(firstTag)),
                UUID.randomUUID().toString(), 404);
        assertEquals(1, count(db, "SELECT COUNT(*) FROM tasks WHERE project_id = ?", project));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM task_tags WHERE task_id = ?", task));
        assertEquals(receiptsBeforeRejectedTag, db.queryForObject("SELECT COUNT(*) FROM idempotent_operations", Integer.class));
        assertEquals(auditBeforeRejectedTag, count(db, "SELECT COUNT(*) FROM audit_events WHERE user_id = ?", actor));
        assertEquals(0, count(db, "SELECT COUNT(*) FROM audit_events WHERE user_id = ?", editor));
        send(api, "PUT", editorTasks + "/" + task, editor, Map.of("tagIds", List.of()), null, 200);
        assertTrue(send(api, "GET", tasks + "/" + task, actor, null, null, 200).get("tags").isEmpty());
        // Keep the original notification audience unchanged for the attachment assertions below.
        send(api, "DELETE", members + "/" + editor, actor, null, null, 204);


        for (String denied : List.of(viewer, stranger)) {
            String deniedTasks = "/users/" + denied + "/projects/" + project + "/tasks";
            send(api, "POST", deniedTasks, denied, body, key, 403);
            send(api, "POST", deniedTasks, denied, body, null, 403);
            send(api, "PUT", deniedTasks + "/" + task, denied, Map.of("title", "Forbidden"), null, 403);
        }
        // Replay must recheck the original actor's current role.
        db.update("UPDATE project_members SET role = 'VIEWER' WHERE project_id = ? AND user_id = ?", project, actor);
        send(api, "POST", tasks, actor, body, key, 403);
        db.update("UPDATE project_members SET role = 'OWNER' WHERE project_id = ? AND user_id = ?", project, actor);

        String checklist = tasks + "/" + task + "/checklist";
        String itemKey = UUID.randomUUID().toString();
        Map<String, Object> itemBody = Map.of("text", "Do once", "sortOrder", 2);
        String item = send(api, "POST", checklist, actor, itemBody, itemKey, 201).get("id").asText();
        assertEquals(item, send(api, "POST", checklist, actor, itemBody, itemKey, 201).get("id").asText());
        send(api, "POST", checklist, actor, Map.of("text", "Changed"), itemKey, 409);
        send(api, "PUT", checklist + "/" + item, actor, Map.of("done", true), null, 200);
        assertTrue(send(api, "POST", checklist, actor, itemBody, itemKey, 201).get("done").asBoolean());
        assertEquals(1, count(db, "SELECT COUNT(*) FROM task_checklist_items WHERE task_id = ?", task));
        String viewerChecklist = "/users/" + viewer + "/projects/" + project + "/tasks/" + task + "/checklist";
        send(api, "GET", viewerChecklist, viewer, null, null, 200);
        send(api, "POST", viewerChecklist, viewer, itemBody, itemKey, 403);
        send(api, "DELETE", viewerChecklist + "/" + item, viewer, null, null, 403);

        String uploads = "/tasks/" + task + "/assets";
        String fileKey = UUID.randomUUID().toString();
        String asset = uploaded(api, uploads, actor, fileKey, "same bytes", 201).get("id").asText();
        assertEquals(asset, uploaded(api, uploads, actor, fileKey, "same bytes", 201).get("id").asText());
        uploaded(api, uploads, actor, fileKey, "different bytes", 409);
        uploaded(api, uploads, viewer, fileKey, "same bytes", 403);
        assertEquals(1, count(db, "SELECT COUNT(*) FROM assets WHERE task_id = ?", task));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM asset_contents WHERE asset_id = ?", asset));
        assertEquals(1, count(db, "SELECT COUNT(*) FROM notifications WHERE reference_id = ? AND type = 'FILE_ADDED'", task));
        HttpResponse<String> bytes = request(api, "GET", "/assets/" + asset + "/download", viewer, null, null, null);
        assertEquals(200, bytes.statusCode(), bytes.body());
        assertEquals("same bytes", bytes.body());

        Map<String, Object> dates = Map.of("deadline", "2026-12-10", "plannedStart", "2026-12-10T09:00:00",
                "plannedFinish", "2026-12-10T10:00:00", "actualStart", "2026-12-09", "actualEnd", "2026-12-10",
                "estimatedEffort", 60, "estimatedEffortHours", 1.0, "actualEffortHours", 0.5);
        JsonNode planned = send(api, "PUT", tasks + "/" + task, actor, dates, null, 200);
        HttpResponse<String> deniedClear = request(api, "PUT", tasks + "/" + task, actor,
                Map.of("title", "Must roll back"), null, "plannedFinish");
        assertEquals(400, deniedClear.statusCode(), deniedClear.body());
        JsonNode afterDeniedClear = send(api, "GET", tasks + "/" + task, actor, null, null, 200);
        assertEquals("Once", afterDeniedClear.get("title").asText());
        assertEquals(planned.get("plannedFinish"), afterDeniedClear.get("plannedFinish"));
        String clears = "deadline,plannedStart,plannedFinish,actualStart,actualEnd,estimatedEffort,estimatedEffortHours,actualEffortHours";
        HttpResponse<String> cleared = request(api, "PUT", tasks + "/" + task, actor, Map.of(), null, clears);
        assertEquals(200, cleared.statusCode(), cleared.body());
        JsonNode clearedTask = json.readTree(cleared.body());
        for (String field : clears.split(",")) assertTrue(clearedTask.get(field).isNull(), field + ": " + cleared.body());
        assertEquals(400, request(api, "PUT", tasks + "/" + task, actor, Map.of(), null, "unknown").statusCode());
        assertEquals(400, request(api, "PUT", tasks + "/" + task, actor, Map.of("estimatedEffortHours", 2), null, "estimatedEffortHours").statusCode());
        assertTrue(send(api, "GET", tasks + "/" + task, actor, null, null, 200).get("estimatedEffortHours").isNull());

        String concurrentKey = UUID.randomUUID().toString();
        concurrent(() -> request(api, "POST", tasks, actor, Map.of("title", "Concurrent"), concurrentKey, null).statusCode());
        send(api, "POST", tasks, actor, Map.of("title", "Concurrent"), concurrentKey, 201);
        assertEquals(1, count(db, "SELECT COUNT(*) FROM tasks WHERE project_id = ? AND title = 'Concurrent'", project));
        String concurrentFileKey = UUID.randomUUID().toString();
        concurrent(() -> upload(api, uploads, actor, concurrentFileKey, "concurrent bytes").statusCode());
        uploaded(api, uploads, actor, concurrentFileKey, "concurrent bytes", 201);
        assertEquals(2, count(db, "SELECT COUNT(*) FROM assets WHERE task_id = ?", task));
        assertEquals(2, count(db, "SELECT COUNT(*) FROM notifications WHERE reference_id = ? AND type = 'FILE_ADDED'", task));
        send(api, "DELETE", "/assets/" + asset, actor, null, null, 204);
        uploaded(api, uploads, actor, fileKey, "same bytes", 404);
        assertEquals(2, count(db, "SELECT COUNT(*) FROM assets WHERE task_id = ?", task));
    }

    private void concurrent(java.util.concurrent.Callable<Integer> operation) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var action = (java.util.concurrent.Callable<Integer>) () -> {
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return operation.call();
            };
            var first = workers.submit(action);
            var second = workers.submit(action);
            start.countDown();
            List<Integer> statuses = List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
            assertTrue(statuses.contains(201), statuses.toString());
            assertTrue(statuses.stream().allMatch(status -> status == 201 || status == 409), statuses.toString());
        }
    }

    private int count(org.springframework.jdbc.core.JdbcTemplate db, String sql, String id) {
        return db.queryForObject(sql, Integer.class, id);
    }

    private String user(String api, String label) throws Exception {
        return send(api, "POST", "/users", null, Map.of("username", "receipt-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), null, 201).get("id").asText();
    }

    private HttpResponse<String> request(String base, String method, String path, String actor, Object body, String key, String clear) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(30));
        if (actor != null) builder.header("X-User-Id", actor);
        if (key != null) builder.header("Idempotency-Key", key);
        if (clear != null) builder.header("X-LibrePM-Clear-Fields", clear);
        if (body != null) builder.header("Content-Type", "application/json");
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode send(String base, String method, String path, String actor, Object body, String key, int expected) throws Exception {
        HttpResponse<String> response = request(base, method, path, actor, body, key, null);
        assertEquals(expected, response.statusCode(), response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }

    private HttpResponse<String> upload(String api, String path, String actor, String key, String content) throws Exception {
        String boundary = "LibrePM-" + UUID.randomUUID();
        String body = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"receipt.txt\"\r\n"
                + "Content-Type: text/plain\r\n\r\n" + content + "\r\n--" + boundary + "--\r\n";
        return http.send(HttpRequest.newBuilder(URI.create(api + path)).timeout(Duration.ofSeconds(30))
                .header("X-User-Id", actor).header("Idempotency-Key", key)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode uploaded(String api, String path, String actor, String key, String content, int expected) throws Exception {
        HttpResponse<String> response = upload(api, path, actor, key, content);
        assertEquals(expected, response.statusCode(), response.body());
        return json.readTree(response.body());
    }
}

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
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The notification center on MariaDB made from a SQLite workspace: notices carry their project and subject, a followed
 * item tells of other people's changes once while unread, a mention reaches who reads the note, the search finds wiki
 * pages without the SQLite full-text index, and deleting the project leaves no follower or notice of it behind.
 */
class NotificationCenterMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void notificationsWatchersMentionsAndSearchWorkAndGoWithTheirProjectOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_notifications_e2e") + "?createDatabaseIfNotExist=true";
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
                String api = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
                String ownerName = "notifdb" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
                String memberName = "notifdb" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
                String owner = user(api, ownerName, "Titolare DB");
                String member = user(api, memberName, "Membro DB");
                String projects = "/users/" + owner + "/projects";
                String project = send(api, "POST", projects, owner, Map.of("name", "Notifiche su MariaDB"), 201).get("id").asText();
                send(api, "POST", projects + "/" + project + "/members", owner, Map.of("userId", member, "role", "EDITOR"), 200);
                send(api, "PATCH", projects + "/" + project + "/members/" + member + "/role", owner, Map.of("systemRoleId", "role-member"), 200);

                String task = send(api, "POST", projects + "/" + project + "/tasks", owner, Map.of("title", "Allestire la sala"), 201)
                        .get("id").asText();
                send(api, "PUT", "/projects/" + project + "/watchers/TASK/" + task, member, null, 200);
                send(api, "PUT", projects + "/" + project + "/tasks/" + task, owner, Map.of("title", "Allestire la sala grande"), 200);
                send(api, "PUT", projects + "/" + project + "/tasks/" + task, owner, Map.of("description", "cento posti"), 200);
                JsonNode watched = send(api, "GET", "/notifications?types=WATCHED", member, null, 200);
                assertEquals(1, watched.get("total").asInt());
                assertEquals(project, watched.get("items").get(0).get("projectId").asText());
                assertEquals("Allestire la sala grande", watched.get("items").get(0).get("subject").asText());

                send(api, "POST", "/projects/" + project + "/notes", owner,
                        Map.of("title", "Sopralluogo", "content", "Ci vediamo lì, @" + memberName), 201);
                JsonNode mentioned = send(api, "GET", "/notifications?types=MENTION&projectId=" + project, member, null, 200);
                assertEquals(1, mentioned.get("total").asInt());
                assertEquals("Sopralluogo", mentioned.get("items").get(0).get("subject").asText());

                String word = "atrio" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
                String page = send(api, "POST", "/projects/" + project + "/wiki", owner, Map.of("title", "Accesso", "content", "Dal " + word),
                        200).get("id").asText();
                JsonNode found = send(api, "GET", "/search?q=" + word + "&types=wiki", member, null, 200);
                assertEquals(page, found.get("wiki").get(0).get("id").asText());
                String walk = send(api, "POST", "/projects/" + project + "/wiki", owner, Map.of("title", "Rundgang Überstädt" + word), 200)
                        .get("id").asText();
                for (String query : new String[] {"überstädt" + word, "UBERSTADT" + word.toUpperCase()}) {
                    JsonNode accented = send(api, "GET", "/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&types=wiki", member, null, 200);
                    assertEquals(walk, accented.get("wiki").get(0).get("id").asText(), query);
                }

                JdbcTemplate jdbc = new JdbcTemplate(source);
                // Deleting a followed item takes its followers with it.
                assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM watchers WHERE entity_id = ?", Integer.class, task));
                send(api, "DELETE", projects + "/" + project + "/tasks/" + task, owner, null, 204);
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM watchers WHERE entity_id = ?", Integer.class, task));
                send(api, "PUT", "/projects/" + project + "/watchers/WIKI_PAGE/" + page, member, null, 200);
                send(api, "DELETE", projects + "/" + project, owner, null, 204);
                for (String table : new String[] {"watchers", "notifications"}) {
                    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE project_id = ?", Integer.class, project), table);
                }
                assertEquals(0, send(api, "GET", "/notifications", member, null, 200).get("total").asInt());
            }
        } finally {
            database.stop();
        }
    }

    private String user(String api, String username, String name) throws Exception {
        return send(api, "POST", "/users", null, Map.of("username", username, "displayName", name, "password", "password123"), 201)
                .get("id").asText();
    }

    private JsonNode send(String api, String method, String path, String actor, Object body, int expected) throws Exception {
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

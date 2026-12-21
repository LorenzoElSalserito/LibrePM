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
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Deleting a project with meetings, decisions, a change request and a branch on MariaDB made from a SQLite workspace,
 * whose foreign keys have no cascade: nothing of the project stays behind and nothing refuses the deletion.
 */
class MeetingsMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private String owner;

    @Test
    void aProjectWithMeetingsAndChangeControlIsDeletedOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_meetings_e2e") + "?createDatabaseIfNotExist=true";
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
                String project = fill(api);
                JdbcTemplate jdbc = new JdbcTemplate(source);
                Map<String, Integer> before = Map.of("meetings", 2, "meeting_series", 1, "decision_log", 1, "change_requests", 1);
                before.forEach((table, rows) -> assertEquals(rows,
                        jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE project_id = ?", Integer.class, project), table));
                send(api, "DELETE", "/users/" + owner + "/projects/" + project, owner, null, 204);
                for (String table : before.keySet()) {
                    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE project_id = ?", Integer.class, project), table);
                }
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM project_branches WHERE source_project_id = ?", Integer.class, project));
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM meeting_actions", Integer.class));
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM meeting_agenda_items", Integer.class));
            }
        } finally {
            database.stop();
        }
    }

    /** A weekly pair of meetings with an agenda item, a decision that opened a change request, an action, and a branch. */
    private String fill(String api) throws Exception {
        owner = send(api, "POST", "/users", null, Map.of("username", "meetings-db-" + UUID.randomUUID(),
                "displayName", "Riunioni DB", "password", "password123"), 201).get("id").asText();
        String project = send(api, "POST", "/users/" + owner + "/projects", owner, Map.of("name", "Riunioni su MariaDB"), 201).get("id").asText();
        String meetings = "/projects/" + project + "/meetings";
        JsonNode meeting = send(api, "POST", meetings, owner, Map.of("title", "Settimanale", "startsAt", "2027-03-01T09:00",
                "endsAt", "2027-03-01T10:00", "recurrence", Map.of("frequency", "WEEKLY", "count", 2)), 200);
        String path = meetings + "/" + meeting.get("id").asText();
        String section = send(api, "POST", path + "/sections", owner, Map.of("title", "Avanzamento"), 200).get("sections").get(0).get("id").asText();
        String item = send(api, "POST", path + "/items", owner, Map.of("sectionId", section, "title", "Stato"), 200)
                .get("sections").get(0).get("items").get(0).get("id").asText();
        send(api, "POST", path + "/participants", owner, Map.of("name", "Ospite"), 200);
        String decision = send(api, "POST", path + "/decisions", owner, Map.of("title", "Procedere", "decision", "Si procede",
                "agendaItemId", item), 200).get("decisions").get(0).get("id").asText();
        send(api, "POST", path + "/decisions/" + decision + "/change-request", owner, null, 200);
        send(api, "POST", path + "/actions", owner, Map.of("title", "Aggiornare il piano", "agendaItemId", item), 200);
        send(api, "POST", "/projects/" + project + "/changes/branches", owner, Map.of("name", "Scenario"), 200);
        return project;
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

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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The metrics and the dashboard layout on MariaDB made from a SQLite workspace: the same figures as on SQLite, the
 * layout kept per person and removed with the profile.
 */
class MetricsMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void metricsAndTheDashboardLayoutWorkOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_metrics_e2e") + "?createDatabaseIfNotExist=true";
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
                String owner = send(api, "POST", "/users", null, Map.of("username", "metrics-db-" + UUID.randomUUID(),
                        "displayName", "Metriche DB", "password", "password123"), 201).get("id").asText();
                String project = send(api, "POST", "/users/" + owner + "/projects", owner, Map.of("name", "Metriche su MariaDB"), 201).get("id").asText();
                String tasks = "/users/" + owner + "/projects/" + project + "/tasks";
                send(api, "POST", tasks, owner, Map.of("title", "Scaduto", "deadline", LocalDate.now().minusDays(3).toString()), 201);
                send(api, "POST", tasks, owner, Map.of("title", "Traguardo", "type", "MILESTONE",
                        "deadline", LocalDate.now().minusDays(5).toString()), 201);

                JsonNode metrics = send(api, "GET", "/projects/" + project + "/metrics", owner, null, 200);
                assertEquals(2.0, value(metrics, "overdue_tasks"));
                assertEquals(1.0, value(metrics, "late_milestones"));
                assertEquals(5.0, value(metrics, "milestone_slippage_days"));
                JsonNode late = send(api, "GET", "/users/" + owner + "/portfolio/late", owner, null, 200);
                assertEquals("Traguardo", late.get("overdue").get(0).get("title").asText(), "the earliest first");

                String layout = "/users/" + owner + "/dashboard-layout";
                send(api, "PUT", layout, owner, Map.of("widgets", List.of("late_milestones", "kpi:completion")), 200);
                assertEquals("late_milestones", send(api, "GET", layout, owner, null, 200).get("widgets").get(0).asText());
                send(api, "PUT", layout, owner, Map.of("widgets", List.of("kpi:completion")), 200);
                assertEquals(1, send(api, "GET", layout, owner, null, 200).get("widgets").size());

                // The budget alert columns exist on MariaDB and a share reached is reported once.
                String finance = "/projects/" + project + "/finance";
                String budget = send(api, "POST", finance + "/budgets", owner, Map.of("name", "Piano"), 200).get("id").asText();
                String line = send(api, "POST", finance + "/budgets/" + budget + "/lines", owner,
                        Map.of("name", "Sala", "category", "EVENTS", "plannedAmount", 100), 200).get("id").asText();
                send(api, "POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
                assertEquals(60, send(api, "PUT", finance + "/budgets/" + budget + "/threshold", owner, Map.of("threshold", 60), 200).get("alertThreshold").asInt());
                for (int i = 0; i < 2; i++) {
                    send(api, "POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 35, "costDate", LocalDate.now().toString(),
                            "description", "Affitto " + i), 200);
                }
                assertEquals(1, send(api, "GET", "/notifications?types=BUDGET_THRESHOLD", owner, null, 200).get("total").asInt());

                JdbcTemplate jdbc = new JdbcTemplate(source);
                assertEquals(60, jdbc.queryForObject("SELECT alert_notified FROM project_budgets WHERE id = ?", Integer.class, budget));
                assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM flyway_mariadb_schema_history WHERE script = 'V27__budget_alert_threshold.sql' AND success = 1",
                        Integer.class) == 1, "the MariaDB migration of the alert ran");
                send(api, "DELETE", "/bootstrap/profiles/" + owner, owner, null, 204);
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dashboard_layouts WHERE user_id = ?", Integer.class, owner));
                assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM flyway_mariadb_schema_history WHERE script = 'V26__dashboard_layouts.sql' AND success = 1",
                        Integer.class) == 1, "the MariaDB migration ran");
            }
        } finally {
            database.stop();
        }
    }

    private static double value(JsonNode metrics, String id) {
        for (JsonNode m : metrics) if (m.get("id").asText().equals(id)) return m.get("value").asDouble();
        throw new AssertionError("missing metric " + id);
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

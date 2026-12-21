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

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Code repositories on MariaDB made from a SQLite workspace: a signed GitHub webhook links a merged pull request to the
 * task it names and tells the assignee once, and deleting the project takes its repositories and links with it.
 */
class CodeRepositoriesMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void webhooksLinkMergedRequestsAndRepositoriesGoWithTheirProjectOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_code_e2e") + "?createDatabaseIfNotExist=true";
            DriverManagerDataSource source = new DriverManagerDataSource(url, "root", "");
            new SqliteToMariaDbMigrator().migrate(sqlite, source, false);
            Path data = temporaryDirectory.resolve("mariadb-client");
            String key = Base64.getEncoder().encodeToString("librepm-test-secret-store-key-32".getBytes(StandardCharsets.UTF_8));
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false", "LIBREPM_SECRET_KEY=" + key)
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"))) {
                String root = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
                String api = root + "/api";
                String owner = user(api, "Titolare DB");
                String dev = user(api, "Sviluppatrice DB");
                String projects = "/users/" + owner + "/projects";
                String project = send(api, "POST", projects, owner, Map.of("name", "Codice su MariaDB"), 201).get("id").asText();
                send(api, "POST", projects + "/" + project + "/members", owner, Map.of("userId", dev, "role", "EDITOR"), 200);
                JsonNode task = send(api, "POST", projects + "/" + project + "/tasks", owner,
                        Map.of("title", "Pagina di accesso", "assignedToId", dev), 201);

                JsonNode repository = send(api, "POST", "/projects/" + project + "/repositories", owner,
                        Map.of("kind", "GITHUB", "remotePath", "acme/app", "webhookEnabled", true), 201);
                String secret = repository.get("webhookSecret").asText();
                String event = "{\"action\":\"closed\",\"pull_request\":{\"number\":7,\"title\":\"Accesso con email\",\"body\":\"Chiude #"
                        + task.get("referenceNumber").asInt() + "\",\"state\":\"closed\",\"merged\":true,\"merged_at\":\"2026-12-16T09:00:00Z\","
                        + "\"html_url\":\"https://github.com/acme/app/pull/7\",\"head\":{\"ref\":\"feature\"},\"user\":{\"login\":\"dev\"},"
                        + "\"updated_at\":\"2026-12-16T09:00:00Z\"}}";
                for (int i = 0; i < 2; i++) assertEquals(200, webhook(root + repository.get("webhookPath").asText(), secret, event));
                JsonNode code = send(api, "GET", "/projects/" + project + "/tasks/" + task.get("id").asText() + "/code", dev, null, 200);
                assertEquals("MERGED", code.get("links").get(0).get("state").asText());
                assertEquals(1, send(api, "GET", "/notifications?types=CODE_MERGED", dev, null, 200).get("total").asInt());

                JdbcTemplate jdbc = new JdbcTemplate(source);
                send(api, "DELETE", projects + "/" + project, owner, null, 204);
                for (String table : new String[] {"code_repositories", "code_links"}) {
                    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE project_id = ?", Integer.class, project), table);
                }
            }
        } finally {
            database.stop();
        }
    }

    private int webhook(String url, String secret, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).POST(HttpRequest.BodyPublishers.ofString(body))
                .header("Content-Type", "application/json").header("X-GitHub-Event", "pull_request")
                .header("X-Hub-Signature-256", "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8))))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private String user(String api, String name) throws Exception {
        String username = "codedb" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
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

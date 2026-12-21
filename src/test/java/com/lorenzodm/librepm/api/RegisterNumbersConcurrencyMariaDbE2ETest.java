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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * On a shared MariaDB database several people create projects and tasks at the same moment: every creation succeeds and
 * every register number is different, with no gap left by a refused creation.
 */
class RegisterNumbersConcurrencyMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void creationsAtTheSameMomentGetDifferentNumbers() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            String url = configuration.getURL("librepm_numbers_e2e") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
            Path data = temporaryDirectory.resolve("mariadb-client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"))) {
                String api = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
                String owner = user(api);
                String projects = "/users/" + owner + "/projects";

                List<Callable<JsonNode>> newProjects = new ArrayList<>();
                for (int i = 0; i < 8; i++) {
                    String name = "Progetto " + i;
                    newProjects.add(() -> send(api, "POST", projects, owner, Map.of("name", name), 201));
                }
                Set<String> projectCodes = new HashSet<>();
                String first = null;
                for (Future<JsonNode> created : pool.invokeAll(newProjects)) {
                    JsonNode project = created.get();
                    projectCodes.add(project.get("reference").asText());
                    if (first == null) first = project.get("id").asText();
                }
                assertEquals(8, projectCodes.size(), "eight projects, eight register codes: " + projectCodes);

                String tasks = projects + "/" + first + "/tasks";
                List<Callable<JsonNode>> newTasks = new ArrayList<>();
                for (int i = 0; i < 16; i++) {
                    String title = "Task " + i;
                    newTasks.add(() -> send(api, "POST", tasks, owner, Map.of("title", title), 201));
                }
                Set<Integer> taskNumbers = new HashSet<>();
                for (Future<JsonNode> created : pool.invokeAll(newTasks)) taskNumbers.add(created.get().get("referenceNumber").asInt());
                assertEquals(16, taskNumbers.size(), "sixteen tasks, sixteen numbers: " + taskNumbers);
                assertTrue(taskNumbers.stream().allMatch(n -> n >= 1 && n <= 16), "no number skipped: " + taskNumbers);

                // The next creation continues the sequence.
                assertEquals(17, send(api, "POST", tasks, owner, Map.of("title", "Dopo"), 201).get("referenceNumber").asInt());
            }
        } finally {
            pool.shutdownNow();
            database.stop();
        }
    }

    private String user(String api) throws Exception {
        String username = "numbers" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        return send(api, "POST", "/users", null, Map.of("username", username, "displayName", "Registro", "password", "password123"), 201)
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

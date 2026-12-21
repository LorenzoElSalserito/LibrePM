package com.lorenzodm.librepm.api;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.migration.SqliteToMariaDbMigrator;
import com.lorenzodm.librepm.util.TextFold;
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
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Search finds words written with letters that carry no separable accent («Łódź», «Straße», «Ørsted», «Đakovo») when
 * they are typed in plain Latin letters, and the other way round, the same on SQLite and on MariaDB.
 */
class SearchLettersE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void foldingWritesLettersWithoutAccentsInLatinLetters() {
        assertEquals("lodz strasse orsted dakovo istanbul aeroe oeuvre thorn", TextFold.fold("Łódź STRAẞE Ørsted Đakovo İstanbul Ærøe Œuvre Þorn"));
    }

    @Test
    void sqliteFindsTheWordsEitherWay() throws Exception {
        Path data = temporaryDirectory.resolve("sqlite");
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"))) {
            searchFindsTheWordsEitherWay(api(context));
        }
    }

    @Test
    void mariaDbFindsTheWordsEitherWay() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_letters_e2e") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
            Path data = temporaryDirectory.resolve("mariadb-client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"))) {
                searchFindsTheWordsEitherWay(api(context));
            }
        } finally {
            database.stop();
        }
    }

    private void searchFindsTheWordsEitherWay(String api) throws Exception {
        String username = "letters" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String owner = send(api, "POST", "/users", null, Map.of("username", username, "displayName", "Ricerca", "password", "password123"), 201)
                .get("id").asText();
        String project = send(api, "POST", "/users/" + owner + "/projects", owner, Map.of("name", "Viaggi"), 201).get("id").asText();
        String page = send(api, "POST", "/projects/" + project + "/wiki", owner,
                Map.of("title", "Sopralluogo a Łódź", "content", "Ritrovo in Hauptstraße, poi Ørsted Park e Đakovo."), 200).get("id").asText();
        String plain = send(api, "POST", "/projects/" + project + "/wiki", owner,
                Map.of("title", "Lodz in breve", "content", "Strasse principale"), 200).get("id").asText();
        String task = send(api, "POST", "/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Biglietti per Łódź"), 201).get("id").asText();

        for (String query : new String[] {"hauptstrasse", "HAUPTSTRAẞE", "orsted", "dakovo"}) {
            assertEquals(Set.of(page), ids(search(api, owner, query, "wiki").get("wiki")), query);
        }
        for (String query : new String[] {"lodz", "łodz", "ŁÓDŹ"}) {
            assertEquals(Set.of(page, plain), ids(search(api, owner, query, "wiki").get("wiki")),
                    "«" + query + "» finds the page written with ł and the one written with l");
        }
        assertEquals(Set.of(plain), ids(search(api, owner, "breve straße", "wiki").get("wiki")));
        for (String query : new String[] {"lodz", "łódź"}) {
            assertEquals(task, search(api, owner, query, "tasks").get("tasks").get(0).get("id").asText(), "task " + query);
        }
    }

    private static Set<String> ids(JsonNode results) {
        Set<String> ids = new HashSet<>();
        results.forEach(result -> ids.add(result.get("id").asText()));
        return ids;
    }

    private JsonNode search(String api, String actor, String query, String type) throws Exception {
        return send(api, "GET", "/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&types=" + type, actor, null, 200);
    }

    private static String api(ConfigurableApplicationContext context) {
        return "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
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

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
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Users from a members sheet on MariaDB made from a SQLite workspace: the preview of a CSV, an import repeated with the
 * same key that creates the users once, and a profile to activate that cannot be entered.
 */
class UserImportMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void membersAreImportedOnceAndProfilesToActivateStayClosedOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_users_e2e") + "?createDatabaseIfNotExist=true";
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
                String root = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
                String api = root + "/api";
                String admin = send(api, "POST", "/users", null, Map.of("username", "segreteria.db", "displayName", "Segreteria",
                        "password", "password123"), 201).get("id").asText();
                String csv = "username;displayName;email;active;accountType\nUsername;Nome visualizzato;Email;Attivo (SI/NO);Tipo account\n"
                        + "elena.db;Elena;elena@example.org;SI;PLACEHOLDER\nfabio.db;Fabio;;SI;UTENTE_DA_ATTIVARE\n";
                String boundary = "librepm" + UUID.randomUUID();
                String multipart = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"soci.csv\"\r\n"
                        + "Content-Type: text/csv\r\n\r\n" + csv + "\r\n--" + boundary + "--\r\n";
                HttpResponse<String> preview = http.send(HttpRequest.newBuilder(URI.create(api + "/user-import/preview"))
                        .POST(HttpRequest.BodyPublishers.ofString(multipart, StandardCharsets.UTF_8))
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", admin).build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(200, preview.statusCode(), preview.body());
                JsonNode report = json.readTree(preview.body());
                assertEquals(2, report.get("valid").asInt());

                List<Map<String, Object>> rows = new java.util.ArrayList<>();
                report.get("rows").forEach(row -> rows.add(Map.of("row", row.get("row").asInt(), "username", row.get("username").asText(),
                        "displayName", row.get("displayName").asText(), "email", row.get("email").asText(),
                        "active", row.get("active").asText(), "accountType", row.get("accountType").asText())));
                String key = UUID.randomUUID().toString();
                JdbcTemplate jdbc = new JdbcTemplate(source);
                int before = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
                for (int i = 0; i < 2; i++) {
                    HttpResponse<String> done = http.send(HttpRequest.newBuilder(URI.create(api + "/user-import"))
                            .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(Map.of("rows", rows))))
                            .header("Content-Type", "application/json").header("X-User-Id", admin).header("Idempotency-Key", key).build(),
                            HttpResponse.BodyHandlers.ofString());
                    assertEquals(201, done.statusCode(), done.body());
                    assertEquals(2, json.readTree(done.body()).get("imported").asInt());
                }
                assertEquals(before + 2, jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
                String fabio = jdbc.queryForObject("SELECT id FROM users WHERE username = 'fabio.db' AND activation_pending = TRUE", String.class);
                send(api, "POST", "/bootstrap/select/" + fabio, null, null, 409);
                assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username = 'elena.db' AND is_ghost = TRUE", Integer.class));

                // Names this database holds as one (accents, «ß», full-width letters) are duplicates on their rows in
                // the check, as the unique indexes would refuse them at the write.
                List<Map<String, Object>> twins = List.of(
                        Map.of("row", 2, "username", "jose.db", "displayName", "Jose", "email", "strasse@example.org", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 3, "username", "josé.db", "displayName", "José", "email", "straße@example.org", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 4, "username", "ｍｉｒｃｏ.db", "displayName", "Mirco", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 5, "username", "mirco.db", "displayName", "Mirco", "email", "", "active", "SI", "accountType", "PLACEHOLDER"));
                JsonNode twinCheck = send(api, "POST", "/user-import/check", admin, Map.of("rows", twins), 200);
                assertEquals(0, twinCheck.get("valid").asInt());
                for (int i = 0; i < 4; i++) {
                    assertEquals("USERNAME_DUPLICATE", twinCheck.get("rows").get(i).get("errors").get(0).get("code").asText());
                }
                assertEquals("EMAIL_DUPLICATE", twinCheck.get("rows").get(0).get("errors").get(1).get("code").asText());
                int beforeTwins = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
                HttpResponse<String> refused = http.send(HttpRequest.newBuilder(URI.create(api + "/user-import"))
                        .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(Map.of("rows", twins))))
                        .header("Content-Type", "application/json").header("X-User-Id", admin)
                        .header("Idempotency-Key", UUID.randomUUID().toString()).build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(422, refused.statusCode(), refused.body());
                assertEquals(beforeTwins, jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));

                // Case folds in every alphabet («Ł», Cyrillic), while hyphens still tell names apart, as in the indexes.
                List<Map<String, Object>> cases = List.of(
                        Map.of("row", 2, "username", "Łukasz.db", "displayName", "Łukasz", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 3, "username", "łukasz.db", "displayName", "łukasz", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 4, "username", "Жанна.db", "displayName", "Жанна", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 5, "username", "жанна.db", "displayName", "жанна", "email", "", "active", "SI", "accountType", "PLACEHOLDER"));
                JsonNode caseCheck = send(api, "POST", "/user-import/check", admin, Map.of("rows", cases), 200);
                caseCheck.get("rows").forEach(r -> assertEquals("USERNAME_DUPLICATE", r.get("errors").get(0).get("code").asText()));
                List<Map<String, Object>> hyphens = List.of(
                        Map.of("row", 2, "username", "m-rossi.db", "displayName", "M Rossi", "email", "anna-maria@example.org", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 3, "username", "mrossi.db", "displayName", "Mrossi", "email", "annamaria@example.org", "active", "SI", "accountType", "PLACEHOLDER"));
                assertEquals(2, send(api, "POST", "/user-import/check", admin, Map.of("rows", hyphens), 200).get("valid").asInt());
                HttpResponse<String> hyphenated = http.send(HttpRequest.newBuilder(URI.create(api + "/user-import"))
                        .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(Map.of("rows", hyphens))))
                        .header("Content-Type", "application/json").header("X-User-Id", admin)
                        .header("Idempotency-Key", UUID.randomUUID().toString()).build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(201, hyphenated.statusCode(), hyphenated.body());
                // Vowel signs of Indic and Thai scripts are letters for the indexes, not accents: two names each.
                List<Map<String, Object>> vowels = List.of(
                        Map.of("row", 2, "username", "\u0915\u093E\u092E.db", "displayName", "Kaam", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 3, "username", "\u0915\u092E.db", "displayName", "Kam", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 4, "username", "\u0E01\u0E34\u0E21.db", "displayName", "Kim", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 5, "username", "\u0E01\u0E21.db", "displayName", "Kom", "email", "", "active", "SI", "accountType", "PLACEHOLDER"));
                assertEquals(4, send(api, "POST", "/user-import/check", admin, Map.of("rows", vowels), 200).get("valid").asInt());
                HttpResponse<String> scripts = http.send(HttpRequest.newBuilder(URI.create(api + "/user-import"))
                        .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(Map.of("rows", vowels))))
                        .header("Content-Type", "application/json").header("X-User-Id", admin)
                        .header("Idempotency-Key", UUID.randomUUID().toString()).build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(201, scripts.statusCode(), scripts.body());

                // What the database folds beyond that (characters outside the basic plane all weigh the same) is
                // refused at the write on the row that clashed, with nothing kept.
                List<Map<String, Object>> clash = List.of(
                        Map.of("row", 2, "username", "gatto\uD83D\uDC31.db", "displayName", "Gatto", "email", "", "active", "SI", "accountType", "PLACEHOLDER"),
                        Map.of("row", 3, "username", "gatto\uD83D\uDC36.db", "displayName", "Cane", "email", "", "active", "SI", "accountType", "PLACEHOLDER"));
                assertEquals(2, send(api, "POST", "/user-import/check", admin, Map.of("rows", clash), 200).get("valid").asInt());
                int beforeClash = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
                HttpResponse<String> clashed = http.send(HttpRequest.newBuilder(URI.create(api + "/user-import"))
                        .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(Map.of("rows", clash))))
                        .header("Content-Type", "application/json").header("X-User-Id", admin)
                        .header("Idempotency-Key", UUID.randomUUID().toString()).build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(422, clashed.statusCode(), clashed.body());
                JsonNode clashRows = json.readTree(clashed.body()).get("rows");
                assertEquals(0, clashRows.get(0).get("errors").size());
                assertEquals("USERNAME_CLASH", clashRows.get(1).get("errors").get(0).get("code").asText());
                assertEquals(beforeClash, jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
            }
        } finally {
            database.stop();
        }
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

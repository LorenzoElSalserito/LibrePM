package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Users from a members sheet on a real SQLite database: templates, a preview that writes nothing, every rule and
 * duplicate reported by row and column, corrected rows imported all or none, a repeated request that creates nothing
 * twice, a username taken meanwhile, and imported profiles that nobody can enter.
 */
class UserImportE2ETest {

    @TempDir static Path data;
    private static ConfigurableApplicationContext context;
    private static String base;
    private static JdbcTemplate jdbc;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() {
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    @Test
    void aMembersSheetIsPreviewedCorrectedAndImportedOnce() throws Exception {
        String admin = user("segreteria", "Segreteria", null);
        user("esistente.db", "Già presente", "esistente@example.org");

        // Templates: ODS first, XLSX as an alternative; both are spreadsheets (ZIP), never anything else.
        for (String format : List.of("ods", "xlsx")) {
            HttpResponse<byte[]> template = http.send(HttpRequest.newBuilder(URI.create(base + "/api/user-import/template/" + format))
                    .header("X-User-Id", admin).build(), HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, template.statusCode(), format);
            assertEquals('P', template.body()[0]);
            assertTrue(template.headers().firstValue("Content-Disposition").orElse("").contains("LibrePM-utenti." + format));
        }
        send("GET", "/api/user-import/template/pdf", admin, null, 404);
        send("GET", "/api/user-import/template/ods", null, null, 400);

        int before = users();
        JsonNode ods = preview(admin, "users-mixed.ods", resource("users-mixed.ods"), 200);
        JsonNode xlsx = preview(admin, "users-mixed.xlsx", resource("users-mixed.xlsx"), 200);
        assertEquals(ods.get("rows"), xlsx.get("rows"), "the two formats read the same");
        assertEquals("members", ods.get("sheet").asText());
        assertEquals(before, users(), "a preview writes nothing");

        // The label row and the empty row are skipped; every other row is reported by its line and column.
        Map<Integer, List<String>> problems = new TreeMap<>();
        ods.get("rows").forEach(row -> {
            List<String> codes = new ArrayList<>();
            row.get("errors").forEach(e -> codes.add(e.get("field").asText() + ":" + e.get("code").asText()));
            problems.put(row.get("row").asInt(), codes);
        });
        assertEquals(Map.of(
                3, List.of(),
                4, List.of(),
                6, List.of("username:USERNAME_LENGTH"),
                7, List.of("displayName:DISPLAY_NAME_REQUIRED", "email:EMAIL_INVALID", "active:ACTIVE_INVALID", "accountType:ACCOUNT_TYPE_INVALID"),
                8, List.of("username:USERNAME_DUPLICATE", "email:EMAIL_DUPLICATE"),
                9, List.of("username:USERNAME_DUPLICATE", "email:EMAIL_DUPLICATE"),
                10, List.of("username:USERNAME_TAKEN"),
                11, List.of("email:EMAIL_TAKEN")), problems);
        assertEquals(2, ods.get("valid").asInt());
        assertEquals(6, ods.get("invalid").asInt());
        JsonNode last = ods.get("rows").get(7);
        assertEquals("SI", last.get("active").asText(), "values are normalised");
        assertEquals("PLACEHOLDER", last.get("accountType").asText());

        // Hostile or foreign files are refused without writing.
        preview(admin, "finto.ods", "non è un foglio".getBytes(StandardCharsets.UTF_8), 400);
        preview(admin, "altro.csv", "nome,cognome\nAnna,Verdi\n".getBytes(StandardCharsets.UTF_8), 400);
        preview(null, "users-mixed.ods", resource("users-mixed.ods"), 400);

        // Importing the rows as read is refused whole: nothing is written, the report says why.
        List<Map<String, Object>> rows = new ArrayList<>();
        ods.get("rows").forEach(row -> rows.add(editable(row)));
        JsonNode rejected = importRows(admin, rows, UUID.randomUUID().toString(), 422);
        assertEquals(6, rejected.get("invalid").asInt());
        assertEquals(before, users());

        // Corrected in the preview: two rows fixed, the others with problems dropped.
        rows.removeIf(row -> List.of(7, 10, 11).contains((Integer) row.get("row")));
        rows.stream().filter(row -> row.get("row").equals(6)).forEach(row -> {
            row.put("username", "abc.corto");
            row.put("accountType", "UTENTE_DA_ATTIVARE");
        });
        rows.stream().filter(row -> row.get("row").equals(9)).forEach(row -> {
            row.put("username", "dario.rossi2");
            row.put("email", "dario.bis@example.org");
        });
        String key = UUID.randomUUID().toString();
        JsonNode done = importRows(admin, rows, key, 201);
        assertEquals(5, done.get("imported").asInt());
        assertEquals(before + 5, users());
        JsonNode again = importRows(admin, rows, key, 201);
        assertEquals(done.get("jobId"), again.get("jobId"), "a repeated request returns the first result");
        assertEquals(before + 5, users(), "and creates nothing twice");
        rows.get(0).put("displayName", "Anna Verdi Cambiata");
        importRows(admin, rows, key, 409);

        // What was created: placeholders and profiles waiting for activation, without credentials, created by the importer.
        Map<String, Object> anna = jdbc.queryForMap("SELECT * FROM users WHERE username = 'anna.verdi'");
        assertEquals(1, ((Number) anna.get("is_ghost")).intValue());
        assertEquals(0, ((Number) anna.get("activation_pending")).intValue());
        assertEquals("", anna.get("password_hash"));
        assertEquals(admin, anna.get("created_by_id"));
        Map<String, Object> bruno = jdbc.queryForMap("SELECT * FROM users WHERE username = 'bruno.neri'");
        assertEquals(0, ((Number) bruno.get("is_ghost")).intValue());
        assertEquals(1, ((Number) bruno.get("activation_pending")).intValue());
        assertEquals(0, ((Number) bruno.get("active")).intValue());
        String pending = jdbc.queryForObject("SELECT id FROM users WHERE username = 'abc.corto'", String.class);
        assertEquals(1, jdbc.queryForObject("SELECT activation_pending FROM users WHERE id = ?", Integer.class, pending));
        send("POST", "/api/bootstrap/select/" + pending, null, null, 409);
        // A row sent as nothing is refused as an empty request, not as a server failure.
        List<Object> holed = new ArrayList<>();
        holed.add(null);
        assertEquals("USER_IMPORT_EMPTY", send("POST", "/api/user-import/check", admin, Map.of("rows", holed), 400).get("message").asText());
        JsonNode profiles = send("GET", "/api/bootstrap", null, null, 200).get("users");
        profiles.forEach(p -> assertNotEquals(pending, p.get("id").asText(), "a profile to activate is not offered"));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM import_export_jobs WHERE job_type = 'IMPORT_USERS' AND user_id = ?",
                Integer.class, admin));

        // A username taken between preview and import: the whole import is refused and that row says why.
        List<Map<String, Object>> late = List.of(
                new HashMap<>(Map.of("row", 3, "username", "franca.gialli", "displayName", "Franca Gialli", "email", "", "active", "SI", "accountType", "PLACEHOLDER")),
                new HashMap<>(Map.of("row", 4, "username", "gino.viola", "displayName", "Gino Viola", "email", "", "active", "SI", "accountType", "UTENTE_DA_ATTIVARE")));
        user("franca.gialli", "Franca registrata prima", null);
        int beforeLate = users();
        JsonNode conflict = importRows(admin, late, UUID.randomUUID().toString(), 422);
        assertEquals("USERNAME_TAKEN", conflict.get("rows").get(0).get("errors").get(0).get("code").asText());
        assertEquals(beforeLate, users(), "gino.viola is not created either");
        importRows(admin, late, null, 400);

        // Addresses the profile itself refuses (a final dot, two dots, a comma) are pointed out on their rows by the
        // check, so the import never fails on them as a whole.
        List<Map<String, Object>> typos = new ArrayList<>();
        String[] addresses = {"mario.rossi@example.org.", "anna..b@example.org", "m@x..org", "a,b@example.org"};
        for (int i = 0; i < addresses.length; i++) {
            typos.add(new HashMap<>(Map.of("row", i + 2, "username", "refuso" + i, "displayName", "Refuso " + i, "email", addresses[i],
                    "active", "SI", "accountType", "PLACEHOLDER")));
        }
        JsonNode typoCheck = send("POST", "/api/user-import/check", admin, Map.of("rows", typos), 200);
        assertEquals(0, typoCheck.get("valid").asInt());
        typoCheck.get("rows").forEach(r -> assertEquals("EMAIL_INVALID", r.get("errors").get(0).get("code").asText()));
        int beforeTypos = users();
        assertEquals("EMAIL_INVALID", importRows(admin, typos, UUID.randomUUID().toString(), 422)
                .get("rows").get(0).get("errors").get(0).get("code").asText());
        assertEquals(beforeTypos, users());
    }

    private static Map<String, Object> editable(JsonNode row) {
        Map<String, Object> out = new HashMap<>();
        out.put("row", row.get("row").asInt());
        for (String field : List.of("username", "displayName", "email", "active", "accountType")) out.put(field, row.get(field).asText());
        return out;
    }

    private static int users() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
    }

    private String user(String username, String name, String email) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("username", username, "displayName", name, "password", "password123"));
        if (email != null) body.put("email", email);
        return send("POST", "/api/users", null, body, 201).get("id").asText();
    }

    private JsonNode preview(String actor, String fileName, byte[] file, int expected) throws Exception {
        String boundary = "librepm" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + fileName
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(file);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + "/api/user-import/preview"))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary);
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), fileName + ": " + response.body());
        return json.readTree(response.body());
    }

    private JsonNode importRows(String actor, List<Map<String, Object>> rows, String key, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + "/api/user-import"))
                .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(Map.of("rows", rows))))
                .header("Content-Type", "application/json").header("X-User-Id", actor);
        if (key != null) request.header("Idempotency-Key", key);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), response.body());
        return json.readTree(response.body());
    }

    private JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }

    private static byte[] resource(String name) throws Exception {
        try (InputStream in = UserImportE2ETest.class.getResourceAsStream("/imports/" + name)) {
            assertNotNull(in, name);
            return in.readAllBytes();
        }
    }
}

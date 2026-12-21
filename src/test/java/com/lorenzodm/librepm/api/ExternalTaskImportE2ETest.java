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
 * OpenProject work packages and Jira issues on a real SQLite database: a dry run that writes nothing and explains every
 * adjustment, then the tasks with their parents, dates, estimates and members, created once whatever the retries,
 * and only for those who may change tasks.
 */
class ExternalTaskImportE2ETest {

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
    void openProjectAndJiraExportsBecomeTasksOnceAfterADryRun() throws Exception {
        String owner = user("titolare.e2e", "Titolare");
        String marta = user("marta.e2e", "Marta Bianchi");
        String viewer = user("lettore.e2e", "Lettore");
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Festival"), 201).get("id").asText();
        for (String[] m : new String[][] {{marta, "EDITOR"}, {viewer, "VIEWER"}}) {
            send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", m[0], "role", m[1]), 200);
        }
        String path = "/api/projects/" + project + "/external-import";
        byte[] openProject = resource("openproject-work-packages.csv");

        // The dry run: every row with what it becomes and why; nothing is written.
        int before = tasks(project);
        JsonNode dry = upload(path + "/preview", owner, null, "work-packages.csv", openProject, 200);
        assertEquals(before, tasks(project), "a dry run writes nothing");
        assertEquals("OPENPROJECT", dry.get("source").asText());
        assertEquals(4, dry.get("create").asInt());
        assertEquals(1, dry.get("skip").asInt());
        Map<Integer, JsonNode> rows = new HashMap<>();
        dry.get("rows").forEach(r -> rows.put(r.get("row").asInt(), r));
        assertEquals("SUMMARY_TASK", rows.get(2).get("type").asText());
        assertEquals("IN_PROGRESS", rows.get(2).get("status").asText());
        assertEquals("HIGH", rows.get(2).get("priority").asText());
        assertEquals(16.0, rows.get(2).get("estimateHours").asDouble());
        assertEquals("1", rows.get(3).get("parent").asText(), "«Phase #1: Preparazione» names work package 1");
        assertEquals(12.0, rows.get(3).get("estimateHours").asDouble(), "1d 4h is twelve hours");
        assertEquals(marta, rows.get(3).get("assigneeId").asText(), "an assignee by display name, when a member");
        assertEquals("CRITICAL", rows.get(4).get("priority").asText());
        assertEquals("2026-12-31", rows.get(4).get("finish").asText());
        assertEquals(List.of("TYPE_UNKNOWN", "STATUS_UNKNOWN", "PRIORITY_UNKNOWN", "DATE_INVALID", "ESTIMATE_INVALID", "ASSIGNEE_UNKNOWN", "PARENT_MISSING"),
                codes(rows.get(5)));
        assertEquals("TASK", rows.get(5).get("type").asText());
        assertEquals("TODO", rows.get(5).get("status").asText());
        assertTrue(rows.get(6).get("skipped").asBoolean());
        assertEquals(List.of("TITLE_REQUIRED"), codes(rows.get(6)));

        // A loop of parents is cut at its first row only; a row that merely leads into the loop keeps its parent.
        // Two wrong dates give one warning.
        String loop = "ID,Type,Subject,Status,Priority,Assignee,Parent,Start date,Finish date,Work,Description\n"
                + "12,Task,Verso il giro,New,Normal,,#10,,,,\n"
                + "10,Task,Primo del giro,New,Normal,,#11,,,,\n"
                + "11,Task,Secondo del giro,New,Normal,,#10,,,,\n"
                + "13,Task,Date sbagliate,New,Normal,,,ieri,domani,,\n";
        JsonNode loopReport = upload(path + "/preview", owner, null, "giro.csv", loop.getBytes(StandardCharsets.UTF_8), 200);
        Map<Integer, JsonNode> loopRows = new HashMap<>();
        loopReport.get("rows").forEach(r -> loopRows.put(r.get("row").asInt(), r));
        assertEquals(List.of(), codes(loopRows.get(2)));
        assertEquals("10", loopRows.get(2).get("parent").asText());
        assertEquals(List.of("PARENT_CYCLE"), codes(loopRows.get(3)));
        assertTrue(loopRows.get(3).get("parent").isNull());
        assertEquals("10", loopRows.get(4).get("parent").asText());
        assertEquals(List.of("DATE_INVALID"), codes(loopRows.get(5)));
        assertEquals(before, tasks(project));

        // A child listed before its parent, and the parent's id repeated further down: the child stays under the
        // first row with that id, the repeat is left out.
        String twice = "ID,Type,Subject,Status,Priority,Assignee,Parent,Start date,Finish date,Work,Description\n"
                + "21,Task,Figlia del doppione,New,Normal,,#20,,,,\n"
                + "20,Task,Madre vera,New,Normal,,,,,,\n"
                + "20,Task,Madre ripetuta,New,Normal,,,,,,\n";
        String twiceProject = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Doppioni"), 201).get("id").asText();
        String twicePath = "/api/projects/" + twiceProject + "/external-import";
        JsonNode twiceReport = upload(twicePath, owner, UUID.randomUUID().toString(), "doppioni.csv", twice.getBytes(StandardCharsets.UTF_8), 201);
        assertEquals(2, twiceReport.get("imported").asInt());
        assertEquals(task(twiceProject, "Madre vera").get("id"), task(twiceProject, "Figlia del doppione").get("parent_task_id"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM tasks WHERE project_id = ? AND title = 'Madre ripetuta'", Integer.class, twiceProject));

        // Rows left out (no title) that share ids with a real loop neither hide the loop nor stand in for its rows:
        // the dry run shows where the loop is cut, and the import puts every task where the dry run said.
        String hidden = "ID,Type,Subject,Status,Priority,Assignee,Parent,Start date,Finish date,Work,Description\n"
                + "3,Task,,New,Normal,,#1,,,,\n"
                + "2,Task,,New,Normal,,#1,,,,\n"
                + "1,Task,Uno,New,Normal,,#2,,,,\n"
                + "2,Task,Due,New,Normal,,#3,,,,\n"
                + "3,Task,Tre,New,Normal,,#1,,,,\n";
        String hiddenProject = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Giro nascosto"), 201).get("id").asText();
        String hiddenPath = "/api/projects/" + hiddenProject + "/external-import";
        JsonNode hiddenDry = upload(hiddenPath + "/preview", owner, null, "nascosto.csv", hidden.getBytes(StandardCharsets.UTF_8), 200);
        Map<Integer, JsonNode> hiddenRows = new HashMap<>();
        hiddenDry.get("rows").forEach(r -> hiddenRows.put(r.get("row").asInt(), r));
        assertEquals(List.of("PARENT_CYCLE"), codes(hiddenRows.get(4)), "the loop is cut at its first imported row");
        assertTrue(hiddenRows.get(4).get("parent").isNull());
        assertEquals("3", hiddenRows.get(5).get("parent").asText());
        assertEquals("1", hiddenRows.get(6).get("parent").asText());
        assertEquals(3, upload(hiddenPath, owner, UUID.randomUUID().toString(), "nascosto.csv", hidden.getBytes(StandardCharsets.UTF_8), 201).get("imported").asInt());
        assertNull(task(hiddenProject, "Uno").get("parent_task_id"));
        assertEquals(task(hiddenProject, "Tre").get("id"), task(hiddenProject, "Due").get("parent_task_id"));
        assertEquals(task(hiddenProject, "Uno").get("id"), task(hiddenProject, "Tre").get("parent_task_id"));

        // What task creation would refuse is said in the dry run instead: a type the project does not enable becomes a
        // task, and a member who cannot read the project (Auditor) is not assigned. Preview and import agree.
        String strict = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Solo attività"), 201).get("id").asText();
        send("PUT", "/api/users/" + owner + "/projects/" + strict, owner, Map.of("enabledTaskTypes", List.of("MILESTONE")), 200);
        String auditor = user("revisore.e2e", "Revisore Conti");
        send("POST", "/api/users/" + owner + "/projects/" + strict + "/members", owner, Map.of("userId", auditor, "role", "EDITOR"), 200);
        send("PATCH", "/api/users/" + owner + "/projects/" + strict + "/members/" + auditor + "/role", owner,
                Map.of("role", "EDITOR", "systemRoleId", "role-auditor"), 200);
        String jiraStrict = "Summary,Issue key,Issue Type,Status,Priority,Assignee\n"
                + "Errore nel modulo,STR-1,Bug,To Do,Medium,revisore.e2e\n"
                + "Rilascio,STR-2,Milestone,To Do,Medium,\n";
        String strictPath = "/api/projects/" + strict + "/external-import";
        JsonNode strictDry = upload(strictPath + "/preview", owner, null, "rigidi.csv", jiraStrict.getBytes(StandardCharsets.UTF_8), 200);
        Map<Integer, JsonNode> strictRows = new HashMap<>();
        strictDry.get("rows").forEach(r -> strictRows.put(r.get("row").asInt(), r));
        assertEquals(List.of("TYPE_DISABLED", "ASSIGNEE_NO_ACCESS"), codes(strictRows.get(2)));
        assertEquals("TASK", strictRows.get(2).get("type").asText());
        assertTrue(strictRows.get(2).get("assigneeId").isNull());
        assertEquals("MILESTONE", strictRows.get(3).get("type").asText());
        assertEquals(2, upload(strictPath, owner, UUID.randomUUID().toString(), "rigidi.csv", jiraStrict.getBytes(StandardCharsets.UTF_8), 201).get("imported").asInt());
        Map<String, Object> bug = task(strict, "Errore nel modulo");
        assertEquals("TASK", bug.get("type"));
        assertNull(bug.get("assigned_to_id"));

        // A year no plan uses is a mistake in the file: the dry run says so and the import, at once, leaves the dates out.
        String dated = "Summary,Issue key,Start date,Due date\n"
                + "Enorme,D-1,-999999999-01-01,+999999999-12-31\n"
                + "Ottocento,D-2,1850-01-01,1850-02-01\n"
                + "Normale,D-3,2027-03-01,2027-03-05\n"
                + "Aperto,D-4,2027-04-01,\n"
                + "Rovescio,D-5,2027-05-10,2027-05-01\n";
        String datedProject = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Date strane"), 201).get("id").asText();
        String datedPath = "/api/projects/" + datedProject + "/external-import";
        JsonNode datedDry = upload(datedPath + "/preview", owner, null, "date.csv", dated.getBytes(StandardCharsets.UTF_8), 200);
        Map<Integer, JsonNode> datedRows = new HashMap<>();
        datedDry.get("rows").forEach(r -> datedRows.put(r.get("row").asInt(), r));
        assertEquals(List.of("DATE_INVALID"), codes(datedRows.get(2)));
        assertEquals(List.of("DATE_INVALID"), codes(datedRows.get(3)));
        assertEquals(List.of(), codes(datedRows.get(4)));
        // A start alone, or after its finish, plans nothing: the preview drops it as the import does.
        assertEquals(List.of("START_WITHOUT_FINISH"), codes(datedRows.get(5)));
        assertFalse(datedRows.get(5).hasNonNull("start"));
        assertEquals(List.of("DATES_REVERSED"), codes(datedRows.get(6)));
        assertFalse(datedRows.get(6).hasNonNull("start"));
        assertEquals("2027-05-01", datedRows.get(6).get("finish").asText());
        long importStarted = System.nanoTime();
        assertEquals(5, upload(datedPath, owner, UUID.randomUUID().toString(), "date.csv", dated.getBytes(StandardCharsets.UTF_8), 201).get("imported").asInt());
        assertTrue(System.nanoTime() - importStarted < 10_000_000_000L, "no date makes the import walk through centuries");
        assertNull(task(datedProject, "Enorme").get("planned_start"));
        assertNotNull(task(datedProject, "Normale").get("planned_start"));
        assertNull(task(datedProject, "Aperto").get("planned_start"));
        assertNull(task(datedProject, "Aperto").get("deadline"));
        assertNull(task(datedProject, "Rovescio").get("planned_start"));
        assertNotNull(task(datedProject, "Rovescio").get("deadline"), "the finish alone is the deadline, as previewed");

        // Only who may change tasks; only with a key; only a file it recognises.
        upload(path + "/preview", viewer, null, "work-packages.csv", openProject, 403);
        upload(path, owner, null, "work-packages.csv", openProject, 400);
        upload(path + "/preview", owner, null, "altro.csv", "nome,cognome\nAnna,Verdi\n".getBytes(StandardCharsets.UTF_8), 400);

        // The import: parents first, all rows of the dry run, once whatever the retries.
        String key = UUID.randomUUID().toString();
        JsonNode done = upload(path, marta, key, "work-packages.csv", openProject, 201);
        assertEquals(4, done.get("imported").asInt());
        assertEquals(before + 4, tasks(project));
        JsonNode again = upload(path, marta, key, "work-packages.csv", openProject, 201);
        assertEquals(done.get("jobId"), again.get("jobId"));
        assertEquals(before + 4, tasks(project), "a retry creates nothing twice");

        Map<String, Object> phase = task(project, "Preparazione");
        Map<String, Object> room = task(project, "Prenotare la sala");
        assertEquals(phase.get("id"), room.get("parent_task_id"));
        assertEquals(marta, room.get("assigned_to_id"));
        assertEquals("ts-done", room.get("status_id"));
        assertEquals(12.0, ((Number) room.get("estimated_effort_hours")).doubleValue());
        assertEquals("MANUAL", room.get("scheduling_mode"), "imported dates are kept as they were planned");
        assertNotNull(room.get("reference_number"));
        assertEquals("SUMMARY_TASK", phase.get("type"));
        Map<String, Object> risk = task(project, "Rischio meteo");
        assertNull(risk.get("parent_task_id"));
        assertNull(risk.get("assigned_to_id"));

        // Jira: keys, internal numbers for parents, seconds for estimates, its own date format.
        JsonNode jira = upload(path, owner, UUID.randomUUID().toString(), "issues.csv", resource("jira-issues.csv"), 201);
        assertEquals("JIRA", jira.get("source").asText());
        assertEquals(3, jira.get("imported").asInt());
        Map<String, Object> site = task(project, "Nuovo sito");
        Map<String, Object> contacts = task(project, "Pagina contatti");
        Map<String, Object> menu = task(project, "Errore nel menu");
        assertEquals(site.get("id"), contacts.get("parent_task_id"), "parent 10001 is SITO-1");
        assertEquals(site.get("id"), menu.get("parent_task_id"));
        assertEquals(marta, site.get("assigned_to_id"), "an assignee by username");
        assertEquals("FEATURE", contacts.get("type"));
        assertEquals("BUG", menu.get("type"));
        assertEquals("tp-critical", contacts.get("priority_id"));
        assertEquals(8.0, ((Number) contacts.get("estimated_effort_hours")).doubleValue());
        assertEquals("2026-12-16", String.valueOf(contacts.get("deadline")).substring(0, 10));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM import_export_jobs WHERE job_type = 'IMPORT_EXTERNAL_TASKS' AND project_id = ? AND user_id = ?",
                Integer.class, project, marta));
    }

    private static List<String> codes(JsonNode row) {
        List<String> out = new ArrayList<>();
        row.get("warnings").forEach(w -> out.add(w.asText()));
        return out;
    }

    private static int tasks(String project) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM tasks WHERE project_id = ?", Integer.class, project);
    }

    private static Map<String, Object> task(String project, String title) {
        return jdbc.queryForMap("SELECT * FROM tasks WHERE project_id = ? AND title = ?", project, title);
    }

    private String user(String username, String name) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", username, "displayName", name, "password", "password123"), 201).get("id").asText();
    }

    private JsonNode upload(String path, String actor, String key, String fileName, byte[] file, int expected) throws Exception {
        String boundary = "librepm" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + fileName
                + "\"\r\nContent-Type: text/csv\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(file);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", actor);
        if (key != null) request.header("Idempotency-Key", key);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), path + ": " + response.body());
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
        try (InputStream in = ExternalTaskImportE2ETest.class.getResourceAsStream("/imports/" + name)) {
            assertNotNull(in, name);
            return in.readAllBytes();
        }
    }
}

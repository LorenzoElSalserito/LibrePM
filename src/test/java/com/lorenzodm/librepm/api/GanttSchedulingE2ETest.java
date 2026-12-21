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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Gantt scheduling on a real SQLite database built by the migrations: successors pushed to the first working day of
 * the Standard calendar, manual tasks left alone, link types, cycles, the chart's days off and the WBS.
 * March 2027: the 1st is a Monday.
 */
class GanttSchedulingE2ETest {

    @TempDir static Path data;
    private static ConfigurableApplicationContext context;
    private static String base;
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
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    @Test
    void aMovedPredecessorPushesAutomaticSuccessorsToTheFirstWorkingDay() throws Exception {
        String owner = user("Pianificatrice");
        String project = project(owner);
        holiday(owner, "2027-03-08");

        String a = task(owner, project, "A", "2027-03-01T09:00:00", "2027-03-03T17:00:00", null);
        String b = task(owner, project, "B", "2027-03-04T09:00:00", "2027-03-05T17:00:00", null);
        String manual = task(owner, project, "Manuale", "2027-03-04T09:00:00", "2027-03-04T17:00:00", "MANUAL");
        String ss = task(owner, project, "SS", "2027-03-01T09:00:00", "2027-03-01T17:00:00", null);
        String ff = task(owner, project, "FF", "2027-03-01T09:00:00", "2027-03-02T17:00:00", null);

        link(owner, project, a, b, "FINISH_TO_START", 0, 200);
        link(owner, project, a, manual, "FINISH_TO_START", 0, 200);
        // Start-to-start with one working day of lag: one day after A starts.
        link(owner, project, a, ss, "START_TO_START", 480, 200);
        assertDates(owner, project, ss, "2027-03-02T09:00", "2027-03-02T17:00");
        // Finish-to-finish: FF ends with A (Wednesday), keeping its two working days.
        link(owner, project, a, ff, "FINISH_TO_FINISH", 0, 200);
        assertDates(owner, project, ff, "2027-03-02T09:00", "2027-03-03T17:00");

        // A now ends on Friday: B cannot start on the weekend nor on Monday's holiday, so it starts on Tuesday and
        // keeps its two working days. The manual task stays where it was put.
        send("PUT", tasks(owner, project) + "/" + a, owner, Map.of("plannedFinish", "2027-03-05T17:00:00"), 200);
        assertDates(owner, project, b, "2027-03-09T09:00", "2027-03-10T17:00");
        assertDates(owner, project, manual, "2027-03-04T09:00", "2027-03-04T17:00");
        assertDates(owner, project, ff, "2027-03-04T09:00", "2027-03-05T17:00");
        JsonNode stored = send("GET", tasks(owner, project) + "/" + manual, owner, null, 200);
        assertEquals("MANUAL", stored.get("schedulingMode").asText());

        // Moving A back does not pull its successors earlier.
        send("PUT", tasks(owner, project) + "/" + a, owner, Map.of("plannedFinish", "2027-03-03T17:00:00"), 200);
        assertDates(owner, project, b, "2027-03-09T09:00", "2027-03-10T17:00");

        // Switching the manual task to automatic places it after A.
        send("PUT", tasks(owner, project) + "/" + manual, owner, Map.of("schedulingMode", "AUTO"), 200);
        assertDates(owner, project, manual, "2027-03-04T09:00", "2027-03-04T17:00");
        send("PUT", tasks(owner, project) + "/" + a, owner, Map.of("plannedFinish", "2027-03-04T17:00:00"), 200);
        assertDates(owner, project, manual, "2027-03-05T09:00", "2027-03-05T17:00");

        send("PUT", tasks(owner, project) + "/" + manual, owner, Map.of("schedulingMode", "SOMETIMES"), 400);
        // A link that closes a loop is refused.
        link(owner, project, b, a, "FINISH_TO_START", 0, 409);

        JsonNode gantt = send("GET", tasks(owner, project) + "/gantt", owner, null, 200);
        Map<String, String> modes = new HashMap<>();
        gantt.forEach(row -> modes.put(row.get("id").asText(), row.get("schedulingMode").asText()));
        assertEquals("AUTO", modes.get(b));
    }

    @Test
    void theChartListsTheDaysOffOfTheWorkingCalendar() throws Exception {
        String owner = user("Calendario");
        String project = project(owner);
        String outsider = user("Esterno");
        holiday(owner, "2027-04-05");

        String route = tasks(owner, project) + "/gantt/non-working-days?from=2027-04-01&to=2027-04-11";
        List<String> days = new ArrayList<>();
        send("GET", route, owner, null, 200).forEach(day -> days.add(day.asText()));
        assertEquals(List.of("2027-04-03", "2027-04-04", "2027-04-05", "2027-04-10", "2027-04-11"), days);

        send("GET", tasks(owner, project) + "/gantt/non-working-days?from=2027-04-11&to=2027-04-01", owner, null, 400);
        send("GET", tasks(owner, project) + "/gantt/non-working-days?from=2027-01-01&to=2031-01-01", owner, null, 400);
        send("GET", route.replace(owner, outsider), outsider, null, 403);
    }

    @Test
    void wbsNodesAreCreatedWithAndWithoutATaskAndNumbered() throws Exception {
        String owner = user("Struttura");
        String project = project(owner);
        String wbs = "/api/users/" + owner + "/projects/" + project + "/wbs";
        String linked = task(owner, project, "Collegato", null, null, null);

        JsonNode first = send("POST", wbs, owner, Map.of("name", "Analisi"), 200);
        JsonNode second = send("POST", wbs, owner, Map.of("name", "Sviluppo", "taskId", linked, "sortOrder", 1), 200);
        JsonNode child = send("POST", wbs, owner, Map.of("name", "Requisiti", "parentId", first.get("id").asText()), 200);
        assertEquals("Collegato", second.get("taskTitle").asText());

        Map<String, String> codes = new HashMap<>();
        for (JsonNode node : List.of(first, second, child)) {
            JsonNode stored = send("GET", wbs + "/" + node.get("id").asText(), owner, null, 200);
            codes.put(stored.get("name").asText(), stored.get("wbsCode").asText());
        }
        assertEquals(Map.of("Analisi", "1", "Sviluppo", "2", "Requisiti", "1.1"), codes);
    }

    private void assertDates(String owner, String project, String task, String start, String finish) throws Exception {
        JsonNode stored = send("GET", tasks(owner, project) + "/" + task, owner, null, 200);
        assertEquals(start, stored.get("plannedStart").asText().substring(0, 16), stored.get("title").asText() + " start");
        assertEquals(finish, stored.get("plannedFinish").asText().substring(0, 16), stored.get("title").asText() + " finish");
    }

    private void holiday(String actor, String date) throws Exception {
        String standard = null;
        for (JsonNode calendar : send("GET", "/api/calendars", actor, null, 200)) {
            if ("Standard".equals(calendar.get("name").asText())) standard = calendar.get("id").asText();
        }
        assertNotNull(standard, "Standard calendar seeded by the migrations");
        send("POST", "/api/calendars/" + standard + "/exceptions", actor,
                Map.of("date", date, "isWorkingDay", false, "description", "Festivo"), 200);
    }

    private String task(String owner, String project, String title, String start, String finish, String mode) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        if (start != null) body.put("plannedStart", start);
        if (finish != null) body.put("plannedFinish", finish);
        if (mode != null) body.put("schedulingMode", mode);
        return send("POST", tasks(owner, project), owner, body, 201).get("id").asText();
    }

    private void link(String owner, String project, String from, String to, String type, int lag, int expected) throws Exception {
        send("POST", "/api/users/" + owner + "/projects/" + project + "/dependencies", owner,
                Map.of("predecessorId", from, "successorId", to, "type", type, "lag", lag), expected);
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "gantt-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Cronoprogramma"), 201).get("id").asText();
    }

    private static String tasks(String owner, String project) {
        return "/api/users/" + owner + "/projects/" + project + "/tasks";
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
}

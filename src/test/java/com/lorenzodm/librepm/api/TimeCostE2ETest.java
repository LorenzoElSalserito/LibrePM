package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.ActualCostRecordRepository;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.FundAllocationRepository;
import com.lorenzodm.librepm.repository.TimeEntryRepository;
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
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Time entries as the record of spent time, the running timer that records only on confirmation, task progress and
 * cost entries, on a real SQLite database built by the migrations.
 */
class TimeCostE2ETest {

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
    void timeEntriesAreTheRecordOfSpentTime() throws Exception {
        String owner = user("Contabile ore");
        String project = project(owner, "Ore");
        String task = task(owner, project, Map.of("title", "Analisi"));
        String today = LocalDate.now().toString();

        // A client cannot pass typed time off as timer time; the kind of work defaults to ordinary work.
        JsonNode first = send("POST", "/api/time-entries", owner,
                Map.of("taskId", task, "entryDate", today, "durationMinutes", 90, "type", "TIMER"), 201);
        assertEquals("MANUAL", first.get("type").asText());
        assertEquals("WORK", first.get("activity").asText());
        JsonNode meeting = send("POST", "/api/time-entries", owner, Map.of("taskId", task, "entryDate", today,
                "durationMinutes", 45, "activity", "meeting", "description", "  Riunione di avvio  "), 201);
        assertEquals("MEETING", meeting.get("activity").asText());
        assertEquals("Riunione di avvio", meeting.get("description").asText());

        JsonNode spent = send("GET", tasks(owner, project) + "/" + task, owner, null, 200);
        assertEquals(135, spent.get("actualEffort").asInt());
        assertEquals(2.25, spent.get("actualEffortHours").asDouble());

        // Refused: an unknown kind, more than a day of work.
        send("POST", "/api/time-entries", owner, Map.of("taskId", task, "entryDate", today, "durationMinutes", 10,
                "activity", "PAUSA"), 400);
        send("POST", "/api/time-entries", owner, Map.of("taskId", task, "entryDate", today, "durationMinutes", 1441), 400);

        JsonNode changed = send("PUT", "/api/time-entries/" + meeting.get("id").asText(), owner,
                Map.of("durationMinutes", 30, "activity", "REVIEW"), 200);
        assertEquals("REVIEW", changed.get("activity").asText());
        assertEquals(2.0, send("GET", tasks(owner, project) + "/" + task, owner, null, 200).get("actualEffortHours").asDouble());
        send("DELETE", "/api/time-entries/" + first.get("id").asText(), owner, null, 204);
        send("DELETE", "/api/time-entries/" + meeting.get("id").asText(), owner, null, 204);
        JsonNode none = send("GET", tasks(owner, project) + "/" + task, owner, null, 200);
        assertEquals(0, none.get("actualEffort").asInt());
        assertTrue(none.get("actualEffortHours").isNull());
    }

    @Test
    void onlyTheAuthorOrWhoManagesTheProjectChangesAnEntry() throws Exception {
        String owner = user("Responsabile");
        String author = user("Autrice");
        String colleague = user("Collega");
        String project = project(owner, "Squadra");
        member(owner, project, author, "EDITOR");
        member(owner, project, colleague, "EDITOR");
        String task = task(owner, project, Map.of("title", "Collaudo"));
        String entry = send("POST", "/api/time-entries", author, Map.of("taskId", task,
                "entryDate", LocalDate.now().toString(), "durationMinutes", 60), 201).get("id").asText();

        send("PUT", "/api/time-entries/" + entry, colleague, Map.of("durationMinutes", 600), 403);
        send("DELETE", "/api/time-entries/" + entry, colleague, null, 403);
        assertEquals(50, send("PUT", "/api/time-entries/" + entry, author, Map.of("durationMinutes", 50), 200)
                .get("durationMinutes").asInt());
        assertEquals(40, send("PUT", "/api/time-entries/" + entry, owner, Map.of("durationMinutes", 40), 200)
                .get("durationMinutes").asInt());
        // Everyone in the project still reads it.
        assertEquals(1, send("GET", "/api/time-entries/task/" + task, colleague, null, 200).size());
        send("DELETE", "/api/time-entries/" + entry, owner, null, 204);
    }

    @Test
    void theTimerRecordsOnlyWhatThePersonConfirms() throws Exception {
        String owner = user("Titolare timer");
        String editor = user("Cronometrista");
        String viewer = user("Osservatore");
        String project = project(owner, "Cronometro");
        member(owner, project, editor, "EDITOR");
        member(owner, project, viewer, "VIEWER");
        String task = task(owner, project, Map.of("title", "Stesura"));
        String other = task(owner, project, Map.of("title", "Revisione"));
        String timers = "/api/users/" + editor + "/focus-sessions";

        // A member who writes time starts a timer; one at a time, and only their own.
        JsonNode started = send("POST", timers + "/tasks/" + task + "/start", editor, null, 201);
        assertEquals(task, started.get("taskId").asText());
        assertEquals("Stesura", started.get("taskTitle").asText());
        assertEquals(project, started.get("projectId").asText());
        send("POST", timers + "/tasks/" + other + "/start", editor, null, 409);
        assertEquals(1, send("GET", timers + "/running", editor, null, 200).size());
        send("GET", timers + "/running", owner, null, 403);
        send("POST", "/api/users/" + viewer + "/focus-sessions/tasks/" + task + "/start", viewer, null, 403);
        send("POST", "/api/users/" + owner + "/focus-sessions/" + started.get("id").asText() + "/stop", owner,
                Map.of("save", false), 404);

        // Discarded: nothing recorded, the timer is gone.
        send("POST", timers + "/" + started.get("id").asText() + "/stop", editor, Map.of("save", false), 204);
        assertEquals(0, send("GET", timers + "/running", editor, null, 200).size());
        assertEquals(0, send("GET", "/api/time-entries/task/" + task, editor, null, 200).size());

        // Confirmed: one timer entry with the minutes, kind and day the person chose.
        String again = send("POST", timers + "/tasks/" + other + "/start", editor, null, 201).get("id").asText();
        String yesterday = LocalDate.now().minusDays(1).toString();
        JsonNode saved = send("POST", timers + "/" + again + "/stop", editor, Map.of("save", true,
                "durationMinutes", 25, "activity", "REVIEW", "description", "Seconda lettura", "entryDate", yesterday), 200);
        assertEquals("TIMER", saved.get("type").asText());
        assertEquals("REVIEW", saved.get("activity").asText());
        assertEquals(25, saved.get("durationMinutes").asInt());
        assertEquals(yesterday, saved.get("entryDate").asText());
        assertEquals(editor, saved.get("userId").asText());
        assertEquals(25, send("GET", tasks(owner, project) + "/" + other, owner, null, 200).get("actualEffort").asInt());
        send("POST", timers + "/" + again + "/stop", editor, Map.of("save", true), 404);

        // A confirmed time with no minutes records the measured time, at least one minute.
        String measured = send("POST", timers + "/tasks/" + task + "/start", editor, null, 201).get("id").asText();
        assertEquals(1, send("POST", timers + "/" + measured + "/stop", editor, Map.of("save", true), 200)
                .get("durationMinutes").asInt());

        // The daily totals come from the entries, and only for oneself.
        JsonNode heatmap = send("GET", "/api/users/" + editor + "/analytics/focus-heatmap?range=7", editor, null, 200).get("data");
        Map<String, Long> minutes = new HashMap<>();
        heatmap.forEach(day -> minutes.put(day.get("date").asText(), day.get("totalMinutes").asLong()));
        assertEquals(25L, minutes.get(yesterday));
        assertEquals(1L, minutes.get(LocalDate.now().toString()));
        send("GET", "/api/users/" + editor + "/analytics/focus-heatmap", owner, null, 403);
    }

    @Test
    void recordedTimeIsNotOverwrittenByAStaleTaskSave() throws Exception {
        String owner = user("Titolare ore");
        String project = project(owner, "Ore");
        String task = task(owner, project, Map.of("title", "Con tempo"));
        send("POST", "/api/time-entries", owner, Map.of("taskId", task,
                "entryDate", "2030-01-10", "durationMinutes", 90), 201);
        send("PUT", tasks(owner, project) + "/" + task, owner,
                Map.of("title", "Con tempo", "actualEffort", 5, "actualEffortHours", 0.1), 200);
        JsonNode saved = send("GET", tasks(owner, project) + "/" + task, owner, null, 200);
        assertEquals(90, saved.get("actualEffort").asInt());
        assertEquals(1.5, saved.get("actualEffortHours").asDouble());
    }

    @Test
    void aTimerLeftOnAProjectNoLongerReadableDoesNotBlockTheNextOne() throws Exception {
        String owner = user("Titolare");
        String former = user("Ex collaboratrice");
        String project = project(owner, "Lasciato");
        member(owner, project, former, "EDITOR");
        String left = task(owner, project, Map.of("title", "Rimasto acceso"));
        String timers = "/api/users/" + former + "/focus-sessions";
        send("POST", timers + "/tasks/" + left + "/start", former, null, 201);
        send("DELETE", "/api/users/" + owner + "/projects/" + project + "/members/" + former, owner, null, 204);
        assertEquals(0, send("GET", timers + "/running", former, null, 200).size(), "no longer shown");

        String own = project(former, "Suo");
        String next = task(former, own, Map.of("title", "Nuovo lavoro"));
        send("POST", timers + "/tasks/" + next + "/start", former, null, 201);
        JsonNode running = send("GET", timers + "/running", former, null, 200);
        assertEquals(1, running.size());
        assertEquals(next, running.get(0).get("taskId").asText());
        assertEquals(0, send("GET", "/api/time-entries/task/" + left, owner, null, 200).size(), "the dropped timer recorded nothing");
    }

    @Test
    void progressIsSetClearedAndTravelsWithTimeInTheExport() throws Exception {
        String owner = user("Avanzamento");
        String project = project(owner, "Percentuali");
        String task = send("POST", tasks(owner, project), owner, Map.of("title", "Bozza", "progress", 40), 201)
                .get("id").asText();
        assertEquals(40, send("GET", tasks(owner, project) + "/" + task, owner, null, 200).get("progress").asInt());
        assertEquals(70, send("PUT", tasks(owner, project) + "/" + task, owner, Map.of("progress", 70), 200)
                .get("progress").asInt());
        send("PUT", tasks(owner, project) + "/" + task, owner, Map.of("progress", 101), 400);
        send("POST", "/api/time-entries", owner, Map.of("taskId", task, "entryDate", LocalDate.now().toString(),
                "durationMinutes", 75, "activity", "TRAVEL", "description", "Sopralluogo"), 201);

        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        send("POST", "/api/users/" + owner + "/workspace/import", owner, exported, 200);
        JsonNode projects = send("GET", "/api/users/" + owner + "/projects", owner, null, 200);
        JsonNode list = projects.has("content") ? projects.get("content") : projects;
        String copy = null;
        for (JsonNode p : list) if (!p.get("id").asText().equals(project)) copy = p.get("id").asText();
        assertNotNull(copy);
        JsonNode copied = send("GET", tasks(owner, copy), owner, null, 200);
        JsonNode copiedTask = (copied.has("content") ? copied.get("content") : copied).get(0);
        assertEquals(70, copiedTask.get("progress").asInt());
        assertEquals(75, copiedTask.get("actualEffort").asInt());
        JsonNode entries = send("GET", "/api/time-entries/task/" + copiedTask.get("id").asText(), owner, null, 200);
        assertEquals(1, entries.size());
        assertEquals("TRAVEL", entries.get(0).get("activity").asText());
        assertEquals("Sopralluogo", entries.get(0).get("description").asText());

        // Clearing the progress leaves it unset.
        HttpRequest clear = HttpRequest.newBuilder(URI.create(base + tasks(owner, project) + "/" + task))
                .method("PUT", HttpRequest.BodyPublishers.ofString("{}"))
                .header("Content-Type", "application/json").header("X-User-Id", owner)
                .header("X-LibrePM-Clear-Fields", "progress").build();
        assertEquals(200, http.send(clear, HttpResponse.BodyHandlers.ofString()).statusCode());
        assertTrue(send("GET", tasks(owner, project) + "/" + task, owner, null, 200).get("progress").isNull());
    }

    @Test
    void theGanttShowsTheProgressSetAndEstimatesItOnlyWhenUnset() throws Exception {
        String owner = user("Pianificatrice");
        String project = project(owner, "Cronoprogramma");
        String task = send("POST", tasks(owner, project), owner,
                Map.of("title", "Rilievo", "estimatedEffort", 600), 201).get("id").asText();
        send("POST", "/api/time-entries", owner, Map.of("taskId", task, "entryDate", LocalDate.now().toString(),
                "durationMinutes", 60), 201);
        assertEquals(10, ganttProgress(owner, project, task), "estimated from effort while unset");
        send("PUT", tasks(owner, project) + "/" + task, owner, Map.of("progress", 50), 200);
        assertEquals(50, ganttProgress(owner, project, task), "the progress set wins");
    }

    private int ganttProgress(String owner, String project, String task) throws Exception {
        for (JsonNode bar : send("GET", tasks(owner, project) + "/gantt", owner, null, 200)) {
            if (bar.get("id").asText().equals(task)) return bar.get("progress").asInt();
        }
        throw new AssertionError("task missing from the Gantt");
    }

    @Test
    void costsAreChangedAndLeaveNothingBehind() throws Exception {
        String owner = user("Tesoriera");
        String viewer = user("Revisore conti");
        String project = project(owner, "Bilancio");
        member(owner, project, viewer, "VIEWER");
        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Bilancio 2031", "totalAmount", 5000), 200)
                .get("id").asText();
        String travel = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Trasferte", "plannedAmount", 1000), 200).get("id").asText();
        String supplies = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Materiali", "plannedAmount", 800), 200).get("id").asText();
        String cost = send("POST", finance + "/costs", owner, Map.of("budgetLineId", travel, "amount", 120,
                "costDate", "2031-02-03", "description", "Treno"), 200).get("id").asText();
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", supplies, "amount", 30,
                "costDate", "2031-02-04", "description", "Carta"), 200);

        // Every cost of the project, without naming a line; viewers read, and change nothing.
        assertEquals(2, send("GET", finance + "/costs", owner, null, 200).size());
        assertEquals(1, send("GET", finance + "/costs?budgetLineId=" + travel, owner, null, 200).size());
        send("PUT", finance + "/costs/" + cost, viewer, Map.of("amount", 1), 403);

        // A corrected amount moved to another line: both actual totals follow.
        JsonNode moved = send("PUT", finance + "/costs/" + cost, owner,
                Map.of("amount", 150, "budgetLineId", supplies, "description", "Treno e taxi"), 200);
        assertEquals(150.0, moved.get("amount").asDouble());
        assertEquals("2031-02-03", moved.get("costDate").asText());
        Map<String, Double> actual = new HashMap<>();
        send("GET", finance + "/budgets/" + budget + "/lines", owner, null, 200)
                .forEach(l -> actual.put(l.get("id").asText(), l.get("actualAmount").asDouble()));
        assertEquals(0.0, actual.get(travel));
        assertEquals(180.0, actual.get(supplies));
        String foreign = project(owner, "Altro bilancio");
        send("PUT", "/api/projects/" + foreign + "/finance/costs/" + cost, owner, Map.of("amount", 1), 404);
        send("PUT", finance + "/costs/" + cost, owner, Map.of("amount", -5), 400);

        // Deleting a line or a budget takes its costs and allocations along.
        String fund = send("POST", finance + "/funding", owner, Map.of("name", "Contributo", "totalAmount", 900), 200)
                .get("id").asText();
        send("POST", finance + "/allocations", owner, Map.of("fundingSourceId", fund, "budgetLineId", travel,
                "allocatedAmount", 300), 200);
        send("DELETE", finance + "/lines/" + travel, owner, null, 204);
        assertEquals(0, context.getBean(FundAllocationRepository.class).findByBudgetLineId(travel).size());
        send("DELETE", finance + "/budgets/" + budget, owner, null, 204);
        assertEquals(0, send("GET", finance + "/costs", owner, null, 200).size());
        assertTrue(context.getBean(ActualCostRecordRepository.class).findByBudgetLineIdOrderByCostDateDesc(supplies).isEmpty());
        assertTrue(context.getBean(BudgetLineRepository.class).findById(supplies).isEmpty());
    }

    @Test
    void deletingATaskOrAProjectTakesItsTimeAndFinanceAlong() throws Exception {
        String owner = user("Pulizie");
        String project = project(owner, "Temporaneo");
        String gone = task(owner, project, Map.of("title", "Da togliere"));
        String kept = task(owner, project, Map.of("title", "Da tenere"));
        String today = LocalDate.now().toString();
        for (String t : List.of(gone, kept)) {
            send("POST", "/api/time-entries", owner, Map.of("taskId", t, "entryDate", today, "durationMinutes", 20), 201);
        }
        TimeEntryRepository entries = context.getBean(TimeEntryRepository.class);
        send("DELETE", tasks(owner, project) + "/" + gone, owner, null, 204);
        assertTrue(entries.findActiveByTaskId(gone).isEmpty());
        assertEquals(1, entries.findByProjectId(project).size());

        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Breve"), 200).get("id").asText();
        String line = send("POST", finance + "/budgets/" + budget + "/lines", owner, Map.of("name", "Varie"), 200)
                .get("id").asText();
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 10, "costDate", today,
                "description", "Spesa"), 200);
        send("DELETE", "/api/users/" + owner + "/projects/" + project, owner, null, 204);
        assertTrue(entries.findActiveByTaskId(kept).isEmpty());
        assertTrue(context.getBean(ActualCostRecordRepository.class).findByBudgetLineIdOrderByCostDateDesc(line).isEmpty());
        assertTrue(context.getBean(BudgetLineRepository.class).findById(line).isEmpty());
    }

    @Test
    void rateCardsAreNoLongerOpenToAnyone() throws Exception {
        String someone = user("Curioso");
        send("GET", "/api/rate-cards?scope=USER&entityId=" + someone, someone, null, 404);
        send("POST", "/api/rate-cards", someone, Map.of("scope", "USER", "scopeEntityId", someone,
                "hourlyRate", 1, "effectiveFrom", "2031-01-01"), 404);
    }

    private void member(String owner, String project, String user, String role) throws Exception {
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner,
                Map.of("userId", user, "role", role), 200);
    }

    private String task(String owner, String project, Map<String, Object> body) throws Exception {
        return send("POST", tasks(owner, project), owner, body, 201).get("id").asText();
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "time-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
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

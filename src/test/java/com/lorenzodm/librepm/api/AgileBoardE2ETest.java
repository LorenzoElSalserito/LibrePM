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
 * Sprints, backlog, WIP limits, allowed status changes per type and the task types of a project, on a real SQLite
 * database built by the migrations. The board reads tasks: a task in a sprint is the same task, never a copy.
 */
class AgileBoardE2ETest {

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
    void aSprintIsPlannedStartedAndClosedWithAnAggregateSummary() throws Exception {
        String owner = user("Scrum");
        String project = project(owner);
        String sprints = "/api/users/" + owner + "/projects/" + project + "/sprints";

        send("POST", sprints, owner, Map.of("name", " "), 400);
        send("POST", sprints, owner, Map.of("name", "Rovesciato", "startDate", "2027-05-10", "endDate", "2027-05-03"), 400);
        JsonNode sprint = send("POST", sprints, owner, Map.of("name", "Sprint 1", "goal", "Prima consegna",
                "startDate", "2027-05-03", "endDate", "2027-05-14", "capacityHours", 40), 201);
        String sprintId = sprint.get("id").asText();
        assertEquals("PLANNED", sprint.get("status").asText());

        String done = task(owner, project, Map.of("title", "Fatto", "estimatedEffort", 120, "sprintId", sprintId));
        String open = task(owner, project, Map.of("title", "Aperto", "estimatedEffort", 60));
        String backlog = task(owner, project, Map.of("title", "Nel backlog"));
        // An archived task in the iteration counts nowhere in its figures and stays where it is.
        String archived = task(owner, project, Map.of("title", "Archiviato", "estimatedEffort", 30, "sprintId", sprintId));
        send("PATCH", tasks(owner, project) + "/" + archived + "/archived?archived=true", owner, null, 200);
        send("PUT", tasks(owner, project) + "/" + open, owner, Map.of("sprintId", sprintId), 200);
        send("PATCH", tasks(owner, project) + "/" + done + "/status", owner, Map.of("statusId", "ts-done"), 200);
        assertEquals(sprintId, send("GET", tasks(owner, project) + "/" + open, owner, null, 200).get("sprintId").asText());
        assertTrue(send("GET", tasks(owner, project) + "/" + backlog, owner, null, 200).get("sprintId").isNull());
        // The task's history names the iteration it joined.
        JsonNode moved = null;
        for (JsonNode entry : send("GET", tasks(owner, project) + "/" + open + "/activity", owner, null, 200)) {
            if ("sprint".equals(entry.path("details").path("field").asText())) moved = entry.get("details");
        }
        assertNotNull(moved);
        assertTrue(moved.get("oldValue").isNull());
        assertEquals("Sprint 1", moved.get("newValue").asText());

        JsonNode listed = send("GET", sprints, owner, null, 200).get(0);
        assertEquals(2, listed.get("taskCount").asInt());
        assertEquals(1, listed.get("doneCount").asInt());
        assertEquals(180, listed.get("estimatedMinutes").asInt());
        assertEquals(120, listed.get("doneMinutes").asInt());

        // One active sprint per project; a closed sprint takes no tasks and keeps its record.
        String second = send("POST", sprints, owner, Map.of("name", "Sprint 2"), 201).get("id").asText();
        send("POST", sprints + "/" + sprintId + "/close", owner, null, 409);
        send("POST", sprints + "/" + sprintId + "/start", owner, null, 200);
        send("POST", sprints + "/" + second + "/start", owner, null, 409);
        JsonNode closed = send("POST", sprints + "/" + sprintId + "/close", owner, null, 200);
        assertEquals("CLOSED", closed.get("status").asText());
        JsonNode summary = closed.get("summary");
        assertEquals(2, summary.get("committed").asInt());
        assertEquals(1, summary.get("completed").asInt());
        assertEquals(1, summary.get("carriedOver").asInt());
        assertEquals(180, summary.get("committedMinutes").asInt());
        assertEquals(120, summary.get("completedMinutes").asInt());
        assertEquals(40.0, summary.get("capacityHours").asDouble());
        // Totals only: nothing names a person.
        assertFalse(summary.toString().contains(owner));
        assertTrue(send("GET", tasks(owner, project) + "/" + open, owner, null, 200).get("sprintId").isNull());
        assertEquals(sprintId, send("GET", tasks(owner, project) + "/" + done, owner, null, 200).get("sprintId").asText());
        assertEquals(sprintId, send("GET", tasks(owner, project) + "/" + archived, owner, null, 200).get("sprintId").asText());

        send("PUT", tasks(owner, project) + "/" + backlog, owner, Map.of("sprintId", sprintId), 409);
        send("PUT", tasks(owner, project) + "/" + done, owner, Map.of("sprintId", ""), 409);
        send("PUT", sprints + "/" + sprintId, owner, Map.of("name", "Rinominato"), 409);
        JsonNode retro = send("PUT", sprints + "/" + sprintId, owner, Map.of("retrospective", "Stime troppo strette"), 200);
        assertEquals("Stime troppo strette", retro.get("retrospective").asText());
        send("DELETE", sprints + "/" + sprintId, owner, null, 409);

        // Deleting a planned sprint returns its tasks to the backlog.
        send("PUT", tasks(owner, project) + "/" + backlog, owner, Map.of("sprintId", second), 200);
        send("DELETE", sprints + "/" + second, owner, null, 204);
        assertTrue(send("GET", tasks(owner, project) + "/" + backlog, owner, null, 200).get("sprintId").isNull());

        // A sprint of another project is refused.
        String otherProject = project(owner);
        String foreign = send("POST", "/api/users/" + owner + "/projects/" + otherProject + "/sprints", owner,
                Map.of("name", "Altrove"), 201).get("id").asText();
        send("PUT", tasks(owner, project) + "/" + backlog, owner, Map.of("sprintId", foreign), 400);

        // Deleting a project removes its iterations and WIP limits, also where no foreign key does it (MariaDB).
        send("PUT", "/api/users/" + owner + "/projects/" + otherProject + "/board/wip-limits", owner, Map.of("ts-todo", 4), 200);
        send("DELETE", "/api/users/" + owner + "/projects/" + otherProject, owner, null, 204);
        assertTrue(context.getBean(com.lorenzodm.librepm.repository.SprintRepository.class)
                .findByProjectIdOrderByCreatedAtAsc(otherProject).isEmpty());
        assertTrue(context.getBean(com.lorenzodm.librepm.repository.ProjectWipLimitRepository.class)
                .findByProjectId(otherProject).isEmpty());
    }

    @Test
    void viewersReadSprintsAndLimitsButChangeNothing() throws Exception {
        String owner = user("Titolare");
        String viewer = user("Lettore");
        String outsider = user("Esterno");
        String project = project(owner);
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner,
                Map.of("userId", viewer, "role", "VIEWER"), 200);
        String sprints = "/api/users/" + owner + "/projects/" + project + "/sprints";
        String sprintId = send("POST", sprints, owner, Map.of("name", "Sprint"), 201).get("id").asText();
        String limits = "/api/users/" + owner + "/projects/" + project + "/board/wip-limits";
        assertEquals(Map.of("ts-in-progress", 2), json.convertValue(
                send("PUT", limits, owner, Map.of("ts-in-progress", 2, "ts-review", 0), 200), Map.class));

        String asViewer = sprints.replace(owner, viewer);
        assertEquals(1, send("GET", asViewer, viewer, null, 200).size());
        assertEquals(2, send("GET", limits.replace(owner, viewer), viewer, null, 200).get("ts-in-progress").asInt());
        send("POST", asViewer, viewer, Map.of("name", "Mio"), 403);
        send("POST", asViewer + "/" + sprintId + "/start", viewer, null, 403);
        send("DELETE", asViewer + "/" + sprintId, viewer, null, 403);
        send("PUT", limits.replace(owner, viewer), viewer, Map.of("ts-in-progress", 9), 403);
        send("GET", sprints.replace(owner, outsider), outsider, null, 403);

        send("PUT", limits, owner, Map.of("ts-in-progress", -1), 400);
        send("PUT", limits, owner, Map.of("missing-status", 3), 400);
        assertEquals(0, send("PUT", limits, owner, Map.of(), 200).size());
    }

    @Test
    void aTypeWithTransitionsChangesStatusOnlyAlongThem() throws Exception {
        String owner = user("Workflow");
        String project = project(owner);
        String bug = task(owner, project, Map.of("title", "Difetto", "type", "BUG"));
        String plain = task(owner, project, Map.of("title", "Libero"));

        try {
            send("PUT", "/api/workflow/transitions/BUG", owner, List.of(
                    Map.of("fromStatusId", "ts-todo", "toStatusId", "ts-in-progress"),
                    Map.of("fromStatusId", "ts-in-progress", "toStatusId", "ts-done")), 200);
            send("PUT", "/api/workflow/transitions/BUG", owner, List.of(Map.of("fromStatusId", "ts-todo", "toStatusId", "ts-todo")), 400);
            send("PUT", "/api/workflow/transitions/NOPE", owner, List.of(), 400);
            assertEquals(2, send("GET", "/api/workflow/transitions", owner, null, 200).size());

            // To do → done skips a step: refused on both routes. Keeping the same status is always fine.
            send("PATCH", tasks(owner, project) + "/" + bug + "/status", owner, Map.of("statusId", "ts-done"), 409);
            send("PUT", tasks(owner, project) + "/" + bug, owner, Map.of("statusId", "ts-done"), 409);
            send("PUT", tasks(owner, project) + "/" + bug, owner, Map.of("statusId", "ts-todo", "title", "Difetto 1"), 200);
            send("PATCH", tasks(owner, project) + "/" + bug + "/status", owner, Map.of("statusId", "ts-in-progress"), 200);
            send("PUT", tasks(owner, project) + "/" + bug, owner, Map.of("statusId", "ts-done"), 200);
            // A type without transitions stays free.
            send("PATCH", tasks(owner, project) + "/" + plain + "/status", owner, Map.of("statusId", "ts-done"), 200);
        } finally {
            send("PUT", "/api/workflow/transitions/BUG", owner, List.of(), 200);
        }
        assertEquals(0, send("GET", "/api/workflow/transitions", owner, null, 200).size());
    }

    @Test
    void aProjectOffersOnlyItsEnabledTaskTypes() throws Exception {
        String owner = user("Tipi");
        String project = project(owner);
        String path = "/api/users/" + owner + "/projects/" + project;
        String existing = task(owner, project, Map.of("title", "Riunione esistente", "type", "MEETING"));

        JsonNode updated = send("PUT", path, owner, Map.of("enabledTaskTypes", List.of("BUG")), 200);
        assertEquals(List.of("TASK", "BUG"), json.convertValue(updated.get("enabledTaskTypes"), List.class));
        send("PUT", path, owner, Map.of("enabledTaskTypes", List.of("NOPE")), 400);

        task(owner, project, Map.of("title", "Difetto", "type", "BUG"));
        task(owner, project, Map.of("title", "Semplice"));
        send("POST", tasks(owner, project), owner, Map.of("title", "Riunione", "type", "MEETING"), 400);
        // An existing task of a type switched off keeps it, and can still be edited.
        send("PUT", tasks(owner, project) + "/" + existing, owner, Map.of("title", "Riunione rinominata", "type", "MEETING"), 200);
        send("PUT", tasks(owner, project) + "/" + existing, owner, Map.of("type", "FEATURE"), 400);

        JsonNode all = send("PUT", path, owner, Map.of("enabledTaskTypes", List.of()), 200);
        assertEquals(0, all.get("enabledTaskTypes").size());
        task(owner, project, Map.of("title", "Riunione", "type", "MEETING"));
    }

    @Test
    void sprintsAndTypesTravelInTheWorkspaceExport() throws Exception {
        String owner = user("Esporta");
        String project = project(owner);
        String sprints = "/api/users/" + owner + "/projects/" + project + "/sprints";
        String closedId = send("POST", sprints, owner, Map.of("name", "Chiuso", "capacityHours", 10), 201).get("id").asText();
        String done = task(owner, project, Map.of("title", "Consegnato", "sprintId", closedId));
        send("PATCH", tasks(owner, project) + "/" + done + "/status", owner, Map.of("statusId", "ts-done"), 200);
        send("POST", sprints + "/" + closedId + "/start", owner, null, 200);
        send("POST", sprints + "/" + closedId + "/close", owner, null, 200);
        String activeId = send("POST", sprints, owner, Map.of("name", "In corso"), 201).get("id").asText();
        task(owner, project, Map.of("title", "In lavorazione", "sprintId", activeId));
        send("POST", sprints + "/" + activeId + "/start", owner, null, 200);
        send("PUT", "/api/users/" + owner + "/projects/" + project, owner, Map.of("enabledTaskTypes", List.of("BUG")), 200);

        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        JsonNode imported = send("POST", "/api/users/" + owner + "/workspace/import", owner, exported, 200);
        assertTrue(imported.toString().contains("tasks"), imported.toString());

        JsonNode projects = send("GET", "/api/users/" + owner + "/projects", owner, null, 200);
        JsonNode list = projects.has("content") ? projects.get("content") : projects;
        String copy = null;
        for (JsonNode p : list) if (!p.get("id").asText().equals(project)) copy = p.get("id").asText();
        assertNotNull(copy);
        JsonNode copied = send("GET", "/api/users/" + owner + "/projects/" + copy + "/sprints", owner, null, 200);
        Map<String, JsonNode> byName = new HashMap<>();
        copied.forEach(s -> byName.put(s.get("name").asText(), s));
        assertEquals("CLOSED", byName.get("Chiuso").get("status").asText());
        assertEquals(1, byName.get("Chiuso").get("summary").get("completed").asInt());
        assertEquals("ACTIVE", byName.get("In corso").get("status").asText());
        assertEquals(1, byName.get("In corso").get("taskCount").asInt());
        JsonNode copiedProject = send("GET", "/api/users/" + owner + "/projects/" + copy, owner, null, 200);
        assertEquals(List.of("TASK", "BUG"), json.convertValue(copiedProject.get("enabledTaskTypes"), List.class));
    }

    private String task(String owner, String project, Map<String, Object> body) throws Exception {
        return send("POST", tasks(owner, project), owner, body, 201).get("id").asText();
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "agile-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Board"), 201).get("id").asText();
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

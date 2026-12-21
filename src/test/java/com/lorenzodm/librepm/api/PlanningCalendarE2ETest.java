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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Versions, the roadmap, task reminders and the revocable calendar feed, on a real SQLite database built by the
 * migrations. The roadmap and the feed read tasks, versions and iterations where they live.
 */
class PlanningCalendarE2ETest {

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
    void aVersionCollectsTasksAndIsReleasedThenArchived() throws Exception {
        String owner = user("Rilascio");
        String project = project(owner, "Prodotto");
        String versions = "/api/users/" + owner + "/projects/" + project + "/versions";

        send("POST", versions, owner, Map.of("name", " "), 400);
        JsonNode created = send("POST", versions, owner, Map.of("name", "1.0", "description", "Prima uscita",
                "targetDate", "2031-06-30"), 201);
        String v1 = created.get("id").asText();
        assertEquals("PLANNED", created.get("status").asText());

        String done = task(owner, project, Map.of("title", "Pronto", "versionId", v1));
        String open = task(owner, project, Map.of("title", "Aperto"));
        send("PUT", tasks(owner, project) + "/" + open, owner, Map.of("versionId", v1), 200);
        send("PATCH", tasks(owner, project) + "/" + done + "/status", owner, Map.of("statusId", "ts-done"), 200);
        JsonNode listed = send("GET", versions, owner, null, 200).get(0);
        assertEquals(2, listed.get("taskCount").asInt());
        assertEquals(1, listed.get("doneCount").asInt());
        assertEquals(v1, send("GET", tasks(owner, project) + "/" + open, owner, null, 200).get("versionId").asText());
        // The task's history names the version.
        boolean recorded = false;
        for (JsonNode entry : send("GET", tasks(owner, project) + "/" + open + "/activity", owner, null, 200)) {
            JsonNode d = entry.path("details");
            if ("version".equals(d.path("field").asText()) && "1.0".equals(d.path("newValue").asText())) recorded = true;
        }
        assertTrue(recorded);

        send("POST", versions + "/" + v1 + "/archive", owner, null, 409);
        JsonNode released = send("POST", versions + "/" + v1 + "/release", owner, null, 200);
        assertEquals("RELEASED", released.get("status").asText());
        assertEquals(LocalDate.now().toString(), released.get("releasedOn").asText());
        send("POST", versions + "/" + v1 + "/release", owner, null, 409);
        send("DELETE", versions + "/" + v1, owner, null, 409);
        send("POST", versions + "/" + v1 + "/archive", owner, null, 200);
        // An archived version takes no new tasks; the ones it had keep it.
        send("POST", tasks(owner, project), owner, Map.of("title", "Tardi", "versionId", v1), 409);
        assertEquals(v1, send("GET", tasks(owner, project) + "/" + done, owner, null, 200).get("versionId").asText());

        // Deleting a planned version leaves its tasks without one; a version of another project is refused.
        String v2 = send("POST", versions, owner, Map.of("name", "1.1"), 201).get("id").asText();
        send("PUT", tasks(owner, project) + "/" + open, owner, Map.of("versionId", v2), 200);
        send("DELETE", versions + "/" + v2, owner, null, 204);
        assertTrue(send("GET", tasks(owner, project) + "/" + open, owner, null, 200).get("versionId").isNull());
        String other = project(owner, "Altro");
        String foreign = send("POST", "/api/users/" + owner + "/projects/" + other + "/versions", owner,
                Map.of("name", "X"), 201).get("id").asText();
        send("PUT", tasks(owner, project) + "/" + open, owner, Map.of("versionId", foreign), 400);
        send("PUT", tasks(owner, project) + "/" + open, owner, Map.of("versionId", ""), 200);

        // Viewers read versions and change nothing; outsiders see nothing.
        String viewer = user("Lettore");
        String outsider = user("Estraneo");
        member(owner, project, viewer, "VIEWER");
        String asViewer = "/api/users/" + viewer + "/projects/" + project + "/versions";
        assertEquals(1, send("GET", asViewer, viewer, null, 200).size());
        send("POST", asViewer, viewer, Map.of("name", "2.0"), 403);
        send("POST", asViewer + "/" + v1 + "/release", viewer, null, 403);
        send("GET", "/api/users/" + outsider + "/projects/" + project + "/versions", outsider, null, 403);

        // Deleting the project removes its versions, also where no foreign key does it (MariaDB).
        send("DELETE", "/api/users/" + owner + "/projects/" + other, owner, null, 204);
        assertTrue(context.getBean(com.lorenzodm.librepm.repository.ProjectVersionRepository.class)
                .findByProjectIdOrderByCreatedAtAsc(other).isEmpty());
    }

    @Test
    void theRoadmapShowsVersionsMilestonesAndIterationsOfReadableProjects() throws Exception {
        String owner = user("Pianifica");
        String alpha = project(owner, "Alfa");
        String beta = project(owner, "Beta");
        send("POST", "/api/users/" + owner + "/projects/" + alpha + "/versions", owner,
                Map.of("name", "Alfa 1", "targetDate", "2031-03-31"), 201);
        task(owner, beta, Map.of("title", "Collaudo", "type", "MILESTONE", "deadline", "2031-02-15"));
        String archivedId = task(owner, beta, Map.of("title", "Archiviata", "type", "MILESTONE", "deadline", "2031-02-16"));
        send("PATCH", tasks(owner, beta) + "/" + archivedId + "/archived?archived=true", owner, null, 200);
        send("POST", "/api/users/" + owner + "/projects/" + alpha + "/sprints", owner,
                Map.of("name", "Iterazione A", "startDate", "2031-01-05", "endDate", "2031-01-16"), 201);
        // A project of someone else stays out.
        String stranger = user("Altrui");
        String hidden = project(stranger, "Nascosto");
        task(stranger, hidden, Map.of("title", "Segreta", "type", "MILESTONE", "deadline", "2031-01-01"));

        JsonNode all = send("GET", "/api/users/" + owner + "/roadmap", owner, null, 200);
        List<String> order = new ArrayList<>();
        all.forEach(item -> order.add(item.get("kind").asText() + ":" + item.get("name").asText()));
        assertEquals(List.of("ITERATION:Iterazione A", "MILESTONE:Collaudo", "VERSION:Alfa 1"), order);
        assertEquals("Beta", all.get(1).get("projectName").asText());
        assertEquals("2031-02-15", all.get(1).get("start").asText());
        assertEquals("2031-01-16", all.get(0).get("end").asText());

        JsonNode onlyBeta = send("GET", "/api/users/" + owner + "/roadmap?projectId=" + beta, owner, null, 200);
        assertEquals(1, onlyBeta.size());
        send("GET", "/api/users/" + owner + "/roadmap?projectId=" + hidden, owner, null, 403);
        send("GET", "/api/users/" + owner + "/roadmap", stranger, null, 403);
    }

    @Test
    void aVersionIsChangedInFullByWhoWritesTheProject() throws Exception {
        String owner = user("Modifica");
        String project = project(owner, "Sportello");
        String versions = "/api/users/" + owner + "/projects/" + project + "/versions";
        String v = send("POST", versions, owner, Map.of("name", "1.0", "description", "Prima", "targetDate", "2031-06-30"), 201)
                .get("id").asText();

        // The release slips: name, date and description change together.
        JsonNode moved = send("PUT", versions + "/" + v, owner, Map.of("name", " 1.0 bis ", "description", "Rinviata",
                "targetDate", "2031-09-15"), 200);
        assertEquals("1.0 bis", moved.get("name").asText());
        assertEquals("2031-09-15", moved.get("targetDate").asText());
        assertEquals("Rinviata", moved.get("description").asText());
        // A missing date or description clears it; a blank name is refused.
        JsonNode cleared = send("PUT", versions + "/" + v, owner, Map.of("name", "1.0 bis"), 200);
        assertTrue(cleared.get("targetDate").isNull());
        assertTrue(cleared.get("description").isNull());
        send("PUT", versions + "/" + v, owner, Map.of("name", " "), 400);

        // Viewers and other projects change nothing.
        String viewer = user("Sola lettura");
        member(owner, project, viewer, "VIEWER");
        send("PUT", "/api/users/" + viewer + "/projects/" + project + "/versions/" + v, viewer, Map.of("name", "Abuso"), 403);
        String other = project(owner, "Altro sportello");
        send("PUT", "/api/users/" + owner + "/projects/" + other + "/versions/" + v, owner, Map.of("name", "Spostata"), 404);
        assertEquals("1.0 bis", send("GET", versions, owner, null, 200).get(0).get("name").asText());

        // A released version can still be corrected; an archived one no longer.
        send("POST", versions + "/" + v + "/release", owner, null, 200);
        assertEquals("1.0", send("PUT", versions + "/" + v, owner, Map.of("name", "1.0"), 200).get("name").asText());
        send("POST", versions + "/" + v + "/archive", owner, null, 200);
        send("PUT", versions + "/" + v, owner, Map.of("name", "1.0 finale"), 409);
    }

    @Test
    void aReminderOfAProjectNoLongerReadableIsSwitchedOffUnseen() throws Exception {
        String owner = user("Titolare");
        String former = user("Ex membro");
        String project = project(owner, "Riservato");
        member(owner, project, former, "EDITOR");
        String past = LocalDateTime.now().minusMinutes(5).withNano(0).toString();
        String hidden = task(owner, project, Map.of("title", "Dato riservato", "assignedToId", former,
                "reminderDate", past, "reminderEnabled", true));
        send("DELETE", "/api/users/" + owner + "/projects/" + project + "/members/" + former, owner, null, 204);

        assertEquals(0, send("POST", "/api/users/" + former + "/reminders/due", former, null, 200).size());
        assertFalse(send("GET", tasks(owner, project) + "/" + hidden, owner, null, 200).get("reminderEnabled").asBoolean());
        // The assignment notice sent while they were a member stays; no reminder joins it.
        for (JsonNode n : send("GET", "/api/notifications/unread", former, null, 200)) {
            assertFalse("DEADLINE_APPROACHING".equals(n.get("type").asText()));
        }
    }

    @Test
    void aDueReminderIsHandedOutOnceWithANotification() throws Exception {
        String owner = user("Ricorda");
        String project = project(owner, "Promemoria");
        String past = LocalDateTime.now().minusMinutes(5).withNano(0).toString();
        String future = LocalDateTime.now().plusDays(2).withNano(0).toString();
        String due = task(owner, project, Map.of("title", "Chiamare il fornitore", "reminderDate", past, "reminderEnabled", true));
        task(owner, project, Map.of("title", "Più avanti", "reminderDate", future, "reminderEnabled", true));
        String finished = task(owner, project, Map.of("title", "Già fatto", "reminderDate", past, "reminderEnabled", true));
        send("PATCH", tasks(owner, project) + "/" + finished + "/status", owner, Map.of("statusId", "ts-done"), 200);
        String someone = user("Altro");
        send("POST", "/api/users/" + owner + "/reminders/due", someone, null, 403);

        JsonNode fired = send("POST", "/api/users/" + owner + "/reminders/due", owner, null, 200);
        assertEquals(1, fired.size());
        assertEquals(due, fired.get(0).get("taskId").asText());
        assertEquals("Chiamare il fornitore", fired.get(0).get("title").asText());
        assertTrue(fired.get(0).get("inApp").asBoolean());
        assertTrue(fired.get(0).get("desktop").asBoolean());
        assertEquals(0, send("POST", "/api/users/" + owner + "/reminders/due", owner, null, 200).size());
        assertFalse(send("GET", tasks(owner, project) + "/" + due, owner, null, 200).get("reminderEnabled").asBoolean());
        boolean notified = false;
        for (JsonNode n : send("GET", "/api/notifications/unread", owner, null, 200)) {
            if ("DEADLINE_APPROACHING".equals(n.get("type").asText()) && n.get("message").asText().contains("Chiamare il fornitore")) {
                notified = true;
            }
        }
        assertTrue(notified);

        // With system notifications for deadlines turned off, the reminder still arrives, in the window only.
        send("PUT", "/api/users/" + owner + "/notification-preferences", owner,
                Map.of("eventType", "DEADLINE_APPROACHING", "channel", "DESKTOP", "enabled", false), 200);
        String later = task(owner, project, Map.of("title", "Firmare il verbale", "reminderDate", past, "reminderEnabled", true));
        JsonNode quiet = send("POST", "/api/users/" + owner + "/reminders/due", owner, null, 200);
        assertEquals(1, quiet.size());
        assertEquals(later, quiet.get(0).get("taskId").asText());
        assertTrue(quiet.get(0).get("inApp").asBoolean());
        assertFalse(quiet.get(0).get("desktop").asBoolean());
    }

    @Test
    void theCalendarFeedIsRevokedAndRegenerated() throws Exception {
        String owner = user("Calendario");
        String project = project(owner, "Feed");
        task(owner, project, Map.of("title", "Traguardo", "type", "MILESTONE", "deadline", "2031-05-04"));
        String archived = task(owner, project, Map.of("title", "Vecchio", "deadline", "2031-05-05",
                "assignedToId", owner));
        send("PATCH", tasks(owner, project) + "/" + archived + "/archived?archived=true", owner, null, 200);
        String tokenPath = "/api/users/" + owner + "/calendar/token";
        String token = send("GET", tokenPath, owner, null, 200).get("token").asText();
        String feed = text("/api/calendar/feed/" + token + ".ics", 200);
        assertTrue(feed.contains("SUMMARY:◆ Traguardo"), feed);
        assertFalse(feed.contains("Vecchio"), feed);

        JsonNode revoked = send("DELETE", tokenPath, owner, null, 200);
        assertTrue(revoked.get("revoked").asBoolean());
        assertTrue(revoked.get("token").isNull());
        text("/api/calendar/feed/" + token + ".ics", 404);
        // Reading the settings again does not turn the feed back on.
        assertTrue(send("GET", tokenPath, owner, null, 200).get("revoked").asBoolean());
        send("DELETE", tokenPath, user("Altro"), null, 403);

        JsonNode renewed = send("POST", tokenPath + "/regenerate", owner, null, 200);
        assertFalse(renewed.get("revoked").asBoolean());
        String fresh = renewed.get("token").asText();
        assertNotEquals(token, fresh);
        text("/api/calendar/feed/" + fresh + ".ics", 200);
    }

    @Test
    void versionsTravelInTheWorkspaceExport() throws Exception {
        String owner = user("Esporta");
        String project = project(owner, "Esportato");
        String versions = "/api/users/" + owner + "/projects/" + project + "/versions";
        String released = send("POST", versions, owner, Map.of("name", "1.0", "targetDate", "2031-01-31"), 201).get("id").asText();
        task(owner, project, Map.of("title", "Nella 1.0", "versionId", released));
        send("POST", versions + "/" + released + "/release", owner, null, 200);
        send("POST", versions, owner, Map.of("name", "2.0"), 201);

        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        send("POST", "/api/users/" + owner + "/workspace/import", owner, exported, 200);
        JsonNode projects = send("GET", "/api/users/" + owner + "/projects", owner, null, 200);
        JsonNode list = projects.has("content") ? projects.get("content") : projects;
        String copy = null;
        for (JsonNode p : list) if (!p.get("id").asText().equals(project)) copy = p.get("id").asText();
        assertNotNull(copy);
        Map<String, JsonNode> byName = new HashMap<>();
        send("GET", "/api/users/" + owner + "/projects/" + copy + "/versions", owner, null, 200)
                .forEach(v -> byName.put(v.get("name").asText(), v));
        assertEquals("RELEASED", byName.get("1.0").get("status").asText());
        assertEquals(LocalDate.now().toString(), byName.get("1.0").get("releasedOn").asText());
        assertEquals(1, byName.get("1.0").get("taskCount").asInt());
        assertEquals("PLANNED", byName.get("2.0").get("status").asText());
    }

    private void member(String owner, String project, String user, String role) throws Exception {
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner,
                Map.of("userId", user, "role", role), 200);
    }

    private String task(String owner, String project, Map<String, Object> body) throws Exception {
        return send("POST", tasks(owner, project), owner, body, 201).get("id").asText();
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "plan-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
    }

    private static String tasks(String owner, String project) {
        return "/api/users/" + owner + "/projects/" + project + "/tasks";
    }

    private String text(String path, int expected) throws Exception {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), path + ": " + response.body());
        return response.body();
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

package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.service.MeetingService;
import com.lorenzodm.librepm.service.WikiService;
import com.lorenzodm.librepm.service.localapi.LocalApiScope;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The areas of a project on the local API: meetings, wiki, documents, iterations and versions, logged time and grant
 * deadlines. Each has its own scopes, keeps the profile's permissions and never names another person.
 * {@link LocalApiAreasMariaDbE2ETest} runs the same scenarios on MariaDB.
 */
class LocalApiAreasE2ETest {

    private static final List<String> AREAS = List.of("/meetings", "/wiki", "/documents", "/iterations", "/versions", "/time", "/grant-deadlines");

    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    final HttpClient http = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

    String owner;
    String project;
    String everything;

    @BeforeAll
    static void start() throws Exception {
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
    static void stop() throws Exception {
        if (context != null) context.close();
    }

    @BeforeEach
    void aProjectAndATokenWithEveryScope() throws Exception {
        owner = user("Owner Person");
        send("PUT", "/api/local-api", owner, Map.of("enabled", true, "acknowledged", true), 200);
        project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Winter course"), 201).get("id").asText();
        everything = token(owner, Arrays.stream(LocalApiScope.values()).map(LocalApiScope::id).toArray(String[]::new));
    }

    @Test
    void eachAreaNeedsItsOwnScope() throws Exception {
        Map<String, String> scopes = Map.of("/meetings", "meetings:read", "/wiki", "wiki:read", "/documents", "documents:read",
                "/iterations", "iterations:read", "/versions", "iterations:read", "/time", "time:read", "/grant-deadlines", "grants:read");
        assertEquals(new HashSet<>(AREAS), scopes.keySet());
        for (String scope : new TreeSet<>(scopes.values())) {
            String token = token(owner, scope);
            for (String area : AREAS) {
                HttpResponse<String> response = local("GET", "/projects/" + project + area, token, null);
                assertEquals(scopes.get(area).equals(scope) ? 200 : 403, response.statusCode(), scope + " on " + area + ": " + response.body());
            }
        }
        // Reading a page or a meeting never allows changing it.
        String readers = token(owner, "meetings:read", "wiki:read", "projects:read", "workitems:read", "workitems:write");
        String meeting = meeting("Kick-off", "2027-03-01T10:00", "2027-03-01T11:00");
        String page = page("Rules", "First");
        assertEquals(403, local("POST", "/projects/" + project + "/meetings/" + meeting + "/actions", readers, Map.of("title", "No")).statusCode());
        assertEquals(403, local("PATCH", "/projects/" + project + "/wiki/" + page, readers, Map.of("content", "No", "baseRevision", 1)).statusCode());
        assertTrue(ok("GET", "/projects/" + project + "/meetings/" + meeting, readers, null, 200).get("actions").isEmpty());
        assertEquals("First", ok("GET", "/projects/" + project + "/wiki/" + page, readers, null, 200).get("content").asText());
    }

    @Test
    void theProfilesPermissionsHoldOnEveryArea() throws Exception {
        String outsider = user("Outsider Person");
        String theirs = token(outsider, Arrays.stream(LocalApiScope.values()).map(LocalApiScope::id).toArray(String[]::new));
        String meeting = meeting("Kick-off", "2027-03-01T10:00", "2027-03-01T11:00");
        String page = page("Rules", "First");
        for (String area : AREAS) assertRefused(local("GET", "/projects/" + project + area, theirs, null), area);
        assertRefused(local("GET", "/projects/" + project + "/meetings/" + meeting, theirs, null), "a meeting");
        assertRefused(local("GET", "/projects/" + project + "/wiki/" + page, theirs, null), "a page");

        // A viewer reads but changes nothing, whatever the token allows.
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", outsider, "role", "VIEWER"), 200);
        assertEquals(200, local("GET", "/projects/" + project + "/meetings", theirs, null).statusCode());
        assertEquals(200, local("GET", "/projects/" + project + "/wiki", theirs, null).statusCode());
        assertRefused(local("POST", "/projects/" + project + "/meetings/" + meeting + "/actions", theirs, Map.of("title", "No")), "an action");
        assertRefused(local("PATCH", "/projects/" + project + "/wiki/" + page, theirs, Map.of("content", "No", "baseRevision", 1)), "a change");
        assertEquals("First", ok("GET", "/projects/" + project + "/wiki/" + page, everything, null, 200).get("content").asText());

        // A page or a meeting is found only in its own project.
        String other = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Other"), 201).get("id").asText();
        assertEquals(404, local("GET", "/projects/" + other + "/meetings/" + meeting, everything, null).statusCode());
        assertEquals(404, local("GET", "/projects/" + other + "/wiki/" + page, everything, null).statusCode());
        assertEquals(404, local("PATCH", "/projects/" + other + "/wiki/" + page, everything, Map.of("content", "No", "baseRevision", 1)).statusCode());
    }

    @Test
    void aMeetingIsReadWithItsAgendaMinutesDecisionsAndActions() throws Exception {
        String colleague = member("Colleague Person");
        String later = meeting("Review", "2027-04-10T15:00", "2027-04-10T16:00");
        String first = meeting("Kick-off", "2027-03-01T10:00", "2027-03-01T11:30");
        String inApp = "/api/projects/" + project + "/meetings/" + first;
        String section = send("POST", inApp + "/sections", owner, Map.of("title", "Opening"), 200).get("sections").get(0).get("id").asText();
        send("POST", inApp + "/items", owner, Map.of("sectionId", section, "title", "Welcome", "durationMinutes", 5), 200);
        send("POST", inApp + "/items", owner, Map.of("sectionId", section, "title", "Goals", "presenter", "Colleague Person"), 200);
        send("POST", inApp + "/participants", owner, Map.of("userId", colleague), 200);
        send("POST", inApp + "/decisions", owner, Map.of("title", "Budget", "decision", "Move it to training", "rationale", "More people"), 200);
        send("PUT", inApp, owner, Map.of("minutes", "Goals agreed"), 200);

        assertEquals(List.of("Kick-off"), titles(ok("GET", "/projects/" + project + "/meetings?to=2027-03-31", everything, null, 200)));
        assertEquals(List.of("Review"), titles(ok("GET", "/projects/" + project + "/meetings?from=2027-03-02&to=2027-04-10", everything, null, 200)));
        assertEquals(Set.of(first, later), ids(ok("GET", "/projects/" + project + "/meetings", everything, null, 200)));
        assertEquals(400, local("GET", "/projects/" + project + "/meetings?from=soon", everything, null).statusCode());

        // The action becomes a task of the project, as when a person adds it.
        JsonNode action = ok("POST", "/projects/" + project + "/meetings/" + first + "/actions", everything,
                Map.of("title", "Prepare the calendar", "deadline", "2027-03-15"), 201);
        assertEquals("2027-03-15", action.get("deadline").asText());
        assertFalse(action.get("done").asBoolean());
        assertEquals("Prepare the calendar", ok("GET", "/workitems/" + action.get("taskId").asText(), everything, null, 200).get("title").asText());

        JsonNode detail = ok("GET", "/projects/" + project + "/meetings/" + first, everything, null, 200);
        assertEquals("2027-03-01T10:00:00", detail.get("startsAt").asText());
        assertEquals("Goals agreed", detail.get("minutes").asText());
        assertEquals(List.of("Welcome", "Goals"), titles(detail.at("/agenda/0/items")));
        assertEquals(5, detail.at("/agenda/0/items/0/durationMinutes").asInt());
        assertEquals("Move it to training", detail.at("/decisions/0/decision").asText());
        assertEquals(action, detail.at("/actions/0"));
        assertTrue(detail.get("participants").asInt() >= 1);
        assertNamesNobody(detail);

        // Who does the action is chosen in LibrePM.
        HttpResponse<String> refused = local("POST", "/projects/" + project + "/meetings/" + first + "/actions", everything,
                Map.of("title", "For someone", "assigneeId", colleague));
        assertEquals(400, refused.statusCode());
        assertTrue(refused.body().contains("assigneeId"), refused.body());
        assertEquals(400, local("POST", "/projects/" + project + "/meetings/" + first + "/actions", everything, Map.of()).statusCode());
        assertEquals(400, local("POST", "/projects/" + project + "/meetings/" + first + "/actions", everything,
                Map.of("title", "x".repeat(MeetingService.MAX_ACTION_TITLE + 1))).statusCode());
        assertEquals(1, ok("GET", "/projects/" + project + "/meetings/" + first, everything, null, 200).get("actions").size());
    }

    @Test
    void aWikiPageGetsANewVersionAndTheEarlierOnesStay() throws Exception {
        String page = page("Rules", "# Rules\n\nFirst");
        JsonNode listed = ok("GET", "/projects/" + project + "/wiki", everything, null, 200).get(0);
        assertEquals("Rules", listed.get("title").asText());
        assertFalse(listed.has("content"));

        String path = "/projects/" + project + "/wiki/" + page;
        int before = ok("GET", path, everything, null, 200).get("revision").asInt();
        JsonNode changed = ok("PATCH", path, everything, Map.of("content", "# Rules\n\nSecond", "baseRevision", before), 200);
        assertEquals(before + 1, changed.get("revision").asInt());
        assertEquals("Rules", changed.get("title").asText());
        assertNamesNobody(changed);

        // A change that starts from an older version is refused, and nothing is lost.
        assertEquals(409, local("PATCH", path, everything, Map.of("content", "Third", "baseRevision", before)).statusCode());
        assertEquals("# Rules\n\nSecond", ok("GET", path, everything, null, 200).get("content").asText());
        JsonNode versions = send("GET", "/api/projects/" + project + "/wiki/" + page + "/revisions", owner, null, 200);
        assertEquals(2, versions.size());

        // Only the text changes: pages are moved in LibrePM.
        assertEquals(400, local("PATCH", path, everything, Map.of("baseRevision", before + 1)).statusCode());
        assertEquals(400, local("PATCH", path, everything, Map.of("content", "No base")).statusCode());
        assertEquals(400, local("PATCH", path, everything, Map.of("title", "Moved", "parentId", page, "baseRevision", before + 1)).statusCode());
        assertEquals(before + 1, ok("GET", path, everything, null, 200).get("revision").asInt());
    }

    @Test
    void whoFollowsAPageOrIsNamedInItHearsOfAnAssistantsChange() throws Exception {
        String colleague = member("Colleague Person");
        String page = page("Rules", "First");
        send("PUT", "/api/projects/" + project + "/watchers/WIKI_PAGE/" + page, colleague, null, 200);
        String username = StreamSupport.stream(send("GET", "/api/projects/" + project + "/mentionable", owner, null, 200).spliterator(), false)
                .filter(p -> p.get("id").asText().equals(colleague)).findFirst().orElseThrow().get("username").asText();
        ok("PATCH", "/projects/" + project + "/wiki/" + page, everything, Map.of("content", "Reviewed by @" + username, "baseRevision", 1), 200);
        for (String kind : List.of("WATCHED", "MENTION")) {
            JsonNode notices = send("GET", "/api/notifications?types=" + kind, colleague, null, 200).get("items");
            assertEquals(1, notices.size(), kind);
            assertEquals(page, notices.get(0).get("referenceId").asText());
        }
    }

    @Test
    void aClosedIterationKeepsTheFiguresOfItsClose() throws Exception {
        String inApp = "/api/users/" + owner + "/projects/" + project;
        String iteration = send("POST", inApp + "/sprints", owner, Map.of("name", "March"), 201).get("id").asText();
        List<String> tasks = new ArrayList<>();
        for (int effort : List.of(60, 90)) {
            tasks.add(send("POST", inApp + "/tasks", owner, Map.of("title", "Task " + effort, "estimatedEffort", effort, "sprintId", iteration), 201).get("id").asText());
        }
        send("POST", inApp + "/sprints/" + iteration + "/start", owner, null, 200);
        send("PATCH", inApp + "/tasks/" + tasks.get(0) + "/status", owner, Map.of("statusId", "ts-done"), 200);
        send("POST", inApp + "/sprints/" + iteration + "/close", owner, null, 200);

        // The unfinished task is back in the backlog, and still counts as planned for this iteration.
        JsonNode closed = ok("GET", "/projects/" + project + "/iterations", everything, null, 200).get(0);
        assertEquals("CLOSED", closed.get("status").asText());
        assertEquals(List.of(2, 1, 150, 60), List.of(closed.get("tasks").asInt(), closed.get("doneTasks").asInt(),
                closed.get("estimatedMinutes").asInt(), closed.get("doneMinutes").asInt()));
    }

    @Test
    void aModuleTurnedOffStaysClosedToTheAssistant() throws Exception {
        assertEquals(200, local("GET", "/projects/" + project + "/grant-deadlines", everything, null).statusCode());
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("grants", false), 200);
        for (String area : AREAS) {
            assertEquals(area.equals("/grant-deadlines") ? 403 : 200, local("GET", "/projects/" + project + area, everything, null).statusCode(), area);
        }
    }

    @Test
    void documentsIterationsVersionsAndGrantDeadlinesAreListed() throws Exception {
        String colleague = member("Colleague Person");
        send("POST", "/api/projects/" + project + "/documents", owner, Map.of("title", "Safety plan", "docType", "PLAN", "status", "IN_REVIEW",
                "versionLabel", "1.2", "dueDate", "2027-05-31", "ownerId", colleague), 200);
        JsonNode document = ok("GET", "/projects/" + project + "/documents", everything, null, 200).get(0);
        assertEquals("Safety plan", document.get("title").asText());
        assertEquals(List.of("PLAN", "IN_REVIEW", "1.2", "2027-05-31"), List.of(document.get("type").asText(), document.get("status").asText(),
                document.get("versionLabel").asText(), document.get("dueDate").asText()));
        assertNamesNobody(document);

        String iteration = send("POST", "/api/users/" + owner + "/projects/" + project + "/sprints", owner, Map.of("name", "March",
                "goal", "First delivery", "startDate", "2027-03-01", "endDate", "2027-03-31"), 201).get("id").asText();
        send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Calendar", "estimatedEffort", 120, "sprintId", iteration), 201);
        JsonNode listed = ok("GET", "/projects/" + project + "/iterations", everything, null, 200).get(0);
        assertEquals("March", listed.get("name").asText());
        assertEquals("PLANNED", listed.get("status").asText());
        assertEquals(List.of(1, 0, 120), List.of(listed.get("tasks").asInt(), listed.get("doneTasks").asInt(), listed.get("estimatedMinutes").asInt()));

        send("POST", versionsInApp(), owner, Map.of("name", "1.0", "targetDate", "2027-06-30"), 201);
        JsonNode version = ok("GET", "/projects/" + project + "/versions", everything, null, 200).get(0);
        assertEquals(List.of("1.0", "2027-06-30"), List.of(version.get("name").asText(), version.get("targetDate").asText()));

        String grants = "/api/projects/" + project + "/grants";
        send("POST", grants + "/obligations", owner, Map.of("title", "Audit", "deadline", "2027-09-30", "responsibleUserId", colleague), 200);
        send("POST", grants + "/obligations", owner, Map.of("title", "Some day"), 200);
        send("POST", grants + "/calls", owner, Map.of("title", "Youth call", "deadline", "2027-02-28", "status", "PREPARING"), 200);
        send("POST", grants + "/reporting-periods", owner, Map.of("name", "First quarter", "periodStart", "2027-01-01",
                "periodEnd", "2027-03-31", "dueDate", "2027-04-30"), 200);
        JsonNode deadlines = ok("GET", "/projects/" + project + "/grant-deadlines", everything, null, 200);
        assertEquals(List.of("CALL Youth call 2027-02-28 PREPARING", "REPORT First quarter 2027-04-30 UPCOMING", "OBLIGATION Audit 2027-09-30 PENDING"),
                StreamSupport.stream(deadlines.spliterator(), false).map(d -> String.join(" ", d.get("kind").asText(), d.get("title").asText(),
                        d.get("date").asText(), d.get("status").asText())).toList());
        assertNamesNobody(deadlines);
    }

    @Test
    void loggedTimeIsTotalledForEveryoneAndDetailedOnlyForTheTokensProfile() throws Exception {
        String colleague = member("Colleague Person");
        String calendar = task("Calendar");
        String rooms = task("Rooms");
        log(owner, calendar, "2027-03-01", 60, "First draft");
        log(owner, rooms, "2027-04-01", 30, "Calls");
        log(colleague, calendar, "2027-03-02", 90, "Private note of a colleague");

        JsonNode time = ok("GET", "/projects/" + project + "/time", everything, null, 200);
        assertEquals(List.of(180, 90), List.of(time.get("totalMinutes").asInt(), time.get("myMinutes").asInt()));
        assertEquals(List.of("Calendar", "Rooms"), titles(time.get("tasks")));
        assertEquals(150, time.at("/tasks/0/minutes").asInt());
        assertEquals(2, time.get("myEntries").size());
        assertFalse(time.toString().contains("Private note"), time.toString());
        assertNamesNobody(time);

        JsonNode march = ok("GET", "/projects/" + project + "/time?from=2027-03-01&to=2027-03-31", everything, null, 200);
        assertEquals(List.of(150, 60), List.of(march.get("totalMinutes").asInt(), march.get("myMinutes").asInt()));
        assertEquals("First draft", march.at("/myEntries/0/description").asText());
    }

    @Test
    void theAreasHaveAnOpenApiDocumentWithEveryRouteAndAnswer() throws Exception {
        JsonNode doc = ok("GET", "/openapi-areas.json", token(owner, "projects:read"), null, 200);
        assertEquals("3.0.3", doc.get("openapi").asText());
        Set<String> expected = new TreeSet<>(List.of("/openapi-areas.json", "/projects/{projectId}/meetings/{meetingId}",
                "/projects/{projectId}/meetings/{meetingId}/actions", "/projects/{projectId}/wiki/{pageId}"));
        AREAS.forEach(area -> expected.add("/projects/{projectId}" + area));
        Set<String> paths = new TreeSet<>();
        doc.get("paths").fieldNames().forEachRemaining(paths::add);
        assertEquals(expected, paths);

        doc.get("paths").forEach(path -> path.fields().forEachRemaining(op -> {
            List<String> scopes = new ArrayList<>();
            op.getValue().get("x-librepm-scopes").forEach(s -> scopes.add(s.asText()));
            assertEquals(!op.getKey().equals("get"), scopes.stream().anyMatch(s -> s.endsWith(":write")), op.toString());
            assertTrue(op.getValue().at("/responses/" + (op.getKey().equals("post") ? "201" : "200")).isObject(), op.toString());
        }));
        // Every reference leads to a schema of the document, and no schema is left over.
        Set<String> used = new TreeSet<>();
        doc.findValuesAsText("$ref").forEach(ref -> used.add(ref.substring("#/components/schemas/".length())));
        Set<String> schemas = new TreeSet<>();
        doc.at("/components/schemas").fieldNames().forEachRemaining(schemas::add);
        assertEquals(schemas, used);

        JsonNode meeting = doc.at("/components/schemas/MeetingDetail/properties");
        assertEquals("#/components/schemas/AgendaSection", meeting.at("/agenda/items/$ref").asText());
        assertEquals("array", meeting.at("/agenda/type").asText());
        assertTrue(meeting.at("/minutes/nullable").asBoolean());
        assertFalse(meeting.get("title").has("nullable"));
        assertEquals("date", doc.at("/components/schemas/Iteration/properties/startDate/format").asText());
        assertTrue(doc.at("/components/schemas/Version/properties/targetDate/nullable").asBoolean());
        assertEquals(3, doc.at("/components/schemas/GrantDeadline/properties/kind/enum").size());
        assertEquals(MeetingService.MAX_ACTION_TITLE, doc.at("/components/schemas/MeetingActionCreate/properties/title/maxLength").asInt());
        assertEquals(WikiService.MAX_CONTENT, doc.at("/components/schemas/WikiPageChange/properties/content/maxLength").asInt());
        assertEquals("#/components/schemas/WikiPageChange", doc.at("/paths/~1projects~1{projectId}~1wiki~1{pageId}/patch/requestBody/content/application~1json/schema/$ref").asText());
    }

    private void assertNamesNobody(JsonNode answer) {
        String text = answer.toString();
        assertFalse(text.contains("Colleague Person") || text.contains("Owner Person") || text.contains(owner), text);
    }

    private static void assertRefused(HttpResponse<String> response, String what) {
        assertTrue(response.statusCode() == 403 || response.statusCode() == 404, what + ": " + response.statusCode() + " " + response.body());
    }

    private static List<String> titles(JsonNode array) {
        return StreamSupport.stream(array.spliterator(), false).map(n -> n.get("title").asText()).toList();
    }

    private static Set<String> ids(JsonNode array) {
        Set<String> out = new HashSet<>();
        array.forEach(n -> out.add(n.get("id").asText()));
        return out;
    }

    private String versionsInApp() {
        return "/api/users/" + owner + "/projects/" + project + "/versions";
    }

    private String meeting(String title, String startsAt, String endsAt) throws Exception {
        return send("POST", "/api/projects/" + project + "/meetings", owner, Map.of("title", title, "startsAt", startsAt, "endsAt", endsAt), 200)
                .get("id").asText();
    }

    private String page(String title, String content) throws Exception {
        return send("POST", "/api/projects/" + project + "/wiki", owner, Map.of("title", title, "content", content), 200).get("id").asText();
    }

    private String task(String title) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", title), 201).get("id").asText();
    }

    private void log(String actor, String task, String day, int minutes, String description) throws Exception {
        send("POST", "/api/time-entries", actor, Map.of("taskId", task, "entryDate", day, "durationMinutes", minutes, "description", description), 201);
    }

    private String member(String name) throws Exception {
        String member = user(name);
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", member, "role", "EDITOR"), 200);
        return member;
    }

    private String user(String name) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "areas-" + UUID.randomUUID(), "displayName", name, "password", "password123"), 201)
                .get("id").asText();
    }

    private String token(String actor, String... scopes) throws Exception {
        return send("POST", "/api/local-api/tokens", actor, Map.of("name", "Test " + UUID.randomUUID(), "scopes", scopes, "expiresInDays", 7), 201)
                .get("secret").asText();
    }

    private HttpResponse<String> local(String method, String path, String token, Object body) throws Exception {
        return call(method, "/api/local/v1" + path, "Authorization", "Bearer " + token, body);
    }

    private JsonNode ok(String method, String path, String token, Object body, int expected) throws Exception {
        return answer(method, path, local(method, path, token, body), expected);
    }

    private JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        return answer(method, path, call(method, path, "X-User-Id", actor, body), expected);
    }

    private JsonNode answer(String method, String path, HttpResponse<String> response, int expected) throws Exception {
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return json.readTree(response.body());
    }

    private HttpResponse<String> call(String method, String path, String header, String value, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path)).method(method, body == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (value != null) request.header(header, value);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}

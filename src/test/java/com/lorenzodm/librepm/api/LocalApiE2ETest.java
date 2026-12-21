package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.core.entity.PersonalAccessToken;
import com.lorenzodm.librepm.repository.PersonalAccessTokenRepository;
import com.lorenzodm.librepm.util.Digests;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The local API for other programs on this computer: off until a profile turns it on with the warning accepted,
 * personal tokens shown once and kept as a hash, scopes on every route (a read token never writes), the profile's
 * permissions on each project, expiry, revocation and the requests per minute of a token.
 * {@link LocalApiMariaDbE2ETest} runs the same scenarios on MariaDB.
 */
class LocalApiE2ETest {

    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    final HttpClient http = HttpClient.newHttpClient();
    final ObjectMapper json = new ObjectMapper();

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

    @Test
    void theApiIsOffByDefaultAndTurnsOnOnlyWithTheWarningAccepted() throws Exception {
        String owner = user("Owner");
        send("PUT", "/api/local-api", owner, Map.of("enabled", false), 200);
        String token = token(owner, List.of("projects:read"), 30);

        JsonNode status = send("GET", "/api/local-api", owner, null, 200);
        assertFalse(status.get("enabled").asBoolean());
        assertTrue(status.get("baseUrl").asText().matches("^http://127\\.0\\.0\\.1:\\d+/api/local/v1$"));
        HttpResponse<String> off = local("GET", "/me", token, null);
        assertEquals(404, off.statusCode());
        assertEquals("LOCAL_API_OFF", json.readTree(off.body()).get("error").asText());

        // On only with the warning accepted.
        send("PUT", "/api/local-api", owner, Map.of("enabled", true), 400);
        assertFalse(send("GET", "/api/local-api", owner, null, 200).get("enabled").asBoolean());
        JsonNode on = send("PUT", "/api/local-api", owner, Map.of("enabled", true, "acknowledged", true), 200);
        assertTrue(on.get("enabled").asBoolean());
        assertEquals("Owner", on.get("enabledByName").asText());
        assertFalse(on.get("enabledAt").isNull());

        JsonNode me = json.readTree(local("GET", "/me", token, null).body());
        assertEquals(owner, me.get("profileId").asText());
        assertEquals("Owner", me.get("displayName").asText());
        assertEquals(List.of("projects:read"), strings(me.get("scopes")));

        send("PUT", "/api/local-api", owner, Map.of("enabled", false), 200);
        assertEquals(404, local("GET", "/me", token, null).statusCode());
    }

    @Test
    void aReadTokenReadsWhatItsProfileReadsAndNeverWrites() throws Exception {
        String owner = user("Owner");
        String stranger = user("Stranger");
        turnOn(owner);
        String project = project(owner, "Spring fair");
        String hidden = project(stranger, "Private plan");
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Book the hall", "deadline", LocalDate.now().plusDays(7).toString()), 201).get("id").asText();
        String hiddenTask = send("POST", "/api/users/" + stranger + "/projects/" + hidden + "/tasks", stranger,
                Map.of("title", "Secret"), 201).get("id").asText();
        String reader = token(owner, List.of("projects:read", "workitems:read"), 7);

        // The profile header is not a way in, and neither is a token of another kind.
        HttpResponse<String> header = call("GET", "/api/local/v1/projects", owner, null, null);
        assertEquals(401, header.statusCode());
        assertEquals("Bearer", header.headers().firstValue("WWW-Authenticate").orElse(null));
        assertEquals(401, local("GET", "/projects", "lpm_not-a-token", null).statusCode());

        JsonNode projects = localOk("GET", "/projects", reader, null, 200);
        assertEquals(List.of(project), ids(projects));
        assertTrue(projects.get(0).get("code").asText().matches("^LPM-\\d{4}-\\d{3}$"));
        assertEquals("Spring fair", localOk("GET", "/projects/" + project, reader, null, 200).get("name").asText());
        assertEquals(403, local("GET", "/projects/" + hidden, reader, null).statusCode());

        JsonNode items = localOk("GET", "/projects/" + project + "/workitems", reader, null, 200);
        assertEquals(List.of(task), ids(items));
        JsonNode item = items.get(0);
        assertEquals("Book the hall", item.get("title").asText());
        assertEquals(LocalDate.now().plusDays(7).toString(), item.get("deadline").asText());
        assertTrue(item.get("code").asText().matches("^LPM-\\d{4}-\\d{3}/\\d+$"));
        assertFalse(item.has("assignedToId"), "the API does not hand out who works on what");
        assertEquals(task, localOk("GET", "/workitems/" + task, reader, null, 200).get("id").asText());
        assertEquals(403, local("GET", "/workitems/" + hiddenTask, reader, null).statusCode());
        assertEquals(403, local("GET", "/projects/" + hidden + "/workitems", reader, null).statusCode());

        // A read token never writes: both changes are refused and the task is as it was.
        assertEquals(403, local("POST", "/projects/" + project + "/workitems", reader, Map.of("title", "Injected")).statusCode());
        assertEquals(403, local("PATCH", "/workitems/" + task, reader, Map.of("title", "Changed")).statusCode());
        assertEquals(List.of(task), ids(localOk("GET", "/projects/" + project + "/workitems", reader, null, 200)));
        assertEquals("Book the hall", localOk("GET", "/workitems/" + task, reader, null, 200).get("title").asText());
        // Nor reads what its scopes leave out.
        assertEquals(403, local("GET", "/projects/" + project + "/metrics", reader, null).statusCode());
    }

    @Test
    void aWriteTokenChangesWorkItemsWithinTheProfilesPermissions() throws Exception {
        String owner = user("Owner");
        String viewer = user("Viewer");
        turnOn(owner);
        String project = project(owner, "Autumn market");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        String writer = token(owner, List.of("workitems:read", "workitems:write"), 90);

        JsonNode options = localOk("GET", "/workitem-options", writer, null, 200);
        assertTrue(strings(options.get("types")).contains("MILESTONE"));
        JsonNode done = null;
        for (JsonNode s : options.get("statuses")) if (s.get("done").asBoolean()) done = s;
        assertNotNull(done, "a status that completes the work item");

        HttpResponse<String> created = local("POST", "/projects/" + project + "/workitems", writer,
                Map.of("title", "Order stalls", "deadline", LocalDate.now().plusDays(3).toString(), "type", "TASK"));
        assertEquals(201, created.statusCode(), created.body());
        JsonNode item = json.readTree(created.body());
        String id = item.get("id").asText();
        assertEquals("/api/local/v1/workitems/" + id, created.headers().firstValue("Location").orElse(null));
        assertEquals("Order stalls", item.get("title").asText());

        JsonNode changed = localOk("PATCH", "/workitems/" + id, writer,
                Map.of("title", "Order twelve stalls", "statusId", done.get("id").asText(), "progress", 100), 200);
        assertEquals("Order twelve stalls", changed.get("title").asText());
        assertTrue(changed.get("done").asBoolean());
        assertEquals(100, changed.get("progress").asInt());
        // The app sees the change.
        assertEquals("Order twelve stalls", send("GET", "/api/users/" + owner + "/projects/" + project + "/tasks/" + id, owner, null, 200)
                .get("title").asText());

        // Only the fields of the API, with the rules of the app.
        HttpResponse<String> unknown = local("PATCH", "/workitems/" + id, writer, Map.of("assignedToId", viewer));
        assertEquals(400, unknown.statusCode());
        assertTrue(json.readTree(unknown.body()).get("message").asText().contains("assignedToId"));
        assertEquals(400, local("POST", "/projects/" + project + "/workitems", writer, Map.of("title", "")).statusCode());
        assertEquals(400, local("POST", "/projects/" + project + "/workitems", writer, Map.of("title", "x".repeat(501))).statusCode());
        assertEquals(400, local("PATCH", "/workitems/" + id, writer, Map.of("deadline", "next week")).statusCode());

        // A write token does not lift the permissions of its profile: a viewer still cannot change tasks.
        String viewerWriter = token(viewer, List.of("workitems:read", "workitems:write"), 7);
        assertEquals(200, local("GET", "/workitems/" + id, viewerWriter, null).statusCode());
        assertEquals(403, local("PATCH", "/workitems/" + id, viewerWriter, Map.of("title", "Viewer was here")).statusCode());
        assertEquals(403, local("POST", "/projects/" + project + "/workitems", viewerWriter, Map.of("title", "Viewer task")).statusCode());
        assertEquals("Order twelve stalls", localOk("GET", "/workitems/" + id, writer, null, 200).get("title").asText());
    }

    @Test
    void aReportTokenReadsMetricsAndReportsWithTheirOwnPermissions() throws Exception {
        String owner = user("Owner");
        String viewer = user("Viewer");
        turnOn(owner);
        String project = project(owner, "Winter course");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        String reports = token(owner, List.of("reports:read"), 30);

        JsonNode metrics = localOk("GET", "/projects/" + project + "/metrics", reports, null, 200);
        assertTrue(metrics.isArray() && metrics.size() > 0);
        HttpResponse<String> budget = local("GET", "/projects/" + project + "/reports/budget?format=csv", reports, null);
        assertEquals(200, budget.statusCode(), budget.body());
        assertTrue(budget.headers().firstValue("Content-Type").orElse("").startsWith("text/csv"));
        assertEquals(404, local("GET", "/projects/" + project + "/reports/payroll", reports, null).statusCode());
        assertEquals(403, local("GET", "/projects/" + project + "/workitems", reports, null).statusCode());

        // The budget report needs the budget permission of the profile, as in the app: with its finance module off,
        // the viewer reads the metrics but not the budget.
        send("PUT", "/api/users/" + viewer + "/modules", viewer, Map.of("finance", false), 200);
        String viewerReports = token(viewer, List.of("reports:read"), 30);
        assertEquals(200, local("GET", "/projects/" + project + "/metrics", viewerReports, null).statusCode());
        assertEquals(403, local("GET", "/projects/" + project + "/reports/budget?format=csv", viewerReports, null).statusCode());
    }

    @Test
    void tokensAreShownOnceKeptAsAHashAndEndWithExpiryRevocationAndTheProfile() throws Exception {
        String owner = user("Owner");
        String other = user("Other");
        turnOn(owner);
        JsonNode created = send("POST", "/api/local-api/tokens", owner,
                Map.of("name", "Calendar sync", "scopes", List.of("projects:read"), "expiresInDays", 30), 201);
        String secret = created.get("secret").asText();
        assertTrue(secret.matches("^lpm_[A-Za-z0-9_-]{43}$"), secret);
        assertEquals(secret.substring(secret.length() - 4), created.get("hint").asText());
        String id = created.get("id").asText();

        JsonNode listed = send("GET", "/api/local-api", owner, null, 200).get("tokens");
        assertEquals(1, listed.size());
        assertFalse(listed.get(0).has("secret"));
        assertFalse(listed.toString().contains(secret));
        assertTrue(send("GET", "/api/local-api", other, null, 200).get("tokens").isEmpty());
        PersonalAccessTokenRepository stored = context.getBean(PersonalAccessTokenRepository.class);
        PersonalAccessToken row = stored.findById(id).orElseThrow();
        assertEquals(Digests.sha256Hex(secret), row.getTokenHash());
        assertNotEquals(secret, row.getTokenHash());

        assertEquals(200, local("GET", "/me", secret, null).statusCode());
        assertNotNull(stored.findById(id).orElseThrow().getLastUsedAt());

        // The choices of Settings, and nothing else.
        send("POST", "/api/local-api/tokens", owner, Map.of("name", "Forever", "scopes", List.of("projects:read"), "expiresInDays", 10000), 400);
        send("POST", "/api/local-api/tokens", owner, Map.of("name", "Admin", "scopes", List.of("admin:all"), "expiresInDays", 7), 400);
        send("POST", "/api/local-api/tokens", owner, Map.of("name", "Nothing", "scopes", List.of(), "expiresInDays", 7), 400);
        send("POST", "/api/local-api/tokens", owner, Map.of("name", " ", "scopes", List.of("projects:read"), "expiresInDays", 7), 400);

        // Only the profile that created it revokes it; then it is refused.
        send("DELETE", "/api/local-api/tokens/" + id, other, null, 404);
        assertEquals(200, local("GET", "/me", secret, null).statusCode());
        send("DELETE", "/api/local-api/tokens/" + id, owner, null, 204);
        assertEquals(401, local("GET", "/me", secret, null).statusCode());
        assertTrue(send("GET", "/api/local-api", owner, null, 200).get("tokens").isEmpty());

        // An expired token is refused.
        String expiring = token(owner, List.of("projects:read"), 7);
        PersonalAccessToken expired = stored.findByTokenHashAndRevokedAtIsNull(Digests.sha256Hex(expiring)).orElseThrow();
        expired.setExpiresAt(Instant.now().minusSeconds(1));
        stored.save(expired);
        assertEquals(401, local("GET", "/me", expiring, null).statusCode());
        assertTrue(send("GET", "/api/local-api", owner, null, 200).get("tokens").get(0).get("expired").asBoolean());

        // The tokens of a removed profile go with it.
        String leaving = user("Leaving");
        String theirs = token(leaving, List.of("projects:read"), 7);
        send("DELETE", "/api/bootstrap/profiles/" + leaving, leaving, null, 204);
        assertEquals(401, local("GET", "/me", theirs, null).statusCode());
        assertTrue(stored.findByUserIdAndRevokedAtIsNullOrderByCreatedAtDesc(leaving).isEmpty());
    }

    @Test
    void eachTokenHasItsOwnRequestsPerMinute() throws Exception {
        String owner = user("Owner");
        turnOn(owner);
        String busy = token(owner, List.of("projects:read"), 7);
        String quiet = token(owner, List.of("projects:read"), 7);
        HttpResponse<String> first = local("GET", "/me", busy, null);
        assertEquals("120", first.headers().firstValue("X-RateLimit-Limit").orElse(null));
        assertEquals("119", first.headers().firstValue("X-RateLimit-Remaining").orElse(null));
        for (int i = 1; i < 120; i++) assertEquals(200, local("GET", "/me", busy, null).statusCode());
        HttpResponse<String> limited = local("GET", "/me", busy, null);
        assertEquals(429, limited.statusCode());
        assertEquals("LOCAL_API_RATE_LIMITED", json.readTree(limited.body()).get("error").asText());
        long retry = Long.parseLong(limited.headers().firstValue("Retry-After").orElse("0"));
        assertTrue(retry >= 1 && retry <= 60, "Retry-After " + retry);
        assertEquals(200, local("GET", "/me", quiet, null).statusCode());
    }

    @Test
    void theOpenApiDocumentDescribesEveryRouteWithItsScopesAndTheMetamodelLimits() throws Exception {
        String owner = user("Owner");
        turnOn(owner);
        String token = token(owner, List.of("projects:read"), 7);
        JsonNode doc = localOk("GET", "/openapi.json", token, null, 200);
        assertEquals("3.0.3", doc.get("openapi").asText());
        assertEquals(send("GET", "/api/local-api", owner, null, 200).get("baseUrl").asText(), doc.get("servers").get(0).get("url").asText());
        assertEquals("bearer", doc.at("/components/securitySchemes/bearer/scheme").asText());

        Set<String> paths = new TreeSet<>();
        doc.get("paths").fieldNames().forEachRemaining(paths::add);
        assertEquals(new TreeSet<>(List.of("/me", "/openapi.json", "/projects", "/projects/{projectId}", "/projects/{projectId}/workitems",
                "/projects/{projectId}/metrics", "/projects/{projectId}/reports/{kind}", "/workitems/{taskId}", "/workitem-options")), paths);
        JsonNode items = doc.get("paths").get("/projects/{projectId}/workitems");
        assertEquals(List.of("workitems:read"), strings(items.at("/get/x-librepm-scopes")));
        assertEquals(List.of("workitems:write"), strings(items.at("/post/x-librepm-scopes")));
        assertEquals(List.of("workitems:write"), strings(items.at("/post/security/0/bearer")));
        assertEquals("201", items.get("post").get("responses").fieldNames().next());
        assertEquals("#/components/schemas/WorkItemCreate", items.at("/post/requestBody/content/application~1json/schema/$ref").asText());
        assertEquals(List.of("workitems:write"), strings(doc.at("/paths/~1workitems~1{taskId}/patch/x-librepm-scopes")));
        assertEquals(List.of("reports:read"), strings(doc.at("/paths/~1projects~1{projectId}~1reports~1{kind}/get/x-librepm-scopes")));
        assertTrue(strings(doc.at("/paths/~1me/get/x-librepm-scopes")).isEmpty());
        // Every change needs a write scope, and every operation answers the errors of the gate.
        doc.get("paths").forEach(path -> path.fields().forEachRemaining(op -> {
            if (!op.getKey().equals("get")) assertTrue(strings(op.getValue().get("x-librepm-scopes")).stream().anyMatch(s -> s.endsWith(":write")), op.getKey());
            for (String status : List.of("401", "403", "404", "429")) assertTrue(op.getValue().get("responses").has(status), status);
        }));

        // The work item fields come from the metamodel's task type.
        JsonNode create = doc.at("/components/schemas/WorkItemCreate");
        Set<String> fields = new TreeSet<>();
        create.get("properties").fieldNames().forEachRemaining(fields::add);
        assertEquals(new TreeSet<>(com.lorenzodm.librepm.api.controller.LocalApiController.WRITABLE), fields);
        assertFalse(create.get("additionalProperties").asBoolean());
        assertEquals(List.of("title"), strings(create.get("required")));
        assertEquals(com.lorenzodm.librepm.metamodel.generated.TaskSchema.TITLE_MAX_LENGTH, create.at("/properties/title/maxLength").asInt());
        assertEquals(com.lorenzodm.librepm.metamodel.generated.TaskSchema.DESCRIPTION_MAX_LENGTH, create.at("/properties/description/maxLength").asInt());
        assertEquals(com.lorenzodm.librepm.metamodel.generated.TaskSchema.TYPE_VALUES, strings(create.at("/properties/type/enum")));
        assertEquals(100, create.at("/properties/progress/maximum").asInt());
        assertTrue(doc.at("/components/schemas/WorkItem/properties").has("assignedToMe"));
        assertFalse(doc.at("/components/schemas/WorkItem/properties").has("assignedToId"));

        // Served only while the API is on, and only to a token.
        assertEquals(401, local("GET", "/openapi.json", null, null).statusCode());
        send("PUT", "/api/local-api", owner, Map.of("enabled", false), 200);
        assertEquals(404, local("GET", "/openapi.json", token, null).statusCode());
    }

    void turnOn(String actor) throws Exception {
        send("PUT", "/api/local-api", actor, Map.of("enabled", true, "acknowledged", true), 200);
    }

    String token(String actor, List<String> scopes, int days) throws Exception {
        return send("POST", "/api/local-api/tokens", actor,
                Map.of("name", "Test " + UUID.randomUUID(), "scopes", scopes, "expiresInDays", days), 201).get("secret").asText();
    }

    String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "local-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
    }

    static List<String> ids(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.get("id").asText()));
        return out;
    }

    static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asText()));
        return out;
    }

    HttpResponse<String> local(String method, String path, String token, Object body) throws Exception {
        return call(method, "/api/local/v1" + path, null, body, token);
    }

    JsonNode localOk(String method, String path, String token, Object body, int expected) throws Exception {
        HttpResponse<String> response = local(method, path, token, body);
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return json.readTree(response.body());
    }

    HttpResponse<String> call(String method, String path, String actor, Object body, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        if (token != null) request.header("Authorization", "Bearer " + token);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpResponse<String> response = call(method, path, actor, body, null);
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

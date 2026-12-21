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
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Who moves a change request out of review or approval, which budget the comparison totals, and one branch per
 * request, on a SQLite database built by the migrations. {@link ChangeRequestGuardsMariaDbE2ETest} runs the same
 * scenarios on MariaDB and adds concurrent links.
 */
class ChangeRequestGuardsE2ETest {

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
    void onlyWhoManagesTheProjectMovesARequestOutOfReviewOrApproval() throws Exception {
        String owner = user("Owner");
        String editor = user("Editor");
        String project = project(owner);
        member(owner, project, editor, "EDITOR");
        String changes = "/api/projects/" + project + "/changes";
        String id = send("POST", changes + "/requests", editor, Map.of("title", "Extend testing", "status", "SUBMITTED"), 200).get("id").asText();
        send("PUT", changes + "/requests/" + id, owner, Map.of("status", "IN_REVIEW"), 200);

        assertEquals(List.of(), strings(find(send("GET", changes + "/requests", editor, null, 200), id).get("nextStatuses")));
        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "SUBMITTED"), 403);
        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "DRAFT"), 409);
        assertEquals("IN_REVIEW", find(send("GET", changes + "/requests", owner, null, 200), id).get("status").asText());
        assertEquals(List.of("APPROVED", "REJECTED", "SUBMITTED"),
                strings(find(send("GET", changes + "/requests", owner, null, 200), id).get("nextStatuses")));

        // Sent back by who manages the project, the request is the author's again to withdraw.
        send("PUT", changes + "/requests/" + id, owner, Map.of("status", "SUBMITTED"), 200);
        assertEquals("DRAFT", send("PUT", changes + "/requests/" + id, editor, Map.of("status", "DRAFT"), 200).get("status").asText());

        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "SUBMITTED"), 200);
        send("PUT", changes + "/requests/" + id, owner, Map.of("status", "APPROVED"), 200);
        assertEquals(List.of(), strings(find(send("GET", changes + "/requests", editor, null, 200), id).get("nextStatuses")));
        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "IN_REVIEW"), 403);
        assertEquals(owner, find(send("GET", changes + "/requests", owner, null, 200), id).get("approvedBy").asText());
    }

    @Test
    void theBudgetImpactIsTotalledOnTheBudgetTheMergeWrites() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String finance = "/api/projects/" + project + "/finance";
        String changes = "/api/projects/" + project + "/changes";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Plan", "currency", "EUR"), 200).get("id").asText();
        String travel = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Travel", "category", "TRAVEL", "plannedAmount", 1000), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Equipment", "category", "EQUIPMENT", "plannedAmount", 300), 200);
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        String branch = send("POST", changes + "/branches", owner, Map.of("name", "More travel"), 200).get("id").asText();
        send("POST", changes + "/branches/" + branch + "/modifications", owner, Map.of("entityType", "BUDGET_LINE",
                "entityId", travel, "modificationType", "MODIFY", "newValueJson", "{\"plannedAmount\":1500}"), 200);

        // No revision yet: the merge would copy the budget in force as it is, so its totals are the ones shown.
        JsonNode inForce = send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200).get("impact").get("budget").get(0);
        assertEquals(budget, inForce.get("budgetId").asText());
        assertEquals(1300.0, inForce.get("plannedNow").asDouble());
        assertEquals(1800.0, inForce.get("plannedAfter").asDouble());

        // A revision in progress already differs on another line: the totals are those of the revision.
        String revision = send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 200).get("id").asText();
        String equipment = line(owner, finance, revision, "Equipment").get("id").asText();
        send("PUT", finance + "/lines/" + equipment, owner, Map.of("plannedAmount", 500), 200);
        JsonNode view = send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200);
        assertEquals("READY", view.get("rows").get(0).get("state").asText());
        JsonNode impact = view.get("impact").get("budget").get(0);
        assertEquals(1, view.get("impact").get("budget").size());
        assertEquals(revision, impact.get("budgetId").asText());
        assertEquals(1500.0, impact.get("plannedNow").asDouble());
        assertEquals(2000.0, impact.get("plannedAfter").asDouble());
        assertEquals("TRAVEL", impact.get("categories").get(0).get("category").asText());
        assertEquals(1, impact.get("categories").size());

        send("POST", changes + "/branches/" + branch + "/merge", owner, null, 200);
        assertEquals(2000.0, line(owner, finance, revision, "Travel").get("plannedAmount").asDouble()
                + line(owner, finance, revision, "Equipment").get("plannedAmount").asDouble());
    }

    @Test
    void aRequestCoversOneBranchAndOnlyWhileItIsADraft() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String changes = "/api/projects/" + project + "/changes";
        String request = send("POST", changes + "/requests", owner, Map.of("title", "One scenario"), 200).get("id").asText();
        String other = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Elsewhere"), 201).get("id").asText();

        send("POST", "/api/projects/" + other + "/changes/branches", owner, Map.of("name", "Wrong project", "changeRequestId", request), 404);
        String first = send("POST", changes + "/branches", owner, Map.of("name", "First", "changeRequestId", request), 200).get("id").asText();
        send("POST", changes + "/branches", owner, Map.of("name", "Second", "changeRequestId", request), 409);
        assertEquals(List.of(first), linked(owner, changes, request));

        String submitted = send("POST", changes + "/requests", owner, Map.of("title", "Sent", "status", "SUBMITTED"), 200).get("id").asText();
        send("POST", changes + "/branches", owner, Map.of("name", "Late", "changeRequestId", submitted), 409);
        assertEquals(List.of(), linked(owner, changes, submitted));
    }

    List<String> linked(String actor, String changes, String request) throws Exception {
        List<String> out = new ArrayList<>();
        for (JsonNode branch : send("GET", changes + "/branches", actor, null, 200)) {
            if (request.equals(branch.path("changeRequestId").asText(null))) out.add(branch.get("id").asText());
        }
        return out;
    }

    JsonNode line(String actor, String finance, String budget, String name) throws Exception {
        for (JsonNode l : send("GET", finance + "/budgets/" + budget + "/lines", actor, null, 200)) {
            if (name.equals(l.get("name").asText())) return l;
        }
        throw new AssertionError("Line not listed: " + name);
    }

    static JsonNode find(JsonNode list, String id) {
        for (JsonNode item : list) if (id.equals(item.get("id").asText())) return item;
        throw new AssertionError("Not listed: " + id);
    }

    static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(item -> out.add(item.asText()));
        return out;
    }

    void member(String owner, String project, String user, String role) throws Exception {
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", user, "role", role), 200);
    }

    String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "guards-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Change guards"), 201).get("id").asText();
    }

    HttpResponse<String> call(String method, String path, String actor, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpResponse<String> response = call(method, path, actor, body);
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

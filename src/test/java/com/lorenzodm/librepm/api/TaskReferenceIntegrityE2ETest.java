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
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What a task links to stays inside its project: a phase, deliverable or stakeholder of another project is refused
 * and a task moved to another project leaves those of the old one, the member list says who can be given a task, and the activity of a task does not show the title of a related task
 * the reader cannot open.
 */
class TaskReferenceIntegrityE2ETest {
    // A real SQLite database with the migrations: the catalog roles (Auditor) exist only there.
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
    void linksOfAnotherProjectAreRefusedAndOwnOnesKept() throws Exception {
        String owner = user("links");
        String project = project(owner, "Mine");
        String other = project(owner, "Other");
        String phase = send("POST", "/api/projects/" + project + "/phases", owner, Map.of("name", "Design"), 200).get("id").asText();
        String foreignPhase = send("POST", "/api/projects/" + other + "/phases", owner, Map.of("name", "Elsewhere"), 200).get("id").asText();
        String foreignStakeholder = send("POST", "/api/projects/" + other + "/stakeholders", owner, Map.of("name", "Foreign"), 200).get("id").asText();
        String stakeholder = send("POST", "/api/projects/" + project + "/stakeholders", owner, Map.of("name", "Board"), 200).get("id").asText();
        String foreignDeliverable = send("POST", "/api/users/" + owner + "/projects/" + other + "/deliverables", owner,
                Map.of("name", "Their report"), 201).get("id").asText();
        String tasks = "/api/users/" + owner + "/projects/" + project + "/tasks";

        // Create: ids of the other project are refused and nothing is stored.
        send("POST", tasks, owner, Map.of("title", "Wrong phase", "phaseId", foreignPhase), 404);
        send("POST", tasks, owner, Map.of("title", "Wrong stakeholder", "stakeholderId", foreignStakeholder), 404);
        send("POST", tasks, owner, Map.of("title", "Wrong deliverable", "deliverableId", foreignDeliverable), 404);
        JsonNode list = send("GET", tasks, owner, null, 200);
        List<String> titles = new ArrayList<>();
        (list.isArray() ? list : list.get("content")).forEach(t -> titles.add(t.get("title").asText()));
        assertFalse(titles.contains("Wrong phase"));
        assertFalse(titles.contains("Wrong stakeholder"));
        assertFalse(titles.contains("Wrong deliverable"));

        // Own records are kept; text that names no record stays as written (the editor keeps these fields as free text).
        JsonNode task = send("POST", tasks, owner, Map.of("title", "Linked", "phaseId", phase, "stakeholderId", stakeholder,
                "deliverableId", "D-1 report"), 201);
        assertEquals(phase, task.get("phaseId").asText());
        assertEquals(stakeholder, task.get("stakeholderId").asText());
        assertEquals("D-1 report", task.get("deliverableId").asText());

        // Update: moving a link to another project is refused and the stored one stays; resending it unchanged is fine.
        String taskPath = tasks + "/" + task.get("id").asText();
        send("PUT", taskPath, owner, Map.of("phaseId", foreignPhase), 404);
        assertEquals(phase, send("GET", taskPath, owner, null, 200).get("phaseId").asText());
        JsonNode same = send("PUT", taskPath, owner, Map.of("title", "Linked again", "phaseId", phase, "stakeholderId", stakeholder), 200);
        assertEquals("Linked again", same.get("title").asText());
        send("PUT", taskPath, owner, Map.of("deliverableId", foreignDeliverable), 404);
        assertEquals("D-1 report", send("GET", taskPath, owner, null, 200).get("deliverableId").asText());
        assertTrue(send("PUT", taskPath, owner, Map.of("phaseId", ""), 200).get("phaseId").isNull());
    }

    @Test
    void aTaskMovedToAnotherProjectLeavesTheLinksOfTheOldOne() throws Exception {
        String owner = user("mover");
        String project = project(owner, "Before");
        String target = project(owner, "After");
        String phase = send("POST", "/api/projects/" + project + "/phases", owner, Map.of("name", "Build"), 200).get("id").asText();
        String stakeholder = send("POST", "/api/projects/" + project + "/stakeholders", owner, Map.of("name", "Funder"), 200).get("id").asText();
        String deliverable = send("POST", "/api/users/" + owner + "/projects/" + project + "/deliverables", owner,
                Map.of("name", "Manual"), 201).get("id").asText();
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Travels",
                "assignedToId", owner, "phaseId", phase, "stakeholderId", stakeholder, "deliverableId", deliverable), 201).get("id").asText();

        JsonNode moved = send("PUT", "/api/users/" + owner + "/inbox/" + task + "/move-to-project", owner, Map.of("projectId", target), 200);
        assertTrue(moved.get("phaseId").isNull());
        assertTrue(moved.get("stakeholderId").isNull());
        assertTrue(moved.get("deliverableId").isNull());
        JsonNode read = send("GET", "/api/users/" + owner + "/projects/" + target + "/tasks/" + task, owner, null, 200);
        assertTrue(read.get("phaseId").isNull() && read.get("stakeholderId").isNull() && read.get("deliverableId").isNull());
    }

    @Test
    void memberListSaysWhoCanTakeATaskAndActivityHidesTitlesTheReaderCannotOpen() throws Exception {
        String owner = user("owner");
        String member = user("member");
        String auditor = user("auditor");
        String project = project(owner, "Shared");
        String secret = project(owner, "Secret");
        String members = "/api/users/" + owner + "/projects/" + project + "/members";
        send("POST", members, owner, Map.of("userId", member, "role", "EDITOR"), 200);
        send("POST", members, owner, Map.of("userId", auditor, "role", "EDITOR"), 200);
        send("PATCH", members + "/" + auditor + "/role", owner, Map.of("role", "EDITOR", "systemRoleId", "role-auditor"), 200);
        send("POST", "/api/users/" + owner + "/projects/" + secret + "/members", owner, Map.of("userId", member, "role", "EDITOR"), 200);

        Map<String, Boolean> reads = new HashMap<>();
        send("GET", members, owner, null, 200).forEach(m -> reads.put(m.get("user").get("id").asText(), m.get("readsProject").asBoolean()));
        assertEquals(Map.of(owner, true, member, true, auditor, false), reads);

        // A task of the shared project related to two tasks of the secret one (blockers stay within a project).
        String shared = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Public plan"), 201).get("id").asText();
        String hidden = send("POST", "/api/users/" + owner + "/projects/" + secret + "/tasks", owner, Map.of("title", "Codename Falcon"), 201).get("id").asText();
        String duplicate = send("POST", "/api/users/" + owner + "/projects/" + secret + "/tasks", owner, Map.of("title", "Codename Heron"), 201).get("id").asText();
        String sharedPath = "/api/users/" + owner + "/projects/" + project + "/tasks/" + shared;
        send("POST", sharedPath + "/relations", owner, Map.of("targetTaskId", hidden, "type", "RELATES"), 201);
        send("POST", sharedPath + "/relations", owner, Map.of("targetTaskId", duplicate, "type", "DUPLICATES"), 201);

        // While the member reads both projects they see the titles; once out of the secret project they do not.
        assertTrue(activityText(member, project, shared).contains("Codename Falcon"));
        send("DELETE", "/api/users/" + owner + "/projects/" + secret + "/members/" + member, owner, null, 204);
        String seen = activityText(member, project, shared);
        assertFalse(seen.contains("Codename"), seen);
        JsonNode memberActivity = send("GET", "/api/users/" + member + "/projects/" + project + "/tasks/" + shared + "/activity", member, null, 200);
        long relations = 0;
        for (JsonNode e : memberActivity) {
            if (e.get("details").has("relation")) {
                relations++;
                assertTrue(Set.of(hidden, duplicate).contains(e.get("details").get("taskId").asText()));
                assertFalse(e.get("details").has("taskTitle"));
            }
        }
        assertEquals(2, relations, "the events stay, without the titles");
        // The owner still reads both.
        String ownerSees = activityText(owner, project, shared);
        assertTrue(ownerSees.contains("Codename Falcon") && ownerSees.contains("Codename Heron"));
    }

    private String activityText(String actor, String project, String task) throws Exception {
        return send("GET", "/api/users/" + actor + "/projects/" + project + "/tasks/" + task + "/activity", actor, null, 200).toString();
    }

    private String user(String prefix) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", prefix + "-" + UUID.randomUUID(), "displayName", prefix,
                "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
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

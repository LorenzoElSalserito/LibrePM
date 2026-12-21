package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.qa.LegacyDatabaseFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * On a real SQLite database upgraded from an older release: the "Complete the data" queue lists
 * the sponsors and donors the previous upgrade had to place, only to project members, and only
 * people who can edit settle them. System roles keep project read/write as their catalog says.
 */
class DataReviewAndSystemRolesSqliteE2ETest {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @TempDir Path temporaryDirectory;

    private ConfigurableApplicationContext start(Path data) {
        return new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
    }

    private String base(ConfigurableApplicationContext context) {
        return "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
    }

    @Test
    void upgradedSponsorsAndDonorsAreConfirmedOrMovedByPeopleWhoCanEditTheProject() throws Exception {
        Path data = temporaryDirectory.resolve("legacy");
        LegacyDatabaseFixture.main(new String[]{data.toString()});
        try (ConfigurableApplicationContext context = start(data)) {
            String base = base(context);
            try (var copies = Files.list(data.resolve("backups"))) {
                assertEquals(1, copies.filter(p -> p.getFileName().toString().startsWith("pre-migration_v68_")).count());
            }
            String owner = "legacy-user";
            String viewer = post(base, "/users", null, Map.of("username", "review-viewer", "displayName", "Viewer", "password", "password123"), 201).get("id").asText();
            String stranger = post(base, "/users", null, Map.of("username", "review-stranger", "displayName", "Stranger", "password", "password123"), 201).get("id").asText();
            post(base, "/users/" + owner + "/projects/legacy-oldest/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
            String lead = post(base, "/users", null, Map.of("username", "review-lead", "displayName", "Lead", "password", "password123"), 201).get("id").asText();
            String grants = post(base, "/users", null, Map.of("username", "review-grants", "displayName", "Grants", "password", "password123"), 201).get("id").asText();
            for (var person : Map.of(lead, "role-lead", grants, "role-grant-mgr").entrySet()) {
                post(base, "/users/" + owner + "/projects/legacy-oldest/members", owner, Map.of("userId", person.getKey(), "role", "EDITOR"), 200);
                send(HttpRequest.newBuilder(URI.create(base + "/users/" + owner + "/projects/legacy-oldest/members/" + person.getKey() + "/role"))
                        .method("PATCH", HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of("systemRoleId", person.getValue())))), owner, 200);
            }
            String foreign = post(base, "/users/" + stranger + "/projects", stranger, Map.of("name", "Not yours"), 201).get("id").asText();

            JsonNode open = get(base, "/v1/data-review", owner, 200);
            assertEquals(2, open.size());
            List<String> types = new ArrayList<>();
            for (JsonNode item : open) {
                types.add(item.get("entityType").asText());
                assertEquals("PROJECT_ASSIGNED_BY_DEFAULT", item.get("kind").asText());
                assertEquals("legacy-oldest", item.get("projectId").asText());
                assertEquals("Progetto storico", item.get("projectName").asText());
                assertEquals("legacy-oldest", item.get("suggestion").get("projectId").asText());
                assertEquals(List.of("CONFIRM", "REASSIGN"), json.convertValue(item.get("actions"), List.class));
                assertEquals(0, item.get("fallbackActions").size());
                assertTrue(item.get("canResolve").asBoolean());
            }
            assertEquals(List.of("donor", "sponsor"), types.stream().sorted().toList());
            assertEquals(2, get(base, "/v1/data-review/count", owner, 200).get("open").asInt());

            // Members see the cases of their projects; only editors settle them; strangers see nothing.
            JsonNode seenByViewer = get(base, "/v1/data-review", viewer, 200);
            assertEquals(2, seenByViewer.size());
            assertFalse(seenByViewer.get(0).get("canResolve").asBoolean());
            String sponsorCase = "v69-sponsor-legacy-sponsor";
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", viewer, Map.of("action", "CONFIRM"), 403);
            assertEquals(0, get(base, "/v1/data-review", stranger, 200).size());
            assertEquals(0, get(base, "/v1/data-review/count", stranger, 200).get("open").asInt());
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", stranger, Map.of("action", "CONFIRM"), 404);
            get(base, "/v1/data-review", null, 400);

            // Sponsors and donors follow the stakeholder permissions: a Lead (no stakeholder access) does not
            // see them, a Grant Manager sees them and may settle them.
            assertEquals(0, get(base, "/v1/data-review/count", lead, 200).get("open").asInt());
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", lead, Map.of("action", "CONFIRM"), 404);
            JsonNode seenByGrants = get(base, "/v1/data-review", grants, 200);
            assertEquals(2, seenByGrants.size());
            assertTrue(seenByGrants.get(0).get("canResolve").asBoolean());

            // A case cannot be moved into a project the caller cannot edit.
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", owner, Map.of("action", "REASSIGN", "projectId", foreign), 403);
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", owner, Map.of("action", "REASSIGN", "projectId", "missing-project"), 404);

            // Only the verbs of the kind are accepted.
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", owner, Map.of("action", "MERGE"), 400);
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", owner, Map.of("action", "DELETE"), 400);
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", owner, Map.of("action", "REASSIGN"), 400);
            get(base, "/v1/data-review?status=SOMETHING", owner, 400);

            JsonNode moved = post(base, "/v1/data-review/" + sponsorCase + "/resolve", owner,
                    Map.of("action", "REASSIGN", "projectId", "legacy-newer"), 200);
            assertEquals("RESOLVED", moved.get("status").asText());
            assertEquals("REASSIGN", moved.get("resolution").get("action").asText());
            assertEquals("legacy-newer", moved.get("projectId").asText());
            assertEquals(owner, moved.get("resolvedBy").asText());
            assertTrue(names(get(base, "/projects/legacy-newer/stakeholders/sponsors", owner, 200)).contains("Fondazione Alfa"));
            assertFalse(names(get(base, "/projects/legacy-oldest/stakeholders/sponsors", owner, 200)).contains("Fondazione Alfa"));
            post(base, "/v1/data-review/" + sponsorCase + "/resolve", owner, Map.of("action", "CONFIRM"), 409);

            post(base, "/v1/data-review/v69-donor-legacy-donor/resolve", owner, Map.of("action", "CONFIRM"), 200);
            assertTrue(names(get(base, "/projects/legacy-oldest/stakeholders/donors", owner, 200)).contains("Bruno Beta"));
            assertEquals(0, get(base, "/v1/data-review/count", owner, 200).get("open").asInt());
            JsonNode history = get(base, "/v1/data-review?status=RESOLVED", owner, 200);
            assertEquals(2, history.size());
            for (JsonNode item : history) assertEquals(owner, item.get("resolvedBy").asText());
        }

        // A restart does not list the settled cases again, and makes no new copy: nothing is pending.
        try (ConfigurableApplicationContext context = start(data)) {
            assertEquals(0, get(base(context), "/v1/data-review/count", "legacy-user", 200).get("open").asInt());
            try (var copies = Files.list(data.resolve("backups"))) {
                assertEquals(1, copies.count());
            }
        }
    }

    @Test
    void systemRolesKeepProjectAccessAsTheirCatalogSays() throws Exception {
        Path data = temporaryDirectory.resolve("roles");
        Files.createDirectories(data);
        try (ConfigurableApplicationContext context = start(data)) {
            String base = base(context);
            String owner = post(base, "/users", null, Map.of("username", "roles-owner", "displayName", "Owner", "password", "password123"), 201).get("id").asText();
            String project = post(base, "/users/" + owner + "/projects", owner, Map.of("name", "Roles"), 201).get("id").asText();
            Map<String, String> people = Map.of("role-lead", "lead", "role-sponsor-viewer", "sponsor", "role-member", "member", "role-auditor", "auditor");
            Map<String, String> ids = new java.util.HashMap<>();
            for (var entry : people.entrySet()) {
                String id = post(base, "/users", null, Map.of("username", "roles-" + entry.getValue(), "displayName", entry.getValue(), "password", "password123"), 201).get("id").asText();
                post(base, "/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", id, "role", "EDITOR"), 200);
                send(HttpRequest.newBuilder(URI.create(base + "/users/" + owner + "/projects/" + project + "/members/" + id + "/role"))
                        .method("PATCH", HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of("systemRoleId", entry.getKey())))), owner, 200);
                ids.put(entry.getValue(), id);
            }
            Map<String, Object> review = Map.of("overallStatus", "GREEN", "summary", "ok");
            Map<String, Object> pack = Map.of("name", "Audit", "packType", "AUDIT");

            // Lead: reads and changes the project, writes evidence and messages.
            get(base, "/projects/" + project + "/status-reviews", ids.get("lead"), 200);
            send(HttpRequest.newBuilder(URI.create(base + "/projects/" + project + "/status-reviews"))
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(review))), ids.get("lead"), 201, 200);
            post(base, "/projects/" + project + "/evidence-packs", ids.get("lead"), pack, 200);
            get(base, "/users/" + ids.get("lead") + "/projects/" + project + "/messages", ids.get("lead"), 200);

            // Sponsor viewer: no general project read (files, reports), and never writes, even as an editor.
            get(base, "/projects/" + project + "/status-reviews", ids.get("sponsor"), 403);
            get(base, "/projects/" + project + "/report", ids.get("sponsor"), 403);
            post(base, "/projects/" + project + "/status-reviews", ids.get("sponsor"), review, 403);
            post(base, "/projects/" + project + "/evidence-packs", ids.get("sponsor"), pack, 403);

            // Member: reads the project and uses messages, does not change status reviews.
            get(base, "/projects/" + project + "/status-reviews", ids.get("member"), 200);
            post(base, "/projects/" + project + "/status-reviews", ids.get("member"), review, 403);
            get(base, "/users/" + ids.get("member") + "/projects/" + project + "/messages", ids.get("member"), 200);

            // Auditor: reads evidence, cannot write it, and has no general project read.
            get(base, "/projects/" + project + "/evidence-packs", ids.get("auditor"), 200);
            get(base, "/projects/" + project + "/report", ids.get("auditor"), 403);
            post(base, "/projects/" + project + "/evidence-packs", ids.get("auditor"), pack, 403);
        }
    }

    private List<String> names(JsonNode list) {
        List<String> names = new ArrayList<>();
        list.forEach(node -> names.add(node.get("name").asText()));
        return names;
    }

    private JsonNode get(String base, String path, String user, int expected) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + path)).GET(), user, expected);
    }

    private JsonNode post(String base, String path, String user, Object body, int expected) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(base + path)).POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))), user, expected);
    }

    private JsonNode send(HttpRequest.Builder request, String user, int... expected) throws Exception {
        request.header("Content-Type", "application/json");
        if (user != null) request.header("X-User-Id", user);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertTrue(java.util.Arrays.stream(expected).anyMatch(code -> code == response.statusCode()),
                () -> request.build().method() + " " + request.build().uri() + " -> " + response.statusCode() + " " + response.body());
        return response.body().isBlank() ? json.nullNode() : json.readTree(response.body());
    }
}

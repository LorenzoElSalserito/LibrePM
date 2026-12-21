package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.service.PermissionCatalog;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Role registry, permission catalog, project roles on WorkItems and modules a user can switch off, on a real SQLite
 * database built by the migrations (the shipped roles and workspace profiles come from them).
 */
class RbacE2ETest {

    @TempDir static Path data;
    private static ConfigurableApplicationContext context;
    private static String base;
    private static JdbcTemplate db;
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
        db = context.getBean(JdbcTemplate.class);
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    @Test
    void shippedRolesAreReadOnlyAndCustomRolesBelongToTheirAuthor() throws Exception {
        String anna = user("Anna");
        String bruno = user("Bruno");

        // Shipped roles: nobody deletes them or widens them.
        send("DELETE", "/api/roles/role-member", anna, null, 403);
        send("POST", "/api/roles/role-member/permissions", anna, "PROJECT_WRITE", 403);
        send("DELETE", "/api/roles/role-finance-mgr/permissions/BUDGET_WRITE", anna, null, 403);
        JsonNode roles = send("GET", "/api/roles", anna, null, 200);
        Set<String> names = new HashSet<>();
        roles.forEach(role -> names.add(role.get("id").asText()));
        assertTrue(names.containsAll(Set.of("role-member", "role-finance-mgr", "role-auditor", "role-admin")), names.toString());
        // The three roles that only repeated the project roles left the registry.
        assertFalse(names.contains("role-viewer"));
        roles.forEach(role -> assertTrue(role.get("system").asBoolean(), role.get("name").asText()));

        // A custom role: its author changes it, only with catalog permissions; nobody else does.
        JsonNode custom = send("POST", "/api/roles", anna, Map.of("name", "Revisore " + UUID.randomUUID().toString().substring(0, 6)), 201);
        String role = custom.get("id").asText();
        assertFalse(custom.get("system").asBoolean());
        assertEquals(anna, custom.get("createdBy").asText());
        send("POST", "/api/roles/" + role + "/permissions", anna, "PROJECT_READ", 201);
        send("POST", "/api/roles/" + role + "/permissions", anna, "EVERYTHING", 400);
        // A permission no route checks is not in the catalog, so it cannot be promised.
        send("POST", "/api/roles/" + role + "/permissions", anna, "MEMBER_MANAGE", 400);
        send("POST", "/api/roles/" + role + "/permissions", bruno, "TASK_WRITE", 403);
        send("DELETE", "/api/roles/" + role, bruno, null, 403);
        assertEquals(List.of("PROJECT_READ"), List.of(send("GET", "/api/roles/" + role, bruno, null, 200).get("permissions").get(0).asText()));

        // A role in use cannot be deleted from under its members.
        String project = project(anna);
        member(anna, project, bruno, "EDITOR");
        send("PATCH", members(anna, project) + "/" + bruno + "/role", anna, Map.of("role", "EDITOR", "systemRoleId", role), 200);
        send("DELETE", "/api/roles/" + role, anna, null, 409);
        // Only its author gives a custom role, so nobody's role can grow inside someone else's project.
        String carla = user("Carla");
        String other = project(carla);
        member(carla, other, bruno, "EDITOR");
        send("PATCH", members(carla, other) + "/" + bruno + "/role", carla, Map.of("role", "EDITOR", "systemRoleId", role), 403);
        send("PATCH", members(anna, project) + "/" + bruno + "/role", anna, Map.of("role", "EDITOR"), 200);
        send("DELETE", "/api/roles/" + role, anna, null, 204);
    }

    @Test
    void theCatalogCoversEveryStoredPermissionAndMemberRolesStayValid() throws Exception {
        String owner = user("Owner");
        JsonNode catalog = send("GET", "/api/roles/catalog", owner, null, 200);
        Set<String> keys = new HashSet<>();
        catalog.forEach(p -> keys.add(p.get("key").asText()));
        assertTrue(keys.containsAll(Set.of("TASK_WRITE", "BUDGET_WRITE", "GRANT_READ", "DEPENDENCY_WRITE", "TIME_ENTRY_WRITE")));
        // Only permissions some route checks: the report must not promise what nothing enforces.
        for (String unchecked : List.of("TASK_READ", "NOTE_READ", "MEMBER_MANAGE", "AUDIT_PACKAGE_READ", "CHARTER_READ")) {
            assertFalse(keys.contains(unchecked), unchecked);
        }
        catalog.forEach(p -> {
            if (p.get("key").asText().equals("BUDGET_WRITE")) assertEquals("finance", p.get("module").asText());
            if (p.get("key").asText().equals("TASK_WRITE")) {
                assertEquals("[\"OWNER\",\"ADMIN\",\"EDITOR\"]", p.get("projectRoles").toString());
            }
        });
        // A role shows exactly its stored permissions that the checker reads; stored rows the catalog does not know
        // ("task:create", TASK_READ...) stay in the database untouched.
        for (JsonNode role : send("GET", "/api/roles", owner, null, 200)) {
            String id = role.get("id").asText();
            Set<String> stored = new HashSet<>(db.queryForList(
                    "SELECT permission FROM permission_policies WHERE role_id = ? AND deleted_at IS NULL", String.class, id));
            stored.retainAll(keys);
            Set<String> shown = new HashSet<>();
            role.get("permissions").forEach(p -> shown.add(p.asText()));
            assertEquals(stored, shown, id);
        }

        String member = user("Member");
        String project = project(owner);
        member(owner, project, member, "EDITOR");
        // One owner per project; a catalog role must exist.
        send("PATCH", members(owner, project) + "/" + member + "/role", owner, Map.of("role", "OWNER"), 400);
        send("POST", members(owner, project), owner, Map.of("userId", user("Second"), "role", "OWNER"), 400);
        send("PATCH", members(owner, project) + "/" + member + "/role", owner, Map.of("role", "EDITOR", "systemRoleId", "role-nope"), 400);
        send("PATCH", members(owner, project) + "/" + member + "/role", owner, Map.of("role", "EDITOR", "systemRoleId", "role-viewer"), 400);

        // A member who still carries a retired role (given before this version) is still limited by it: "Viewer" on
        // an Editor keeps them reading only. Before, its marker permission left them unable even to read.
        db.update("UPDATE project_members SET system_role_id = 'role-viewer' WHERE project_id = ? AND user_id = ?", project, member);
        send("GET", tasks(member, project), member, null, 200);
        send("POST", tasks(member, project), member, Map.of("title", "Non scritto"), 403);
        // "Editor" never grants more than the project role.
        db.update("UPDATE project_members SET role = 'VIEWER', system_role_id = 'role-editor' WHERE project_id = ? AND user_id = ?", project, member);
        send("POST", tasks(member, project), member, Map.of("title", "Non scritto"), 403);
        db.update("UPDATE project_members SET role = 'EDITOR' WHERE project_id = ? AND user_id = ?", project, member);
        send("POST", tasks(member, project), member, Map.of("title", "Scritto da un editor"), 201);
    }

    @Test
    void viewersReadWorkItemsButChangeNothingAndFinanceManagersKeepToTheirCatalog() throws Exception {
        String owner = user("Owner");
        String viewer = user("Viewer");
        String finance = user("Finance");
        String project = project(owner);
        member(owner, project, viewer, "VIEWER");
        member(owner, project, finance, "EDITOR");
        send("PATCH", members(owner, project) + "/" + finance + "/role", owner, Map.of("role", "EDITOR", "systemRoleId", "role-finance-mgr"), 200);
        JsonNode task = send("POST", tasks(owner, project), owner, Map.of("title", "Relazione"), 201);
        String taskId = task.get("id").asText();

        send("GET", tasks(viewer, project) + "/" + taskId, viewer, null, 200);
        send("PUT", tasks(viewer, project) + "/" + taskId, viewer, Map.of("title", "Cambiato"), 403);
        send("POST", tasks(viewer, project), viewer, Map.of("title", "Nuovo"), 403);
        send("POST", tasks(viewer, project) + "/" + taskId + "/checklist", viewer, Map.of("text", "Voce"), 403);
        // Every other write on a WorkItem: status, archive, order, blockers, relations, attachments, deletion.
        String other = send("POST", tasks(owner, project), owner, Map.of("title", "Preventivi"), 201).get("id").asText();
        String item = tasks(viewer, project) + "/" + taskId;
        send("PATCH", item + "/status", viewer, Map.of("statusId", "DONE"), 403);
        send("PATCH", item + "/archived?archived=true", viewer, null, 403);
        send("PUT", tasks(viewer, project) + "/reorder", viewer, List.of(other, taskId), 403);
        send("POST", item + "/blockers", viewer, Map.of("blockerTaskId", other), 403);
        send("POST", item + "/relations", viewer, Map.of("targetTaskId", other, "type", "RELATES"), 403);
        assertEquals(403, upload("/api/tasks/" + taskId + "/assets", viewer));
        send("DELETE", item, viewer, null, 403);
        // Planning, effort and people on a task are writes too, for a viewer and for someone outside the project.
        String outsider = user("Outsider");
        for (String actor : List.of(viewer, outsider)) {
            send("POST", "/api/users/" + actor + "/projects/" + project + "/dependencies", actor,
                    Map.of("predecessorId", other, "successorId", taskId, "type", "FINISH_TO_START"), 403);
            send("POST", "/api/effort-estimates", actor, Map.of("taskId", taskId, "estimatedMinutes", 777), 403);
            send("POST", "/api/time-entries", actor,
                    Map.of("taskId", taskId, "entryDate", "2027-01-11", "durationMinutes", 45, "type", "MANUAL"), 403);
            send("POST", "/api/assignments", actor, Map.of("taskId", taskId, "userId", actor), 403);
        }
        send("GET", "/api/time-entries/task/" + taskId, outsider, null, 403);
        send("GET", "/api/effort-estimates/project/" + project, outsider, null, 403);
        send("GET", "/api/assignments/user/" + owner, outsider, null, 403);
        send("GET", "/api/time-entries/task/" + taskId, viewer, null, 200);
        String dependency = send("POST", "/api/users/" + owner + "/projects/" + project + "/dependencies", owner,
                Map.of("predecessorId", other, "successorId", taskId, "type", "FINISH_TO_START"), 200).get("id").asText();
        send("DELETE", "/api/users/" + viewer + "/projects/" + project + "/dependencies/" + dependency, viewer, null, 403);
        String entry = send("POST", "/api/time-entries", owner,
                Map.of("taskId", taskId, "entryDate", "2027-01-11", "durationMinutes", 30, "type", "MANUAL"), 201).get("id").asText();
        send("PUT", "/api/time-entries/" + entry, viewer, Map.of("durationMinutes", 600), 403);
        send("DELETE", "/api/time-entries/" + entry, viewer, null, 403);
        String estimate = send("POST", "/api/effort-estimates", owner, Map.of("taskId", taskId, "estimatedMinutes", 480), 201).get("id").asText();
        send("DELETE", "/api/effort-estimates/" + estimate, viewer, null, 403);
        String assignment = send("POST", "/api/assignments", owner, Map.of("taskId", taskId, "userId", owner), 201).get("id").asText();
        send("DELETE", "/api/assignments/" + assignment, viewer, null, 403);
        // Checklist items the owner wrote: a viewer neither ticks nor removes them.
        String check = send("POST", tasks(owner, project) + "/" + taskId + "/checklist", owner, Map.of("text", "Voce"), 201).get("id").asText();
        send("PUT", item + "/checklist/" + check, viewer, Map.of("done", true), 403);
        send("DELETE", item + "/checklist/" + check, viewer, null, 403);
        JsonNode after = send("GET", tasks(owner, project) + "/" + taskId, owner, null, 200);
        assertEquals(480, after.get("estimatedEffort").asInt());
        assertEquals(30, after.get("actualEffort").asInt());

        // The project's other data and the CSV import are changes too; reading and exporting need access to it.
        String projectPath = "/api/users/%s/projects/" + project;
        for (String actor : List.of(viewer, outsider)) {
            String own = projectPath.formatted(actor);
            assertEquals(403, importCsv(own + "/import/csv", actor));
            send("POST", own + "/risks", actor, Map.of("description", "Rischio", "probability", "LOW", "impact", "LOW"), 403);
            send("POST", own + "/deliverables", actor, Map.of("name", "Consegna"), 403);
            send("POST", own + "/okrs", actor, Map.of("objective", "Obiettivo"), 403);
            send("POST", own + "/baselines", actor, Map.of("name", "Base"), 403);
            send("POST", own + "/wbs", actor, Map.of("name", "Pacchetto"), 403);
            send("PUT", own + "/charter", actor, Map.of("sponsor", "Nessuno"), 403);
        }
        send("POST", projectPath.formatted(viewer) + "/export/json", viewer, null, 200);
        send("POST", projectPath.formatted(outsider) + "/export/json", outsider, null, 403);
        send("GET", projectPath.formatted(outsider) + "/risks", outsider, null, 403);
        send("GET", projectPath.formatted(outsider) + "/tasks/gantt", outsider, null, 403);
        send("GET", projectPath.formatted(outsider) + "/jobs", outsider, null, 403);
        assertEquals(200, importCsv(projectPath.formatted(owner) + "/import/csv", owner));
        assertEquals(List.of("Importata", "Preventivi", "Relazione"), titles(owner, project));

        send("POST", "/api/tasks/" + taskId + "/notes", viewer, Map.of("title", "Commento", "content", "No"), 403);
        send("POST", "/api/projects/" + project + "/notes", viewer, Map.of("title", "Nota", "content", "No"), 403);
        send("POST", "/api/tasks/" + taskId + "/notes", owner, Map.of("title", "Commento", "content", "Sì"), 201);
        // Someone lowered to viewer no longer deletes even their own notes.
        send("PATCH", members(owner, project) + "/" + finance + "/role", owner, Map.of("role", "EDITOR"), 200);
        String own = send("POST", "/api/tasks/" + taskId + "/notes", finance, Map.of("title", "Mia", "content", "x"), 201).get("id").asText();
        send("PATCH", members(owner, project) + "/" + finance + "/role", owner, Map.of("role", "VIEWER"), 200);
        send("DELETE", "/api/notes/" + own, finance, null, 403);
        send("PATCH", members(owner, project) + "/" + finance + "/role", owner, Map.of("role", "EDITOR", "systemRoleId", "role-finance-mgr"), 200);
        assertEquals("Relazione", send("GET", tasks(owner, project) + "/" + taskId, owner, null, 200).get("title").asText());

        // Finance Manager: budgets yes, tasks read-only, as the report says.
        send("POST", "/api/projects/" + project + "/finance/budgets", finance, Map.of("name", "Budget"), 200);
        send("PUT", tasks(finance, project) + "/" + taskId, finance, Map.of("title", "Cambiato"), 403);
        send("GET", tasks(finance, project) + "/" + taskId, finance, null, 200);
        send("POST", "/api/projects/" + project + "/finance/budgets", viewer, Map.of("name", "Budget"), 403);

        // The report of the members says the same as the routes.
        Map<String, Set<String>> effective = new java.util.HashMap<>();
        send("GET", members(owner, project) + "/permissions", owner, null, 200).forEach(m -> {
            Set<String> granted = new HashSet<>();
            m.get("permissions").forEach(p -> granted.add(p.asText()));
            effective.put(m.get("userId").asText(), granted);
        });
        assertTrue(effective.get(viewer).contains("PROJECT_READ"));
        assertTrue(java.util.Collections.disjoint(effective.get(viewer),
                Set.of("TASK_WRITE", "NOTE_WRITE", "TIME_ENTRY_WRITE", "DEPENDENCY_WRITE", "PROJECT_WRITE")));
        assertTrue(effective.get(finance).containsAll(Set.of("BUDGET_WRITE", "COST_WRITE", "PROJECT_READ")));
        assertFalse(effective.get(finance).contains("TASK_WRITE"));
        assertEquals(PermissionCatalog.all().size(), effective.get(owner).size());
        send("GET", members(outsider, project) + "/permissions", outsider, null, 403);
        // Each person can read their own permissions: what Planner and Kanban use to hide what they would refuse.
        Set<String> mine = new HashSet<>();
        send("GET", members(viewer, project) + "/permissions/mine", viewer, null, 200).forEach(k -> mine.add(k.asText()));
        assertEquals(effective.get(viewer), mine);
        // Someone outside the project reaches none of its routes, their own permissions included.
        send("GET", members(outsider, project) + "/permissions/mine", outsider, null, 403);
    }

    @Test
    void attachmentsLogsSearchAndExportsShowOnlyWhatTheProjectRoutesAllow() throws Exception {
        String owner = user("Owner");
        String editor = user("Editor");
        String auditor = user("Auditor");
        String outsider = user("Outsider");
        String project = project(owner);
        member(owner, project, editor, "EDITOR");
        member(owner, project, auditor, "EDITOR");
        send("PATCH", members(owner, project) + "/" + auditor + "/role", owner, Map.of("role", "EDITOR", "systemRoleId", "role-auditor"), 200);
        String word = "Riservato" + UUID.randomUUID().toString().substring(0, 8);
        String taskId = send("POST", tasks(owner, project), owner, Map.of("title", word), 201).get("id").asText();
        send("POST", "/api/projects/" + project + "/notes", owner, Map.of("title", word, "content", word), 201);

        // An attachment stays its uploader's, but someone lowered to viewer no longer changes or deletes it.
        assertEquals(201, upload("/api/tasks/" + taskId + "/assets", editor));
        String asset = send("GET", "/api/tasks/" + taskId + "/assets", editor, null, 200).get(0).get("id").asText();
        send("PATCH", members(owner, project) + "/" + editor + "/role", owner, Map.of("role", "VIEWER"), 200);
        send("DELETE", "/api/assets/" + asset, editor, null, 403);
        send("PATCH", "/api/users/" + editor + "/assets/" + asset + "/deleted?deleted=true", editor, null, 403);
        send("PUT", "/api/users/" + editor + "/assets/" + asset, editor, Map.of("description", "Cambiata"), 403);
        assertEquals(1, send("GET", "/api/tasks/" + taskId + "/assets", owner, null, 200).size());

        // A role that does not read the project (Auditor) finds none of it in search, notes or the workspace export.
        String search = "/api/search?q=" + word;
        assertTrue(send("GET", search, editor, null, 200).toString().contains(taskId));
        assertFalse(send("GET", search, auditor, null, 200).toString().contains(word));
        assertFalse(send("GET", "/api/notes/feed", auditor, null, 200).toString().contains(word));
        assertTrue(send("GET", "/api/notes/feed", editor, null, 200).toString().contains(word));
        assertFalse(send("GET", "/api/users/" + auditor + "/workspace/export", auditor, null, 200).toString().contains(word));
        assertTrue(send("GET", "/api/users/" + editor + "/workspace/export", editor, null, 200).toString().contains(word));

        // Logs show a record's changes only to who may read it.
        String since = "/api/sync/audit/since?since=2000-01-01T00:00:00Z";
        assertTrue(send("GET", since, owner, null, 200).toString().contains(taskId));
        assertFalse(send("GET", since, outsider, null, 200).toString().contains(taskId));
        assertFalse(send("GET", since, auditor, null, 200).toString().contains(taskId));
        send("GET", "/api/sync/audit/entity/TASK/" + taskId, outsider, null, 403);
        send("GET", "/api/sync/audit/entity/TASK/" + taskId, editor, null, 200);
        send("GET", "/api/sync/conflicts/entity/TASK/" + taskId, outsider, null, 403);
        assertFalse(send("GET", "/api/events/recent", outsider, null, 200).toString().contains(taskId));
        assertEquals(0, send("GET", "/api/sync/conflicts/count", outsider, null, 200).get("pendingConflicts").asInt());
    }

    @Test
    void calendarsNotificationsAndOwnListsStopShowingAProjectThePersonNoLongerReads() throws Exception {
        String owner = user("Owner");
        String auditor = user("Auditor");
        String leaver = user("Leaver");
        String project = project(owner);
        member(owner, project, auditor, "EDITOR");
        member(owner, project, leaver, "EDITOR");
        String word = "Calendario" + UUID.randomUUID().toString().substring(0, 8);
        String forAuditor = send("POST", tasks(owner, project), owner,
                Map.of("title", word + "A", "deadline", "2027-03-01", "assignedToId", auditor), 201).get("id").asText();
        String forLeaver = send("POST", tasks(owner, project), owner,
                Map.of("title", word + "L", "deadline", "2027-03-02", "assignedToId", leaver), 201).get("id").asText();
        send("POST", "/api/assignments", owner, Map.of("taskId", forLeaver, "userId", leaver), 201);
        send("POST", "/api/time-entries", leaver,
                Map.of("taskId", forLeaver, "entryDate", "2027-01-11", "durationMinutes", 30, "type", "MANUAL"), 201);
        String feed = "/api/calendar/feed/" + send("GET", "/api/users/" + leaver + "/calendar/token", leaver, null, 200).get("token").asText() + ".ics";
        assertTrue(text(feed).contains(word + "L"));
        assertTrue(send("GET", "/api/assignments/user/" + leaver, leaver, null, 200).toString().contains(forLeaver));

        // The Auditor does not read the project; a removed member no longer does.
        send("PATCH", members(owner, project) + "/" + auditor + "/role", owner, Map.of("role", "EDITOR", "systemRoleId", "role-auditor"), 200);
        send("DELETE", members(owner, project) + "/" + leaver, owner, null, 204);
        send("PUT", tasks(owner, project) + "/" + forLeaver, owner, Map.of("title", word + "L-renamed"), 200);
        assertTrue(upload("/api/tasks/" + forAuditor + "/assets", owner) == 201);

        String auditorFeed = "/api/calendar/feed/" + send("GET", "/api/users/" + auditor + "/calendar/token", auditor, null, 200).get("token").asText() + ".ics";
        assertFalse(text(auditorFeed).contains(word));
        assertFalse(text(feed).contains(word));
        assertFalse(text("/api/calendar/" + leaver + "/feed.ics?token=" + legacyToken(leaver)).contains(word));
        assertFalse(send("GET", "/api/notifications/unread", auditor, null, 200).toString().contains("nota.txt"));
        assertFalse(send("GET", "/api/assignments/user/" + leaver, leaver, null, 200).toString().contains(forLeaver));
        assertFalse(send("GET", "/api/time-entries/user/" + leaver, leaver, null, 200).toString().contains(forLeaver));
        String period = "/workload?from=2026-01-01&to=2027-12-31";
        assertFalse(send("GET", "/api/users/" + leaver + period, leaver, null, 200).toString().contains(word));
        assertFalse(send("GET", "/api/users/" + auditor + period, auditor, null, 200).toString().contains(word));
        // Whoever would receive a task's title must read the project: no assignment, assignee or reviewer outside it.
        String outsider = user("Outsider");
        send("POST", tasks(owner, project), owner, Map.of("title", "Per l'Auditor", "assignedToId", auditor), 409);
        send("POST", "/api/assignments", owner, Map.of("taskId", forAuditor, "userId", outsider), 409);
        send("POST", tasks(owner, project) + "/" + forAuditor + "/request-review", owner, Map.of("reviewerId", outsider), 400);
        assertFalse(send("GET", "/api/notifications/unread", outsider, null, 200).toString().contains(word));
        send("GET", "/api/calendar/" + leaver + "/feed.ics?token=sbagliato", null, null, 401);

        // A feed's token opens it, so only its own person reads or renews it.
        send("GET", "/api/users/" + leaver + "/calendar/token", owner, null, 403);
        send("POST", "/api/users/" + leaver + "/calendar/token/regenerate", owner, null, 403);
        send("POST", "/api/calendar/" + leaver + "/rotate-token", owner, null, 403);
        // A route that no longer exists answers 404, not a server error.
        send("GET", "/api/audit/since?since=2000-01-01T00:00:00Z", owner, null, 404);
    }

    @Test
    void aChildRecordIsReachedOnlyThroughItsOwnParent() throws Exception {
        String owner = user("Owner");
        String outsider = user("Outsider");
        String project = project(owner);
        String okrs = "/api/users/%s/projects/%s/okrs";
        String okr = send("POST", okrs.formatted(owner, project), owner, Map.of("objective", "Obiettivo"), 201).get("id").asText();
        String metric = send("POST", okrs.formatted(owner, project) + "/" + okr + "/key-results", owner,
                Map.of("name", "Risultato", "targetValue", 10), 200).get("id").asText();
        send("POST", okrs.formatted(owner, project) + "/" + okr + "/key-results/" + metric + "/achievements", owner,
                Map.of("achievedValue", 3, "recordDate", "2027-01-11T10:00:00", "note", "Nota riservata"), 200);

        // An OKR in their own project does not open someone else's key results.
        String own = project(outsider);
        String ownOkr = send("POST", okrs.formatted(outsider, own), outsider, Map.of("objective", "Mio"), 201).get("id").asText();
        String foreign = okrs.formatted(outsider, own) + "/" + ownOkr + "/key-results/" + metric;
        send("GET", foreign + "/achievements", outsider, null, 404);
        send("PUT", foreign, outsider, Map.of("name", "Cambiato"), 404);
        send("POST", foreign + "/achievements", outsider, Map.of("achievedValue", -1, "recordDate", "2027-01-12T10:00:00"), 404);
        send("DELETE", foreign, outsider, null, 404);
        JsonNode kept = send("GET", okrs.formatted(owner, project) + "/" + okr + "/key-results/" + metric + "/achievements", owner, null, 200);
        assertEquals(1, kept.size());
        assertTrue(send("GET", okrs.formatted(owner, project) + "/" + okr, owner, null, 200).toString().contains("Risultato"));

        // The work breakdown links only tasks of its own project.
        String task = send("POST", tasks(owner, project), owner, Map.of("title", "Riservato"), 201).get("id").asText();
        send("POST", "/api/users/" + outsider + "/projects/" + own + "/wbs", outsider, Map.of("name", "Pacchetto", "taskId", task), 404);
    }

    @Test
    void aModuleSwitchedOffIsClosedOnTheServerAndProfilesSetTheModules() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String budgets = "/api/projects/" + project + "/finance/budgets";
        // A user who never chose has every module.
        JsonNode modules = send("GET", modules(owner), owner, null, 200);
        assertTrue(modules.get("finance").asBoolean());
        assertTrue(modules.get("planning").asBoolean());
        send("GET", budgets, owner, null, 200);

        send("PUT", modules(owner), owner, Map.of("finance", false), 200);
        send("GET", budgets, owner, null, 403);
        send("POST", budgets, owner, Map.of("name", "Budget"), 403);
        // Other modules keep their state; the project and its tasks stay open.
        assertTrue(send("GET", modules(owner), owner, null, 200).get("grants").asBoolean());
        send("GET", tasks(owner, project), owner, null, 200);
        send("PUT", modules(owner), owner, Map.of("finance", true), 200);
        send("GET", budgets, owner, null, 200);

        send("PUT", modules(owner), owner, Map.of("billing", false), 400);
        send("PUT", modules(owner), owner, Map.of("finance", "no"), 400);

        // Choosing a profile copies its modules; an unknown profile changes nothing.
        JsonNode personal = send("PUT", "/api/workspace-profiles/users/" + owner + "/profile", owner, Map.of("profileId", "wp-personal"), 200);
        assertFalse(personal.get("modules").get("finance").asBoolean());
        send("GET", budgets, owner, null, 403);
        send("PUT", "/api/workspace-profiles/users/" + owner + "/profile", owner, Map.of("profileId", "wp-missing"), 404);
        assertFalse(send("GET", modules(owner), owner, null, 200).get("finance").asBoolean());
        send("PUT", "/api/workspace-profiles/users/" + owner + "/profile", owner, Map.of("profileId", "wp-pm"), 200);
        send("GET", budgets, owner, null, 200);
    }

    private static String modules(String user) {
        return "/api/users/" + user + "/modules";
    }

    private static String tasks(String actor, String project) {
        return "/api/users/" + actor + "/projects/" + project + "/tasks";
    }

    private static String members(String actor, String project) {
        return "/api/users/" + actor + "/projects/" + project + "/members";
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "rbac-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Permessi"), 201).get("id").asText();
    }

    private void member(String owner, String project, String member, String role) throws Exception {
        send("POST", members(owner, project), owner, Map.of("userId", member, "role", role), 200);
    }

    /** Uploads a small text file as multipart form data; returns the status. */
    private int upload(String path, String actor) throws Exception {
        String boundary = "rbac" + UUID.randomUUID();
        String form = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"nota.txt\"\r\n"
                + "Content-Type: text/plain\r\n\r\ntesto\r\n--" + boundary + "--\r\n";
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", actor)
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private int importCsv(String path, String actor) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "text/plain")
                .header("X-User-Id", actor).POST(HttpRequest.BodyPublishers.ofString("title\nImportata\n")).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private List<String> titles(String actor, String project) throws Exception {
        List<String> titles = new java.util.ArrayList<>();
        send("GET", tasks(actor, project), actor, null, 200).forEach(t -> titles.add(t.get("title").asText()));
        titles.sort(null);
        return titles;
    }

    private String legacyToken(String user) throws Exception {
        send("PUT", "/api/settings", user, Map.of("theme", "light"), 200);
        return send("POST", "/api/calendar/" + user + "/rotate-token", user, null, 200).get("token").asText();
    }

    /** A body that is not JSON, such as a calendar feed. */
    private String text(String path) throws Exception {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path + ": " + response.body());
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

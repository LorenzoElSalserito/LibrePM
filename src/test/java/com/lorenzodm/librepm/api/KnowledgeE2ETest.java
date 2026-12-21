package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.ProjectDocumentRepository;
import com.lorenzodm.librepm.repository.WikiPageRepository;
import com.lorenzodm.librepm.repository.WikiPageRevisionRepository;
import com.lorenzodm.librepm.service.WikiService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The knowledge of a project on a real SQLite database: wiki pages in a tree with their versions, comparison and
 * restore, the document register and the grant requirements it satisfies, permissions of catalog roles, the
 * visibility of notes, project deletion and the workspace export.
 */
class KnowledgeE2ETest {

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
    void wikiPagesFormATreeAndKeepEveryVersion() throws Exception {
        String owner = user("Titolare");
        String wiki = "/api/projects/" + project(owner, "Wiki") + "/wiki";
        send("POST", wiki, owner, Map.of("content", "senza titolo"), 400);
        send("POST", wiki, owner, Map.of("title", "x".repeat(256)), 400);
        String home = send("POST", wiki, owner, Map.of("title", "Guida del progetto", "content", "# Benvenuti\nriga due"), 200).get("id").asText();
        JsonNode child = send("POST", wiki, owner, Map.of("title", "Procedure", "parentId", home), 200);
        String procedures = child.get("id").asText();
        assertEquals(home, child.get("parentId").asText());
        String grandchild = send("POST", wiki, owner, Map.of("title", "Acquisti", "parentId", procedures), 200).get("id").asText();
        send("POST", wiki, owner, Map.of("title", "Orfana", "parentId", "sconosciuta"), 404);
        send("PUT", wiki + "/" + home, owner, Map.of("parentId", grandchild), 400); // never under one of its own subpages
        send("PUT", wiki + "/" + home, owner, Map.of("parentId", home), 400);

        // Each save names the version it started from: a save from an older one is refused, nothing is overwritten.
        send("PUT", wiki + "/" + home, owner, Map.of("content", "senza base"), 400);
        JsonNode second = send("PUT", wiki + "/" + home, owner, Map.of("content", "# Benvenuti\nriga 2\nriga tre", "baseRevision", 1), 200);
        assertEquals(2, second.get("revision").asInt());
        send("PUT", wiki + "/" + home, owner, Map.of("content", "modifica concorrente", "baseRevision", 1), 409);
        assertEquals("# Benvenuti\nriga 2\nriga tre", send("GET", wiki + "/" + home, owner, null, 200).get("content").asText());
        assertEquals(2, send("PUT", wiki + "/" + home, owner, Map.of("content", "# Benvenuti\nriga 2\nriga tre", "baseRevision", 2), 200)
                .get("revision").asInt(), "a save that changes nothing makes no version");

        JsonNode versions = send("GET", wiki + "/" + home + "/revisions", owner, null, 200);
        assertEquals(List.of(2, 1), List.of(versions.get(0).get("number").asInt(), versions.get(1).get("number").asInt()));
        assertEquals("Titolare", versions.get(0).get("author").asText());
        List<String> lines = new ArrayList<>();
        send("GET", wiki + "/" + home + "/compare?from=1&to=2", owner, null, 200)
                .forEach(l -> lines.add(l.get("type").asText() + ":" + l.get("text").asText()));
        assertEquals(List.of("same:# Benvenuti", "removed:riga due", "added:riga 2", "added:riga tre"), lines);
        send("GET", wiki + "/" + home + "/compare?from=1&to=9", owner, null, 404);

        JsonNode restored = send("POST", wiki + "/" + home + "/revisions/1/restore", owner, Map.of("baseRevision", 2), 200);
        assertEquals(3, restored.get("revision").asInt(), "a restore is a new version");
        assertEquals("# Benvenuti\nriga due", restored.get("content").asText());
        send("POST", wiki + "/" + home + "/revisions/1/restore", owner, Map.of("baseRevision", 2), 409);

        // Order among siblings, then deletion: subpages move up to the deleted page's parent.
        String second2 = send("POST", wiki, owner, Map.of("title", "Contatti", "parentId", home), 200).get("id").asText();
        send("PUT", wiki + "/" + second2, owner, Map.of("position", 0), 200);
        List<String> order = new ArrayList<>();
        send("GET", wiki, owner, null, 200).forEach(p -> {
            if (home.equals(p.path("parentId").asText(null))) order.add(p.get("title").asText());
        });
        assertEquals(List.of("Contatti", "Procedure"), order);
        send("DELETE", wiki + "/" + procedures, owner, null, 204);
        assertEquals(home, send("GET", wiki + "/" + grandchild, owner, null, 200).get("parentId").asText());
        send("GET", wiki + "/" + procedures + "/revisions", owner, null, 404);
        assertTrue(context.getBean(WikiPageRevisionRepository.class).findByPageIdOrderByNumberDesc(procedures).isEmpty());
        send("GET", "/api/projects/" + project(owner, "Altro") + "/wiki/" + home, owner, null, 404);
    }

    @Test
    void comparisonIsLineByLineAndBounded() {
        assertEquals(List.of(Map.of("type", "added", "text", "a")), WikiService.diff(null, "a"));
        assertEquals(List.of(Map.of("type", "same", "text", "a"), Map.of("type", "removed", "text", "b"),
                Map.of("type", "same", "text", "c")), WikiService.diff("a\nb\nc", "a\r\nc"));
        String many = String.join("\n", Collections.nCopies(2_001, "x"));
        String other = String.join("\n", Collections.nCopies(2_001, "y"));
        assertThrows(RuntimeException.class, () -> WikiService.diff(many, other));
        assertEquals(2_003, WikiService.diff("start\n" + many, "begin\n" + many).size(), "equal lines around the change are not compared");
    }

    @Test
    void anApprovedDocumentSatisfiesItsGrantRequirement() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Registro");
        String documents = "/api/projects/" + project + "/documents";
        String grants = "/api/projects/" + project + "/grants";
        String call = send("POST", grants + "/calls", owner, Map.of("title", "Bando cultura"), 200).get("id").asText();
        String requirement = send("POST", grants + "/calls/" + call + "/requirements", owner,
                Map.of("description", "Piano di comunicazione"), 200).get("id").asText();
        String otherProject = project(owner, "Altro bando");
        String otherCall = send("POST", "/api/projects/" + otherProject + "/grants/calls", owner, Map.of("title", "Altro"), 200).get("id").asText();
        String foreign = send("POST", "/api/projects/" + otherProject + "/grants/calls/" + otherCall + "/requirements", owner,
                Map.of("description", "Altrove"), 200).get("id").asText();

        send("POST", documents, owner, Map.of("docType", "PLAN"), 400);
        send("POST", documents, owner, Map.of("title", "Piano", "docType", "MANUALE"), 400);
        send("POST", documents, owner, Map.of("title", "Piano", "status", "FIRMATO"), 400);
        send("POST", documents, owner, Map.of("title", "Piano", "dueDate", "domani"), 400);
        send("POST", documents, owner, Map.of("title", "Piano", "requirementId", foreign), 404);
        send("POST", documents, owner, Map.of("title", "Piano", "ownerId", user("Estraneo")), 404);

        String asset = upload(owner, project, "piano.txt", "Piano di comunicazione v1");
        JsonNode document = send("POST", documents, owner, Map.of("title", "Piano di comunicazione", "docType", "PLAN",
                "versionLabel", "1.0", "ownerId", owner, "dueDate", "2027-05-31", "assetId", asset, "requirementId", requirement), 200);
        String id = document.get("id").asText();
        assertEquals("DRAFT", document.get("status").asText());
        assertEquals("piano.txt", document.get("fileName").asText());
        assertEquals("Titolare", document.get("owner").asText());
        assertEquals("Piano di comunicazione", document.get("requirement").asText());
        assertFalse(document.get("requirementMet").asBoolean(), "a draft satisfies nothing");

        send("PUT", documents + "/" + id, owner, Map.of("status", "IN_REVIEW"), 200);
        JsonNode approved = send("PUT", documents + "/" + id, owner, Map.of("status", "APPROVED"), 200);
        assertTrue(approved.get("requirementMet").asBoolean());
        JsonNode met = null;
        for (JsonNode r : send("GET", grants + "/calls/" + call + "/requirements", owner, null, 200)) {
            if (r.get("id").asText().equals(requirement)) met = r;
        }
        assertNotNull(met);
        assertTrue(met.get("isMet").asBoolean());
        assertEquals("Piano di comunicazione", met.get("evidenceNote").asText());

        // Someone who writes documents but not grants edits the approved document; the requirement stays as it is.
        String member = user("Membro");
        String members = "/api/users/" + owner + "/projects/" + project + "/members";
        send("POST", members, owner, Map.of("userId", member, "role", "EDITOR"), 200);
        send("PATCH", members + "/" + member + "/role", owner, Map.of("systemRoleId", "role-member"), 200);
        assertEquals("2027-06-30", send("PUT", documents + "/" + id, member, Map.of("dueDate", "2027-06-30"), 200).get("dueDate").asText());
        send("PUT", documents + "/" + id, member, Map.of("requirementId", ""), 200);
        send("PUT", documents + "/" + id, member, Map.of("requirementId", requirement), 403);
        send("PUT", documents + "/" + id, owner, Map.of("requirementId", requirement), 200);
        // A requirement unticked by hand stays unticked when the approved document is edited again.
        send("PUT", grants + "/calls/" + call + "/requirements/" + requirement, owner, Map.of("isMet", false), 200);
        send("PUT", documents + "/" + id, member, Map.of("title", "Piano di comunicazione rivisto"), 200);
        boolean ticked = false;
        for (JsonNode r : send("GET", grants + "/calls/" + call + "/requirements", owner, null, 200)) {
            if (r.get("id").asText().equals(requirement)) ticked = r.get("isMet").asBoolean();
        }
        assertFalse(ticked, "editing an approved document does not tick the requirement again");
        send("PUT", grants + "/calls/" + call + "/requirements/" + requirement, owner, Map.of("isMet", true), 200);
        assertTrue(send("PUT", documents + "/" + id, owner, Map.of("status", "SUPERSEDED"), 200).get("requirementMet").asBoolean(),
                "leaving the approved state does not untick the requirement");

        send("DELETE", documents + "/" + id, owner, null, 204);
        assertEquals(0, send("GET", documents, owner, null, 200).size());
        send("PUT", documents + "/" + id, owner, Map.of("status", "DRAFT"), 404);
    }

    @Test
    void catalogRolesDecideWhoReadsAndChangesKnowledge() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Ruoli");
        String wiki = "/api/projects/" + project + "/wiki";
        String documents = "/api/projects/" + project + "/documents";
        String page = send("POST", wiki, owner, Map.of("title", "Pagina"), 200).get("id").asText();
        String call = send("POST", "/api/projects/" + project + "/grants/calls", owner, Map.of("title", "Bando"), 200).get("id").asText();
        String requirement = send("POST", "/api/projects/" + project + "/grants/calls/" + call + "/requirements", owner,
                Map.of("description", "Relazione"), 200).get("id").asText();
        Map<String, String> people = new LinkedHashMap<>();
        for (String role : List.of("role-lead", "role-member", "role-planner", "role-admin", "role-finance-mgr", "role-grant-mgr",
                "role-sponsor-viewer", "role-auditor")) {
            String person = user(role);
            send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", person, "role", "EDITOR"), 200);
            send("PATCH", "/api/users/" + owner + "/projects/" + project + "/members/" + person + "/role", owner, Map.of("systemRoleId", role), 200);
            people.put(role, person);
        }
        for (String role : List.of("role-lead", "role-member", "role-planner", "role-admin", "role-grant-mgr")) {
            send("GET", wiki + "/" + page, people.get(role), null, 200);
            send("POST", wiki, people.get(role), Map.of("title", role), 200);
            send("POST", documents, people.get(role), Map.of("title", role), 200);
        }
        send("GET", documents, people.get("role-finance-mgr"), null, 200);
        send("POST", wiki, people.get("role-finance-mgr"), Map.of("title", "no"), 403);
        for (String role : List.of("role-sponsor-viewer", "role-auditor")) {
            send("GET", wiki, people.get(role), null, 403);
            send("GET", documents, people.get(role), null, 403);
        }
        // Ticking a grant requirement changes the grant: that also needs the grant permission.
        send("POST", documents, people.get("role-member"), Map.of("title", "Relazione", "requirementId", requirement), 403);
        String report = send("POST", documents, people.get("role-grant-mgr"), Map.of("title", "Relazione", "requirementId", requirement), 200)
                .get("id").asText();
        send("PUT", documents + "/" + report, people.get("role-member"), Map.of("status", "APPROVED"), 403);
        send("PUT", documents + "/" + report, people.get("role-member"), Map.of("versionLabel", "2"), 200);
        send("PUT", documents + "/" + report, people.get("role-grant-mgr"), Map.of("status", "APPROVED"), 200);
    }

    @Test
    void notesAreReadOnlyByTheirAudience() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Note riservate");
        String viewer = user("Lettore");
        String editor = user("Redattore");
        String planner = user("Pianificatore");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", editor, "role", "EDITOR"), 200);
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", planner, "role", "EDITOR"), 200);
        send("PATCH", "/api/users/" + owner + "/projects/" + project + "/members/" + planner + "/role", owner, Map.of("systemRoleId", "role-planner"), 200);
        String notes = "/api/projects/" + project + "/notes";
        send("POST", notes, owner, Map.of("title", "Errata", "content", "x", "visibility", "SEGRETA"), 400);
        send("POST", notes, owner, Map.of("title", "Errata", "content", "x", "visibility", "ROLE_RESTRICTED"), 400);
        send("POST", notes, owner, Map.of("title", "Errata", "content", "x", "visibility", "ROLE_RESTRICTED", "restrictedRoles", "[\"role-inesistente\"]"), 400);
        send("POST", notes, owner, Map.of("title", "Errata", "content", "x", "visibility", "ROLE_RESTRICTED", "restrictedRoles", "non json"), 400);
        String open = send("POST", notes, owner, Map.of("title", "Aperta zafferano", "content", "per tutti"), 201).get("id").asText();
        String team = send("POST", notes, owner, Map.of("title", "Squadra zafferano", "content", "solo squadra", "visibility", "PROJECT_MEMBERS"), 201).get("id").asText();
        JsonNode restricted = send("POST", notes, owner, Map.of("title", "Ruoli zafferano", "content", "solo pianificazione",
                "visibility", "ROLE_RESTRICTED", "restrictedRoles", "[\"role-planner\",\"role-planner\"]"), 201);
        String roles = restricted.get("id").asText();
        assertEquals("[\"role-planner\"]", restricted.get("restrictedRoles").asText());

        assertEquals(Set.of(open, team, roles), ids(send("GET", notes, owner, null, 200)), "the author reads their own notes");
        assertEquals(Set.of(open), ids(send("GET", notes, viewer, null, 200)));
        assertEquals(Set.of(open, team), ids(send("GET", notes, editor, null, 200)));
        // A planner writes no notes, so is not in the team, but holds the role the note names.
        assertEquals(Set.of(open, roles), ids(send("GET", notes, planner, null, 200)));
        send("GET", "/api/notes/" + team, viewer, null, 404);
        send("GET", "/api/notes/" + roles, editor, null, 404);
        send("GET", "/api/notes/" + roles + "/revisions", editor, null, 404);
        send("GET", "/api/notes/" + roles, planner, null, 200);
        assertEquals(Set.of(open), ids(send("GET", "/api/notes/feed?scope=ALL", viewer, null, 200)));
        assertEquals(Set.of(open, team), ids(send("GET", "/api/notes/feed?scope=INBOX", editor, null, 200)));
        assertEquals(Set.of(open), ids(search(viewer, "zafferano")));
        assertEquals(Set.of(open, team), ids(search(editor, "zafferano")));
        assertEquals(Set.of(open, roles), ids(search(planner, "zafferano")));

        // Notes linked to the project are listed only to those who read them.
        for (String note : List.of(open, team)) {
            send("POST", "/api/note-links", owner, Map.of("noteId", note, "linkedEntityType", "PROJECT", "linkedEntityId", project), 201);
        }
        Set<String> linked = new HashSet<>();
        send("GET", "/api/note-links/entity/PROJECT/" + project, viewer, null, 200).forEach(l -> linked.add(l.get("noteId").asText()));
        assertEquals(Set.of(open), linked);

        // Opening a note again to everyone drops its roles.
        JsonNode reopened = send("PUT", "/api/notes/" + roles, owner, Map.of("visibility", "ALL"), 200);
        assertTrue(reopened.get("restrictedRoles").isNull());
        send("GET", "/api/notes/" + roles, viewer, null, 200);
    }

    @Test
    void deletingAProjectRemovesItsKnowledgeAndExportCarriesIt() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Esportato con wiki");
        String wiki = "/api/projects/" + project + "/wiki";
        String home = send("POST", wiki, owner, Map.of("title", "Inizio", "content", "uno"), 200).get("id").asText();
        send("PUT", wiki + "/" + home, owner, Map.of("content", "due", "baseRevision", 1), 200);
        send("POST", wiki, owner, Map.of("title", "Sotto", "parentId", home), 200);
        String call = send("POST", "/api/projects/" + project + "/grants/calls", owner, Map.of("title", "Bando"), 200).get("id").asText();
        String requirement = send("POST", "/api/projects/" + project + "/grants/calls/" + call + "/requirements", owner,
                Map.of("description", "Bilancio"), 200).get("id").asText();
        send("POST", "/api/projects/" + project + "/documents", owner, Map.of("title", "Bilancio preventivo", "docType", "REPORT",
                "status", "IN_REVIEW", "requirementId", requirement, "dueDate", "2027-06-30"), 200);

        String other = user("Altro spazio");
        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        send("POST", "/api/users/" + other + "/workspace/import", other, json.convertValue(exported, Map.class), 200);
        String copy = null;
        for (JsonNode p : send("GET", "/api/users/" + other + "/projects", other, null, 200)) {
            if (p.get("name").asText().equals("Esportato con wiki")) copy = p.get("id").asText();
        }
        assertNotNull(copy);
        JsonNode pages = send("GET", "/api/projects/" + copy + "/wiki", other, null, 200);
        assertEquals(2, pages.size());
        String copiedHome = null;
        for (JsonNode p : pages) if (p.get("title").asText().equals("Inizio")) copiedHome = p.get("id").asText();
        assertNotNull(copiedHome);
        for (JsonNode p : pages) if (p.get("title").asText().equals("Sotto")) assertEquals(copiedHome, p.get("parentId").asText());
        JsonNode copiedPage = send("GET", "/api/projects/" + copy + "/wiki/" + copiedHome, other, null, 200);
        assertEquals("due", copiedPage.get("content").asText());
        assertEquals(2, send("GET", "/api/projects/" + copy + "/wiki/" + copiedHome + "/revisions", other, null, 200).size());
        JsonNode copiedDocument = send("GET", "/api/projects/" + copy + "/documents", other, null, 200).get(0);
        assertEquals("IN_REVIEW", copiedDocument.get("status").asText());
        assertEquals("Bilancio", copiedDocument.get("requirement").asText(), "the requirement comes back with the grant");

        send("DELETE", "/api/users/" + owner + "/projects/" + project, owner, null, 204);
        assertTrue(context.getBean(WikiPageRepository.class).findByProjectIdOrderByPositionAsc(project).isEmpty());
        assertTrue(context.getBean(ProjectDocumentRepository.class).findByProjectIdOrderByTitleAsc(project).isEmpty());
        assertTrue(context.getBean(WikiPageRevisionRepository.class).findByPageIdOrderByNumberDesc(home).isEmpty());
    }

    private Set<String> ids(JsonNode list) {
        Set<String> out = new HashSet<>();
        list.forEach(n -> out.add(n.get("id").asText()));
        return out;
    }

    private JsonNode search(String actor, String query) throws Exception {
        return send("GET", "/api/search?types=notes&q=" + URLEncoder.encode(query, StandardCharsets.UTF_8), actor, null, 200).get("notes");
    }

    private String upload(String actor, String project, String name, String content) throws Exception {
        String boundary = "LibrePM-" + UUID.randomUUID();
        String body = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name + "\"\r\n"
                + "Content-Type: text/plain\r\n\r\n" + content + "\r\n--" + boundary + "--\r\n";
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + "/api/projects/" + project + "/assets"))
                .header("X-User-Id", actor).header("Idempotency-Key", UUID.randomUUID().toString())
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        assertTrue(response.statusCode() == 200 || response.statusCode() == 201, response.body());
        return json.readTree(response.body()).get("id").asText();
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "knowledge-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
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

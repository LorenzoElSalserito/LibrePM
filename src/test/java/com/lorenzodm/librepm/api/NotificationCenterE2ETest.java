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
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mentions, watchers, the notification center and the search across every kind of content, on a real SQLite database:
 * who hears of what, only while they read it, and what each role finds.
 */
class NotificationCenterE2ETest {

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
    void aMentionReachesOnlyWhoReadsWhereTheyWereNamed() throws Exception {
        Person owner = person("Titolare");
        Person anna = person("Anna");
        Person bruno = person("Bruno");
        Person outsider = person("Esterno");
        String project = project(owner, "Menzioni");
        member(owner, project, anna, "role-member");
        member(owner, project, bruno, "role-member");
        String notes = "/api/projects/" + project + "/notes";

        // Named in a project note: Anna hears of it; someone outside the project, an e-mail address and the author do not.
        String note = send("POST", notes, owner.id, Map.of("title", "Verbale", "content",
                "Grazie @" + anna.username + ". Copia a @" + outsider.username + ", a scrivi@" + bruno.username
                        + " e a @" + owner.username + "."), 201).get("id").asText();
        JsonNode mention = only(mentions(anna));
        assertEquals("NOTE", mention.get("referenceType").asText());
        assertEquals(note, mention.get("referenceId").asText());
        assertEquals(project, mention.get("projectId").asText());
        assertEquals("Verbale", mention.get("subject").asText());
        assertEquals(owner.id, mention.get("sender").get("id").asText());
        assertEquals(0, mentions(outsider).size());
        assertEquals(0, mentions(bruno).size());
        assertEquals(0, mentions(owner).size());

        // An edit warns only who is newly named.
        send("PUT", "/api/notes/" + note, owner.id, Map.of("content", "Grazie @" + anna.username + " e @" + bruno.username.toUpperCase()), 200);
        assertEquals(1, mentions(anna).size());
        assertEquals(1, mentions(bruno).size());

        // A note for a role the person does not hold stays unknown to them, even when it names them.
        send("POST", notes, owner.id, Map.of("title", "Riservata", "content", "per @" + anna.username,
                "visibility", "ROLE_RESTRICTED", "restrictedRoles", "[\"role-planner\"]"), 201);
        assertEquals(1, mentions(anna).size());

        // A wiki page names people too, and the notice leads to the page.
        String wiki = "/api/projects/" + project + "/wiki";
        String page = send("POST", wiki, owner.id, Map.of("title", "Procedure", "content", "Rivede @" + bruno.username), 200).get("id").asText();
        JsonNode pageMention = mentions(bruno).get(0);
        assertEquals("WIKI_PAGE", pageMention.get("referenceType").asText());
        assertEquals(page, pageMention.get("referenceId").asText());
        send("PUT", wiki + "/" + page, owner.id, Map.of("content", "Rivede @" + bruno.username + " ancora", "baseRevision", 1), 200);
        assertEquals(2, mentions(bruno).size());

        // Who can be named: the active readers of the project, nobody else; outsiders cannot ask.
        Set<String> mentionable = new HashSet<>();
        send("GET", "/api/projects/" + project + "/mentionable", anna.id, null, 200).forEach(p -> mentionable.add(p.get("username").asText()));
        assertEquals(Set.of(owner.username, anna.username, bruno.username), mentionable);
        send("GET", "/api/projects/" + project + "/mentionable", outsider.id, null, 403);
    }

    @Test
    void mentionsNameUsernamesInAnyAlphabetAndOnlyTheExactPerson() throws Exception {
        Person owner = person("Titolare");
        String tag = UUID.randomUUID().toString().substring(0, 6);
        Person jos = named("jos" + tag, "Jos");
        Person jose = named("jos" + tag + "é", "José");
        Person lukasz = named("Łukasz" + tag, "Łukasz");
        Person ghostly = named("Mario Rossi" + tag, "Mario");
        String project = project(owner, "Alfabeti");
        for (Person person : new Person[] {jos, jose, lukasz, ghostly}) member(owner, project, person, "role-member");

        // «@josé…» names José, not Jos; «@łukasz…» names Łukasz whatever the case.
        send("POST", "/api/projects/" + project + "/notes", owner.id, Map.of("title", "Turni",
                "content", "Grazie @" + jose.username + " e @" + lukasz.username.toLowerCase(Locale.ROOT) + "."), 201);
        assertEquals(1, mentions(jose).size());
        assertEquals(1, mentions(lukasz).size());
        assertEquals(0, mentions(jos).size());

        // A username a mention cannot spell (a space inside) is not offered by «Mention».
        Set<String> offered = new HashSet<>();
        send("GET", "/api/projects/" + project + "/mentionable", owner.id, null, 200).forEach(p -> offered.add(p.get("username").asText()));
        assertTrue(offered.containsAll(Set.of(jos.username, jose.username, lukasz.username)), offered.toString());
        assertFalse(offered.contains(ghostly.username));
    }

    @Test
    void theNotificationCenterFiltersMarksAndForgetsWhatThePersonNoLongerReads() throws Exception {
        Person owner = person("Titolare");
        Person carla = person("Carla");
        Person other = person("Altra");
        String first = project(owner, "Primo");
        String second = project(owner, "Secondo");
        member(owner, first, carla, "role-member");
        member(owner, second, carla, "role-member");
        String inFirst = task(owner, first, "Preparare il bilancio", carla.id);
        task(owner, second, "Scrivere la relazione", carla.id);
        send("POST", "/api/projects/" + first + "/notes", owner.id, Map.of("title", "Nota", "content", "@" + carla.username), 201);

        JsonNode all = center(carla, "");
        assertEquals(3, all.get("total").asInt());
        JsonNode assigned = center(carla, "?types=TASK_ASSIGNED&projectId=" + first);
        JsonNode notice = only(assigned.get("items"));
        assertEquals(inFirst, notice.get("referenceId").asText());
        assertEquals("Preparare il bilancio", notice.get("subject").asText());
        assertEquals(2, center(carla, "?types=TASK_ASSIGNED&types=MENTION&projectId=" + first).get("total").asInt());
        send("GET", "/api/notifications?types=INVENTATO", carla.id, null, 400);

        // Read, unread again, deleted: always one's own.
        String id = notice.get("id").asText();
        send("POST", "/api/notifications/" + id + "/read", carla.id, null, 200);
        assertEquals(2, center(carla, "?unread=true").get("total").asInt());
        assertEquals(2, send("GET", "/api/notifications/count", carla.id, null, 200).asInt());
        send("POST", "/api/notifications/" + id + "/unread", carla.id, null, 200);
        assertEquals(3, send("GET", "/api/notifications/count", carla.id, null, 200).asInt());
        send("POST", "/api/notifications/" + id + "/read", other.id, null, 403);
        send("DELETE", "/api/notifications/" + id, other.id, null, 403);
        send("DELETE", "/api/notifications/" + id, carla.id, null, 204);
        send("DELETE", "/api/notifications/" + id, carla.id, null, 404);
        assertEquals(2, center(carla, "").get("total").asInt());
        send("POST", "/api/notifications/read-all", carla.id, null, 200);
        assertEquals(0, send("GET", "/api/notifications/count", carla.id, null, 200).asInt());
        assertEquals(2, center(carla, "").get("total").asInt());

        // Taken off the second project, Carla no longer sees what it was about; its deletion takes the rest away.
        send("DELETE", "/api/users/" + owner.id + "/projects/" + second + "/members/" + carla.id, owner.id, null, 204);
        JsonNode left = center(carla, "");
        assertEquals(1, left.get("total").asInt());
        assertEquals(first, left.get("items").get(0).get("projectId").asText());
        assertFalse(send("GET", "/api/notifications/unread", carla.id, null, 200).toString().contains("Scrivere la relazione"));
        send("DELETE", "/api/users/" + owner.id + "/projects/" + first, owner.id, null, 204);
        assertEquals(0, center(carla, "").get("total").asInt());
    }

    @Test
    void whoFollowsAnItemHearsOfOtherPeoplesChangesWhileTheyReadIt() throws Exception {
        Person owner = person("Titolare");
        Person dario = person("Dario");
        Person finance = person("Finanza");
        Person outsider = person("Esterno");
        String project = project(owner, "Osservatori");
        member(owner, project, dario, "role-member");
        member(owner, project, finance, "role-finance-mgr");
        String taskId = task(owner, project, "Ordinare le sedie", null);
        String watch = "/api/projects/" + project + "/watchers/TASK/" + taskId;

        assertFalse(send("GET", watch, dario.id, null, 200).get("watching").asBoolean());
        JsonNode state = send("PUT", watch, dario.id, null, 200);
        assertTrue(state.get("watching").asBoolean());
        assertEquals(1, state.get("watchers").asInt());
        send("PUT", watch, dario.id, null, 200); // following twice is following once
        send("PUT", watch, owner.id, null, 200);
        assertEquals(2, send("GET", watch, owner.id, null, 200).get("watchers").asInt());
        send("PUT", watch, outsider.id, null, 403);
        send("PUT", "/api/projects/" + project + "/watchers/TASK/sconosciuto", dario.id, null, 404);
        send("PUT", "/api/projects/" + project + "/watchers/BOH/" + taskId, dario.id, null, 404);
        String elsewhere = project(owner, "Altrove");
        send("PUT", "/api/projects/" + elsewhere + "/watchers/TASK/" + taskId, owner.id, null, 404);

        // The owner changes it: Dario hears of it once while the notice is unread, the owner never of their own change.
        String tasks = "/api/users/" + owner.id + "/projects/" + project + "/tasks/" + taskId;
        send("PUT", tasks, owner.id, Map.of("title", "Ordinare le sedie blu"), 200);
        send("PUT", tasks, owner.id, Map.of("description", "dodici"), 200);
        JsonNode watched = only(center(dario, "?types=WATCHED").get("items"));
        assertEquals("TASK", watched.get("referenceType").asText());
        assertEquals("Ordinare le sedie blu", watched.get("subject").asText());
        assertEquals(0, center(owner, "?types=WATCHED").get("total").asInt());
        send("PUT", tasks, owner.id, Map.of("description", "dodici"), 200); // nothing changed, nobody hears of it
        send("POST", "/api/notifications/" + watched.get("id").asText() + "/read", dario.id, null, 200);
        assertEquals(0, center(dario, "?types=WATCHED&unread=true").get("total").asInt());
        send("PUT", tasks, owner.id, Map.of("description", "quindici"), 200);
        assertEquals(2, center(dario, "?types=WATCHED").get("total").asInt());

        // Other kinds: wiki page and document (knowledge), budget (finance) and grant call (grants), each with its permission.
        String page = send("POST", "/api/projects/" + project + "/wiki", owner.id, Map.of("title", "Regole"), 200).get("id").asText();
        send("PUT", "/api/projects/" + project + "/watchers/WIKI_PAGE/" + page, dario.id, null, 200);
        send("PUT", "/api/projects/" + project + "/wiki/" + page, owner.id, Map.of("content", "nuove", "baseRevision", 1), 200);
        String document = send("POST", "/api/projects/" + project + "/documents", owner.id, Map.of("title", "Statuto"), 200).get("id").asText();
        send("PUT", "/api/projects/" + project + "/watchers/DOCUMENT/" + document, dario.id, null, 200);
        send("PUT", "/api/projects/" + project + "/documents/" + document, owner.id, Map.of("status", "IN_REVIEW"), 200);
        String budget = send("POST", "/api/projects/" + project + "/finance/budgets", owner.id, Map.of("name", "Budget 2027"), 200).get("id").asText();
        send("PUT", "/api/projects/" + project + "/watchers/BUDGET/" + budget, dario.id, null, 403);
        send("PUT", "/api/projects/" + project + "/watchers/BUDGET/" + budget, finance.id, null, 200);
        send("POST", "/api/projects/" + project + "/finance/budgets/" + budget + "/lines", owner.id,
                Map.of("description", "Sedie", "plannedAmount", 120), 200);
        String call = send("POST", "/api/projects/" + project + "/grants/calls", owner.id, Map.of("title", "Bando cultura"), 200).get("id").asText();
        send("PUT", "/api/projects/" + project + "/watchers/GRANT_CALL/" + call, finance.id, null, 403);
        send("PUT", "/api/projects/" + project + "/watchers/GRANT_CALL/" + call, owner.id, null, 200);
        send("PUT", "/api/projects/" + project + "/grants/calls/" + call, dario.id, Map.of("issuer", "Regione"), 403);
        Set<String> kinds = new HashSet<>();
        center(dario, "?types=WATCHED").get("items").forEach(n -> kinds.add(n.get("referenceType").asText()));
        assertEquals(Set.of("TASK", "WIKI_PAGE", "DOCUMENT"), kinds);
        assertEquals("Budget 2027", only(center(finance, "?types=WATCHED").get("items")).get("subject").asText());

        // No longer reading the project, Dario hears of nothing; deleting the item ends the following.
        send("PATCH", "/api/users/" + owner.id + "/projects/" + project + "/members/" + dario.id + "/role", owner.id,
                Map.of("systemRoleId", "role-sponsor-viewer"), 200);
        send("POST", "/api/notifications/read-all", dario.id, null, 200);
        send("PUT", tasks, owner.id, Map.of("description", "venti"), 200);
        send("GET", "/api/notifications/count", dario.id, null, 200);
        assertEquals(0, center(dario, "?types=WATCHED&unread=true").get("total").asInt());
        send("DELETE", tasks, owner.id, null, 204);
        send("GET", watch, owner.id, null, 404);
        send("DELETE", "/api/projects/" + project + "/watchers/WIKI_PAGE/" + page, owner.id, null, 200);
        send("DELETE", "/api/projects/" + project + "/wiki/" + page, owner.id, null, 204);
        send("DELETE", "/api/users/" + owner.id + "/projects/" + project, owner.id, null, 204);
    }

    @Test
    void searchFindsEveryKindOfContentOnlyWhereTheRoleReadsIt() throws Exception {
        Person owner = person("Titolare");
        Person member = person("Membro");
        Person finance = person("Finanza");
        Person sponsor = person("Sponsor");
        String project = project(owner, "Ricerca");
        member(owner, project, member, "role-member");
        member(owner, project, finance, "role-finance-mgr");
        member(owner, project, sponsor, "role-sponsor-viewer");
        String word = "Girasole" + UUID.randomUUID().toString().substring(0, 6);
        task(owner, project, word + " compito", null);
        String page = send("POST", "/api/projects/" + project + "/wiki", owner.id, Map.of("title", "Pagina", "content", "testo " + word), 200).get("id").asText();
        String document = send("POST", "/api/projects/" + project + "/documents", owner.id, Map.of("title", word + " statuto"), 200).get("id").asText();
        String meeting = send("POST", "/api/projects/" + project + "/meetings", owner.id, Map.of("title", "Assemblea",
                "description", "parliamo di " + word, "startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T11:00"), 200).get("id").asText();
        String call = send("POST", "/api/projects/" + project + "/grants/calls", owner.id, Map.of("title", "Bando " + word), 200).get("id").asText();
        String stakeholder = send("POST", "/api/projects/" + project + "/stakeholders", owner.id,
                Map.of("name", "Comune", "organization", word + " ente"), 200).get("id").asText();

        JsonNode ownerFinds = search(owner, word);
        assertEquals(Set.of(page), ids(ownerFinds.get("wiki")));
        assertEquals("WIKI_PAGE", ownerFinds.get("wiki").get(0).get("entityType").asText());
        assertEquals(Set.of(document), ids(ownerFinds.get("documents")));
        assertEquals(Set.of(meeting), ids(ownerFinds.get("meetings")));
        assertEquals(Set.of(call), ids(ownerFinds.get("grants")));
        assertEquals(Set.of(stakeholder), ids(ownerFinds.get("stakeholders")));
        assertEquals(1, ownerFinds.get("tasks").size());

        // A member reads knowledge and meetings, not grants or stakeholders; finance likewise; a sponsor reads none of it.
        JsonNode memberFinds = search(member, word);
        assertEquals(1, memberFinds.get("wiki").size());
        assertEquals(1, memberFinds.get("meetings").size());
        assertEquals(0, memberFinds.get("grants").size());
        assertEquals(0, memberFinds.get("stakeholders").size());
        JsonNode financeFinds = search(finance, word);
        assertEquals(1, financeFinds.get("documents").size());
        assertEquals(0, financeFinds.get("grants").size());
        assertTrue(search(sponsor, word).isEmpty());

        // A module switched off closes its results too; the word must be whole and LIKE wildcards are literal.
        send("PUT", "/api/users/" + owner.id + "/modules", owner.id, Map.of("grants", false), 200);
        assertEquals(0, search(owner, word).get("grants").size());
        assertEquals(1, search(owner, word).get("wiki").size());
        assertEquals(0, search(owner, word + "%").get("wiki").size());
        assertEquals(Set.of(page), ids(search(owner, word + "&types=wiki").get("wiki")));
        assertNull(search(owner, word + "&types=wiki").get("meetings"));

        // Letters outside ASCII match regardless of case and accents, as on MariaDB: «Über» by «über», «UBER» or «uber».
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        String walk = send("POST", "/api/projects/" + project + "/wiki", owner.id,
                Map.of("title", "Rundgang Überstädt" + suffix, "content", "Piazza della Città" + suffix), 200).get("id").asText();
        for (String query : new String[] {"überstädt" + suffix, "ÜBERSTÄDT" + suffix.toUpperCase(), "uberstadt" + suffix, "CITTA" + suffix}) {
            assertEquals(Set.of(walk), ids(search(owner, query + "&types=wiki").get("wiki")), query);
        }
    }

    // ---------- helpers

    private record Person(String id, String username) {}

    private JsonNode mentions(Person person) throws Exception {
        return center(person, "?types=MENTION").get("items");
    }

    private JsonNode center(Person person, String query) throws Exception {
        return send("GET", "/api/notifications" + query, person.id, null, 200);
    }

    private JsonNode search(Person person, String query) throws Exception {
        String[] parts = query.split("&", 2);
        return send("GET", "/api/search?q=" + URLEncoder.encode(parts[0], StandardCharsets.UTF_8)
                + (parts.length > 1 ? "&" + parts[1] : ""), person.id, null, 200);
    }

    private static JsonNode only(JsonNode list) {
        assertEquals(1, list.size(), list.toString());
        return list.get(0);
    }

    private static Set<String> ids(JsonNode list) {
        Set<String> ids = new HashSet<>();
        list.forEach(item -> ids.add(item.get("id").asText()));
        return ids;
    }

    private Person person(String label) throws Exception {
        String username = "notif" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String id = send("POST", "/api/users", null, Map.of("username", username, "displayName", label,
                "password", "password123"), 201).get("id").asText();
        return new Person(id, username);
    }

    private Person named(String username, String label) throws Exception {
        String id = send("POST", "/api/users", null, Map.of("username", username, "displayName", label,
                "password", "password123"), 201).get("id").asText();
        return new Person(id, username);
    }

    private String project(Person owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner.id + "/projects", owner.id, Map.of("name", name), 201).get("id").asText();
    }

    private void member(Person owner, String project, Person person, String role) throws Exception {
        String members = "/api/users/" + owner.id + "/projects/" + project + "/members";
        send("POST", members, owner.id, Map.of("userId", person.id, "role", "EDITOR"), 200);
        send("PATCH", members + "/" + person.id + "/role", owner.id, Map.of("systemRoleId", role), 200);
    }

    private String task(Person owner, String project, String title, String assignee) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("title", title));
        if (assignee != null) body.put("assignedToId", assignee);
        return send("POST", "/api/users/" + owner.id + "/projects/" + project + "/tasks", owner.id, body, 201).get("id").asText();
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

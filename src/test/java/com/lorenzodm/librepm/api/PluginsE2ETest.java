package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.PluginProjectRepository;
import com.lorenzodm.librepm.repository.PluginTaskValueRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Declarative plugins end to end: a manifest checked and previewed before installing, installation only with what it
 * adds confirmed, a plugin on only in the projects that turn it on, values checked against their fields and types,
 * a saved list over the project's tasks, upgrades that drop what the new version no longer accepts, and removal with
 * every value. {@link PluginsMariaDbE2ETest} runs the same scenarios on MariaDB.
 */
class PluginsE2ETest {

    static final String PLUGIN = "org.example.volunteer-shifts";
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

    @AfterEach
    void removePlugin() throws Exception {
        HttpResponse<String> response = call("DELETE", "/api/plugins/" + PLUGIN, null, null);
        assertTrue(Set.of(204, 404).contains(response.statusCode()), response.body());
    }

    @Test
    void aManifestIsPreviewedAndInstalledOnlyWithWhatItAddsConfirmed() throws Exception {
        String owner = user("Owner");
        JsonNode bad = send("POST", "/api/plugins/preview", owner, Map.of("manifest", "{\"schema\":1,\"script\":\"x\"}"), 200);
        assertFalse(bad.get("valid").asBoolean());
        assertTrue(strings(bad.get("problems")).contains("script: not part of the manifest"));
        send("POST", "/api/plugins", owner, Map.of("manifest", "{\"schema\":1}", "acknowledged", true), 400);

        JsonNode preview = send("POST", "/api/plugins/preview", owner, Map.of("manifest", sample()), 200);
        assertTrue(preview.get("valid").asBoolean());
        assertEquals(List.of("task_fields", "task_types", "task_views"), strings(preview.at("/plugin/permissions")));
        assertEquals("Volunteer shifts", preview.at("/plugin/name").asText());
        assertFalse(preview.has("installedVersion"));

        send("POST", "/api/plugins", owner, Map.of("manifest", sample()), 400);
        assertEquals(0, send("GET", "/api/plugins", owner, null, 200).size());
        JsonNode installed = send("POST", "/api/plugins", owner, Map.of("manifest", sample(), "acknowledged", true), 201);
        assertEquals("1.0.0", installed.at("/plugin/version").asText());
        assertEquals("Owner", installed.get("installedByName").asText());
        assertEquals(0, installed.at("/usage/projects").asInt());
        send("POST", "/api/plugins", owner, Map.of("manifest", sample(), "acknowledged", true), 409);
        JsonNode list = send("GET", "/api/plugins", owner, null, 200);
        assertEquals(List.of(PLUGIN), list.findValuesAsText("id").stream().filter(PLUGIN::equals).toList());
    }

    @Test
    void aPluginAppliesOnlyWhereTheProjectTurnedItOnAndChecksEveryValue() throws Exception {
        String owner = user("Owner");
        String editor = user("Editor");
        String viewer = user("Viewer");
        String project = project(owner, "Spring fair");
        String other = project(owner, "Other project");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", editor, "role", "EDITOR"), 200);
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        install(owner, sample());
        String shift = task(owner, project, "Entrance, Saturday morning", "MEETING");
        String plain = task(owner, project, "Order the chairs", "TASK");
        String elsewhere = task(owner, other, "Elsewhere", "MEETING");

        JsonNode choices = send("GET", "/api/projects/" + project + "/plugins", owner, null, 200);
        assertFalse(choices.at("/plugins/0/enabled").asBoolean());
        assertTrue(choices.get("canManage").asBoolean());
        assertFalse(send("GET", "/api/projects/" + project + "/plugins", editor, null, 200).get("canManage").asBoolean());
        send("PUT", "/api/projects/" + project + "/tasks/" + shift + "/plugin-values/" + PLUGIN, owner, values(Map.of("@type", "shift")), 400);
        // Only who manages the project turns it on.
        send("PUT", "/api/projects/" + project + "/plugins/" + PLUGIN, editor, Map.of("enabled", true), 403);
        assertTrue(send("PUT", "/api/projects/" + project + "/plugins/" + PLUGIN, owner, Map.of("enabled", true), 200).at("/plugins/0/enabled").asBoolean());

        String path = "/api/projects/" + project + "/tasks/" + shift + "/plugin-values/" + PLUGIN;
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("@type", "shift");
        values.put("shift_date", "2027-05-01");
        values.put("places", 4);
        values.put("area", "entrance");
        values.put("note", "Bring a badge");
        JsonNode stored = send("PUT", path, editor, values(values), 200).get(PLUGIN);
        assertEquals("shift", stored.get("@type").asText());
        assertEquals(4, stored.get("places").asInt());
        assertTrue(stored.get("places").isNumber());
        assertEquals("2027-05-01", stored.get("shift_date").asText());

        // Every value is checked against its field, its type and the task.
        send("PUT", path, editor, values(Map.of("places", 0)), 400);
        send("PUT", path, editor, values(Map.of("places", 2.5)), 400);
        send("PUT", path, editor, values(Map.of("area", "bar")), 400);
        send("PUT", path, editor, values(Map.of("shift_date", "01/05/2027")), 400);
        send("PUT", path, editor, values(Map.of("unknown", "x")), 400);
        send("PUT", path, viewer, values(Map.of("covered", true)), 403);
        String plainPath = "/api/projects/" + project + "/tasks/" + plain + "/plugin-values/" + PLUGIN;
        send("PUT", plainPath, editor, values(Map.of("@type", "shift")), 400);
        send("PUT", plainPath, editor, values(Map.of("places", 3)), 400);
        assertEquals("Ok", send("PUT", plainPath, editor, values(Map.of("note", "Ok")), 200).at("/" + PLUGIN + "/note").asText());
        send("PUT", "/api/projects/" + other + "/tasks/" + elsewhere + "/plugin-values/" + PLUGIN, owner, values(Map.of("note", "x")), 400);
        send("PUT", "/api/projects/" + other + "/tasks/" + shift + "/plugin-values/" + PLUGIN, owner, values(Map.of("note", "x")), 404);

        // Null clears a value; a reader reads them.
        Map<String, Object> clear = new HashMap<>();
        clear.put("note", null);
        assertFalse(send("PUT", path, editor, values(clear), 200).get(PLUGIN).has("note"));
        assertEquals("entrance", send("GET", "/api/projects/" + project + "/tasks/" + shift + "/plugin-values", viewer, null, 200).at("/" + PLUGIN + "/area").asText());

        // The saved list: shifts not done, sorted by date.
        String later = task(owner, project, "Kitchen, Sunday", "MEETING");
        send("PUT", "/api/projects/" + project + "/tasks/" + later + "/plugin-values/" + PLUGIN, owner,
                values(Map.of("@type", "shift", "shift_date", "2027-05-02", "area", "kitchen")), 200);
        String done = task(owner, project, "Done shift", "MEETING");
        send("PUT", "/api/projects/" + project + "/tasks/" + done + "/plugin-values/" + PLUGIN, owner,
                values(Map.of("@type", "shift", "shift_date", "2027-04-01")), 200);
        send("PATCH", "/api/users/" + owner + "/projects/" + project + "/tasks/" + done + "/status", owner, Map.of("statusId", status("DONE")), 200);
        JsonNode view = send("GET", "/api/projects/" + project + "/plugins/" + PLUGIN + "/views/open_shifts", viewer, null, 200);
        assertEquals(List.of("title", "field:shift_date", "field:places", "field:area"), strings(view.at("/view/columns")));
        List<String> titles = new ArrayList<>();
        view.get("rows").forEach(row -> titles.add(row.at("/cells/title").asText()));
        assertEquals(List.of("Entrance, Saturday morning", "Kitchen, Sunday"), titles);
        assertEquals(4, view.at("/rows/0/cells/field:places").asInt());
        assertTrue(view.at("/rows/1/cells/field:places").isNull());

        // Off keeps the values for when it comes back; the project no longer shows them.
        send("PUT", "/api/projects/" + project + "/plugins/" + PLUGIN, owner, Map.of("enabled", false), 200);
        assertFalse(send("GET", "/api/projects/" + project + "/tasks/" + shift + "/plugin-values", owner, null, 200).has(PLUGIN));
        send("GET", "/api/projects/" + project + "/plugins/" + PLUGIN + "/views/open_shifts", owner, null, 404);
        send("PUT", "/api/projects/" + project + "/plugins/" + PLUGIN, owner, Map.of("enabled", true), 200);
        assertEquals(4, send("GET", "/api/projects/" + project + "/tasks/" + shift + "/plugin-values", owner, null, 200).at("/" + PLUGIN + "/places").asInt());
    }

    @Test
    void anUpgradeDropsWhatTheNewVersionNoLongerAcceptsAndRemovalLeavesNothing() throws Exception {
        String owner = user("Owner");
        String project = project(owner, "Autumn market");
        install(owner, sample());
        send("PUT", "/api/projects/" + project + "/plugins/" + PLUGIN, owner, Map.of("enabled", true), 200);
        String shift = task(owner, project, "Stand", "MEETING");
        String path = "/api/projects/" + project + "/tasks/" + shift + "/plugin-values/" + PLUGIN;
        send("PUT", path, owner, values(Map.of("@type", "shift", "places", 30, "area", "kitchen", "note", "Keep")), 200);

        ObjectNode next = (ObjectNode) json.readTree(sample());
        next.put("version", "1.1.0");
        ObjectNode places = (ObjectNode) next.get("fields").get(1);
        places.put("max", 20);
        ((com.fasterxml.jackson.databind.node.ArrayNode) next.get("fields")).remove(2);
        ((com.fasterxml.jackson.databind.node.ArrayNode) next.get("types").get(0).get("fields")).remove(2);
        ((com.fasterxml.jackson.databind.node.ArrayNode) next.get("views").get(0).get("columns")).remove(3);
        JsonNode preview = send("POST", "/api/plugins/preview", owner, Map.of("manifest", next.toString()), 200);
        assertEquals("1.0.0", preview.get("installedVersion").asText());
        assertTrue(preview.get("newer").asBoolean());
        assertEquals(List.of("area"), strings(preview.get("removedFields")));
        install(owner, next.toString());

        JsonNode after = send("GET", "/api/projects/" + project + "/tasks/" + shift + "/plugin-values", owner, null, 200).get(PLUGIN);
        assertFalse(after.has("area"), "the removed field's value goes");
        assertFalse(after.has("places"), "a value the new limits refuse goes");
        assertEquals("Keep", after.get("note").asText());
        assertEquals("shift", after.get("@type").asText());
        ObjectNode older = next.deepCopy();
        older.put("version", "1.0.5");
        send("POST", "/api/plugins", owner, Map.of("manifest", older.toString(), "acknowledged", true), 409);

        JsonNode usage = send("GET", "/api/plugins", owner, null, 200);
        for (JsonNode plugin : usage) {
            if (PLUGIN.equals(plugin.at("/plugin/id").asText())) {
                assertEquals(1, plugin.at("/usage/projects").asInt());
                assertEquals(2, plugin.at("/usage/values").asInt());
            }
        }
        send("DELETE", "/api/plugins/" + PLUGIN, owner, null, 204);
        assertEquals(0, context.getBean(PluginTaskValueRepository.class).countByPluginId(PLUGIN));
        assertEquals(0, context.getBean(PluginProjectRepository.class).countByPluginId(PLUGIN));
        assertFalse(send("GET", "/api/projects/" + project + "/tasks/" + shift + "/plugin-values", owner, null, 200).has(PLUGIN));
        send("DELETE", "/api/plugins/" + PLUGIN, owner, null, 404);
    }

    @Test
    void valuesGoWithTheirTaskAndProject() throws Exception {
        String owner = user("Owner");
        String project = project(owner, "Winter fair");
        install(owner, sample());
        send("PUT", "/api/projects/" + project + "/plugins/" + PLUGIN, owner, Map.of("enabled", true), 200);
        String first = task(owner, project, "First", "TASK");
        String second = task(owner, project, "Second", "TASK");
        for (String task : List.of(first, second)) {
            send("PUT", "/api/projects/" + project + "/tasks/" + task + "/plugin-values/" + PLUGIN, owner, values(Map.of("note", "n")), 200);
        }
        PluginTaskValueRepository repository = context.getBean(PluginTaskValueRepository.class);
        send("DELETE", "/api/users/" + owner + "/projects/" + project + "/tasks/" + first, owner, null, 204);
        assertEquals(0, repository.findByTaskId(first).size());
        assertEquals(1, repository.findByTaskId(second).size());
        send("DELETE", "/api/users/" + owner + "/projects/" + project, owner, null, 204);
        assertEquals(0, repository.findByTaskId(second).size());
        assertEquals(0, context.getBean(PluginProjectRepository.class).findByProjectId(project).size());
    }

    void install(String actor, String manifest) throws Exception {
        send("POST", "/api/plugins", actor, Map.of("manifest", manifest, "acknowledged", true), 201);
    }

    static String sample() throws Exception {
        try (InputStream in = PluginsE2ETest.class.getResourceAsStream("/plugins/volunteer-shifts.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    static Map<String, Object> values(Map<String, Object> values) {
        Map<String, Object> body = new HashMap<>();
        body.put("values", values);
        return body;
    }

    String task(String owner, String project, String title, String type) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", title, "type", type), 201).get("id").asText();
    }

    String status(String category) throws Exception {
        for (JsonNode s : send("GET", "/api/task-statuses", null, null, 200)) {
            if (category.equals(s.get("category").asText())) return s.get("id").asText();
        }
        throw new AssertionError("No status of category " + category);
    }

    String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "plugin-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
    }

    HttpResponse<String> call(String method, String path, String actor, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path)).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        if (actor != null) request.header("X-User-Id", actor);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpResponse<String> response = call(method, path, actor, body);
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }

    static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asText()));
        return out;
    }
}

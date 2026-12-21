package com.lorenzodm.librepm.service.plugin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The plugin manifest is data only, checked whole: every problem reported with its path, nothing unknown let in. */
class PluginManifestsTest {

    final ObjectMapper json = new ObjectMapper();

    static String sample() throws Exception {
        try (InputStream in = PluginManifestsTest.class.getResourceAsStream("/plugins/volunteer-shifts.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    ObjectNode sampleTree() throws Exception {
        return (ObjectNode) json.readTree(sample());
    }

    List<String> problems(ObjectNode manifest) {
        PluginManifests.Result result = PluginManifests.read(manifest.toString());
        assertFalse(result.valid(), "expected a refusal for " + manifest);
        return result.problems();
    }

    @Test
    void theSampleIsReadWithItsFieldsTypesAndViews() throws Exception {
        PluginManifests.Result result = PluginManifests.read(sample());
        assertTrue(result.valid(), result.problems().toString());
        PluginManifest manifest = result.manifest();
        assertEquals("org.example.volunteer-shifts", manifest.id());
        assertEquals(List.of("task_fields", "task_types", "task_views"), manifest.permissions());
        assertEquals(5, manifest.fields().size());
        assertEquals(200, PluginManifests.TEXT_DEFAULT);
        assertEquals(120, manifest.field("note").orElseThrow().maxLength());
        assertTrue(manifest.field("places").orElseThrow().integer());
        assertEquals("MEETING", manifest.type("shift").orElseThrow().baseType());
        assertEquals("Turni aperti", manifest.view("open_shifts").orElseThrow().label().get("it"));
    }

    @Test
    void nothingOutsideTheSchemaGetsIn() throws Exception {
        ObjectNode withScript = sampleTree();
        withScript.put("script", "alert(1)");
        ((ObjectNode) withScript.get("fields").get(0)).put("onChange", "fetch('https://example.org')");
        ((ObjectNode) withScript.get("views").get(0)).put("url", "https://example.org/view");
        List<String> problems = problems(withScript);
        assertTrue(problems.contains("script: not part of the manifest"), problems.toString());
        assertTrue(problems.contains("fields[0].onChange: not part of the manifest"), problems.toString());
        assertTrue(problems.contains("views[0].url: not part of the manifest"), problems.toString());

        assertEquals(List.of("The manifest is not valid JSON (line 1)"), PluginManifests.read("{\"schema\": 1,").problems());
        assertTrue(PluginManifests.read("{\"schema\":1,\"schema\":1}").problems().get(0).startsWith("The manifest is not valid JSON"));
        assertEquals(List.of("The manifest is a JSON object"), PluginManifests.read("[]").problems());
        assertEquals(List.of("The manifest is larger than 64 KiB"), PluginManifests.read("{\"x\":\"" + "a".repeat(70_000) + "\"}").problems());
    }

    @Test
    void permissionsAreExactlyWhatThePluginUses() throws Exception {
        ObjectNode tooFew = sampleTree();
        tooFew.putArray("permissions").add("task_fields");
        assertTrue(problems(tooFew).contains("permissions: declare exactly what the plugin uses: task_fields, task_types, task_views"));

        ObjectNode tooMany = sampleTree();
        tooMany.remove("views");
        tooMany.remove("types");
        assertTrue(problems(tooMany).contains("permissions: declare exactly what the plugin uses: task_fields"));

        ObjectNode unknown = sampleTree();
        ((ArrayNode) unknown.get("permissions")).add("network");
        assertTrue(problems(unknown).contains("permissions: network is not one of task_fields, task_types, task_views"));

        ObjectNode empty = sampleTree();
        empty.remove("fields");
        empty.remove("types");
        empty.remove("views");
        empty.putArray("permissions");
        assertTrue(problems(empty).contains("The plugin adds nothing: declare fields, types or views"));
    }

    @Test
    void identityLabelsAndDefinitionsAreCheckedWithTheirPaths() throws Exception {
        ObjectNode bad = sampleTree();
        bad.put("id", "Volunteer Shifts");
        bad.put("version", "1.0");
        bad.put("name", "Shifts\u0007");
        ObjectNode field = (ObjectNode) bad.get("fields").get(0);
        field.put("key", "Shift-Date");
        field.putObject("label").put("it", "Data").put("xx", "?");
        ObjectNode places = (ObjectNode) bad.get("fields").get(1);
        places.put("min", 10).put("max", 2).put("maxLength", 5);
        ((ObjectNode) bad.get("fields").get(2)).putArray("choices");
        ((ObjectNode) bad.get("fields").get(3)).put("type", "script");
        ObjectNode type = (ObjectNode) bad.get("types").get(0);
        type.put("baseType", "SUMMARY_TASK");
        ((ArrayNode) type.get("fields")).add("missing");
        ObjectNode view = (ObjectNode) bad.get("views").get(0);
        ((ArrayNode) view.get("columns")).add("assignee").add("title");
        ((ObjectNode) view.get("sort")).put("direction", "up");
        ((ArrayNode) bad.get("types")).add(type.deepCopy().put("baseType", "TASK"));

        List<String> problems = problems(bad);
        for (String expected : List.of(
                "id: use a reverse domain name in lowercase, such as org.example.shifts",
                "version: use major.minor.patch, such as 1.0.0",
                "name: contains control characters",
                "fields[0].key: lowercase letters, digits and _, starting with a letter",
                "fields[0].label.xx: not one of the languages en, it, de, es, fr, nl, pl, pt",
                "fields[0].label.en: the English text is required",
                "fields[1].maxLength: only for text fields",
                "fields[1].min: must not exceed max",
                "fields[2].choices: a choice field needs at least one choice",
                "fields[3].type: one of text, number, date, boolean, choice",
                "types[0].baseType: one of the task types, such as TASK, MEETING or DEADLINE",
                "types[0].fields: no field missing",
                "types: shift appears twice",
                "views[0].columns: no column assignee",
                "views[0].columns: title appears twice",
                "views[0].sort.direction: asc or desc")) {
            assertTrue(problems.contains(expected), expected + " not in " + problems);
        }
    }

    @Test
    void valuesAreStoredInTheirCanonicalForm() throws Exception {
        PluginManifest manifest = PluginManifests.read(sample()).manifest();
        PluginManifest.Field places = manifest.field("places").orElseThrow();
        assertEquals("12", Plugins.canonical(places, json.readTree("12.0")));
        assertThrows(RuntimeException.class, () -> Plugins.canonical(places, json.readTree("2.5")));
        assertThrows(RuntimeException.class, () -> Plugins.canonical(places, json.readTree("51")));
        assertThrows(RuntimeException.class, () -> Plugins.canonical(places, json.readTree("\"12\"")));
        assertEquals("2027-05-01", Plugins.canonical(manifest.field("shift_date").orElseThrow(), json.readTree("\"2027-05-01\"")));
        assertThrows(RuntimeException.class, () -> Plugins.canonical(manifest.field("shift_date").orElseThrow(), json.readTree("\"01/05/2027\"")));
        assertEquals("kitchen", Plugins.canonical(manifest.field("area").orElseThrow(), json.readTree("\"kitchen\"")));
        assertThrows(RuntimeException.class, () -> Plugins.canonical(manifest.field("area").orElseThrow(), json.readTree("\"bar\"")));
        assertEquals("true", Plugins.canonical(manifest.field("covered").orElseThrow(), json.readTree("true")));
        assertThrows(RuntimeException.class, () -> Plugins.canonical(manifest.field("note").orElseThrow(), json.readTree("\"" + "x".repeat(121) + "\"")));

        assertTrue(Plugins.newer("1.10.0", "1.9.9"));
        assertFalse(Plugins.newer("1.0.0", "1.0.0"));
        assertFalse(Plugins.newer("0.9.0", "1.0.0"));
    }
}

package com.lorenzodm.librepm.codegen;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The generated Task fixture is a valid API payload, survives a create/read round trip unchanged,
 * and the schema limits are the ones the API enforces.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MetamodelFixtureRoundTripTest {
    private static final Path FIXTURE = Path.of("").toAbsolutePath().resolve(Metamodel.FIXTURE_OUT).resolve("task.json");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void generatedFixtureRoundTripsThroughTheTaskApi() throws Exception {
        String[] scope = userAndProject();
        JsonNode fixture = objectMapper.readTree(Files.readString(FIXTURE));

        String body = mvc.perform(post(tasks(scope)).contentType(MediaType.APPLICATION_JSON).content(fixture.toString()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String taskId = objectMapper.readTree(body).get("id").asText();
        JsonNode stored = objectMapper.readTree(mvc.perform(get(tasks(scope) + "/" + taskId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        fixture.fieldNames().forEachRemaining(name -> {
            if (name.equals("plannedFinish")) return; // derived by the planning engine, checked below
            JsonNode expected = fixture.get(name);
            JsonNode actual = stored.get(name);
            if (expected.isNumber()) assertEquals(expected.asDouble(), actual.asDouble(), 1e-9, name);
            else if (name.equals("plannedStart") || name.equals("reminderDate"))
                assertEquals(expected.asText(), actual.asText().substring(0, expected.asText().length()), name);
            else assertEquals(expected.asText(), actual.asText(), name);
        });
        // The API derives the finish from start + estimated effort (90 minutes in the fixture).
        assertEquals("2026-01-15T11:00:00", stored.get("plannedFinish").asText().substring(0, 19));
    }

    @Test
    void schemaLimitsAreTheLimitsTheApiEnforces() throws Exception {
        String[] scope = userAndProject();
        EntitySchema schema = SchemaLoader.load(Path.of("").toAbsolutePath().resolve("schemas/work_items/task.yaml"));
        for (String field : new String[]{"title", "description", "owner", "notes"}) {
            int limit = schema.field(field).maxLength();
            ObjectNode atLimit = objectMapper.createObjectNode().put("title", "Limit " + field).put(field, "a".repeat(limit));
            String created = mvc.perform(post(tasks(scope)).contentType(MediaType.APPLICATION_JSON).content(atLimit.toString()))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            ObjectNode overLimit = objectMapper.createObjectNode().put("title", "Over " + field).put(field, "a".repeat(limit + 1));
            mvc.perform(post(tasks(scope)).contentType(MediaType.APPLICATION_JSON).content(overLimit.toString()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            String task = tasks(scope) + "/" + objectMapper.readTree(created).get("id").asText();
            mvc.perform(put(task).contentType(MediaType.APPLICATION_JSON).content(atLimit.toString()))
                    .andExpect(status().isOk());
            mvc.perform(put(task).contentType(MediaType.APPLICATION_JSON).content(overLimit.toString()))
                    .andExpect(status().isBadRequest());
        }
    }

    private String[] userAndProject() throws Exception {
        String username = "mm." + UUID.randomUUID().toString().substring(0, 8);
        String user = createdId("/api/users", Map.of("username", username, "email", username + "@example.test",
                "password", "password123", "displayName", username));
        String project = createdId("/api/users/" + user + "/projects",
                Map.of("name", "Metamodel " + username, "visibility", "PERSONAL"));
        return new String[]{user, project};
    }

    private String createdId(String path, Map<String, String> body) throws Exception {
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private static String tasks(String[] scope) {
        return "/api/users/" + scope[0] + "/projects/" + scope[1] + "/tasks";
    }
}

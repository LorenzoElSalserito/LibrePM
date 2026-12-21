package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Closes the code TODOs on template initial status and shared-project analytics through the real API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenCodeTodosE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void templateTasksTakeTheRequestedThenBlueprintThenBuiltInStatus() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ownerId = createUser("tpl." + suffix);
        createStatus("TODO");
        createStatus("REVIEW_" + suffix);
        createStatus("BLOCKED_" + suffix);

        String blueprint = objectMapper.writeValueAsString(Map.of(
                "defaultStatusKey", "REVIEW_" + suffix,
                "phases", List.of(Map.of(
                        "name", "Phase",
                        "tasks", List.of(
                                Map.of("title", "Inherits default"),
                                Map.of("title", "Own status", "statusKey", "BLOCKED_" + suffix))))));
        String templateId = createTemplate("Blueprint " + suffix, blueprint);

        String fromBlueprint = instantiate(ownerId, templateId, Map.of("projectName", "From blueprint " + suffix));
        mvc.perform(get(tasksPath(ownerId, fromBlueprint)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.title == 'Inherits default')].statusName").value(hasItem("REVIEW_" + suffix)))
                .andExpect(jsonPath("$[?(@.title == 'Own status')].statusName").value(hasItem("BLOCKED_" + suffix)))
                .andExpect(jsonPath("$[?(@.title == 'Phase')].statusName").value(hasItem("REVIEW_" + suffix)));

        String fromRequest = instantiate(ownerId, templateId,
                Map.of("projectName", "From request " + suffix, "initialStatus", "todo"));
        mvc.perform(get(tasksPath(ownerId, fromRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.title == 'Inherits default')].statusName").value(hasItem("TODO")))
                .andExpect(jsonPath("$[?(@.title == 'Own status')].statusName").value(hasItem("BLOCKED_" + suffix)));

        String plainTemplate = createTemplate("Plain " + suffix, objectMapper.writeValueAsString(Map.of(
                "phases", List.of(Map.of("name", "Only", "tasks", List.of(Map.of("title", "Plain task")))))));
        String fromDefault = instantiate(ownerId, plainTemplate, Map.of("projectName", "Built-in " + suffix));
        mvc.perform(get(tasksPath(ownerId, fromDefault)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].statusName").value(everyItem(is("TODO"))));
    }

    @Test
    void unknownInitialStatusIsRejectedWithoutCreatingTheProject() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ownerId = createUser("tplbad." + suffix);
        String templateId = createTemplate("Rejecting " + suffix, objectMapper.writeValueAsString(Map.of(
                "phases", List.of(Map.of("name", "P", "tasks", List.of(Map.of("title", "T")))))));
        String projectName = "Must not exist " + suffix;

        mvc.perform(post("/api/users/" + ownerId + "/projects/from-template/" + templateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("projectName", projectName, "initialStatus", "NOPE_" + suffix))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("NOPE_" + suffix)));

        mvc.perform(get("/api/users/" + ownerId + "/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", not(hasItem(projectName))));
    }

    @Test
    void unknownInitialStatusIsRejectedEvenWhenTheBlueprintIsEmpty() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ownerId = createUser("tplempty." + suffix);
        String templateId = createTemplate("Empty " + suffix, "{}");
        String projectName = "Empty must not exist " + suffix;

        mvc.perform(post("/api/users/" + ownerId + "/projects/from-template/" + templateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("projectName", projectName, "initialStatus", "NOPE_" + suffix))))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/users/" + ownerId + "/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", not(hasItem(projectName))));
    }

    @Test
    void unknownBlueprintStatusKeysFallBackInsteadOfBlockingTheTemplate() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ownerId = createUser("tplghost." + suffix);
        createStatus("TODO");
        String templateId = createTemplate("Ghost " + suffix, objectMapper.writeValueAsString(Map.of(
                "defaultStatusKey", "GHOST_" + suffix,
                "phases", List.of(Map.of("name", "Phase",
                        "tasks", List.of(Map.of("title", "Ghost task", "statusKey", "GHOST_TASK_" + suffix)))))));

        String projectId = instantiate(ownerId, templateId, Map.of("projectName", "Ghost " + suffix));
        mvc.perform(get(tasksPath(ownerId, projectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].statusName").value(everyItem(is("TODO"))));
    }

    @Test
    void estimatesAnalyticsIncludeSharedProjectsAndRespectMembership() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ownerId = createUser("ana.owner." + suffix);
        String memberId = createUser("ana.member." + suffix);
        String outsiderId = createUser("ana.out." + suffix);
        String projectId = createProject(ownerId, "Shared analytics " + suffix);
        createTask(ownerId, projectId, "Estimated " + suffix, 60, 90);

        mvc.perform(post("/api/users/" + ownerId + "/projects/" + projectId + "/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", memberId, "role", "VIEWER"))))
                .andExpect(status().isOk());

        mvc.perform(get("/api/users/" + memberId + "/analytics/estimates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectAnalytics[*].projectId", hasItem(projectId)));
        mvc.perform(get("/api/users/" + memberId + "/analytics/estimates").param("projectId", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectAnalytics", hasSize(1)))
                .andExpect(jsonPath("$.projectAnalytics[0].totalTasksWithEstimates").value(1));

        mvc.perform(get("/api/users/" + outsiderId + "/analytics/estimates").param("projectId", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectAnalytics", hasSize(0)));
        mvc.perform(get("/api/users/" + outsiderId + "/analytics/estimates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectAnalytics[*].projectId", not(hasItem(projectId))));
    }

    private String createUser(String username) throws Exception {
        MvcResult result = mvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "username", username,
                                "email", username + "@example.test",
                                "password", "password123",
                                "displayName", username))))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    private void createStatus(String name) throws Exception {
        MvcResult existing = mvc.perform(get("/api/task-statuses")).andExpect(status().isOk()).andReturn();
        for (JsonNode node : objectMapper.readTree(existing.getResponse().getContentAsString())) {
            if (name.equalsIgnoreCase(node.get("name").asText())) return;
        }
        mvc.perform(post("/api/task-statuses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name))))
                .andExpect(status().is2xxSuccessful());
    }

    private String createTemplate(String name, String structureJson) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("structureJson", structureJson);
        MvcResult result = mvc.perform(post("/api/templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    private String instantiate(String userId, String templateId, Map<String, Object> body) throws Exception {
        MvcResult result = mvc.perform(post("/api/users/" + userId + "/projects/from-template/" + templateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    private String createProject(String ownerId, String name) throws Exception {
        MvcResult result = mvc.perform(post("/api/users/" + ownerId + "/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "visibility", "PERSONAL"))))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    private void createTask(String userId, String projectId, String title, int estimated, int actual) throws Exception {
        mvc.perform(post(tasksPath(userId, projectId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", title, "estimatedEffort", estimated, "actualEffort", actual))))
                .andExpect(status().isCreated());
    }

    private String tasksPath(String userId, String projectId) {
        return "/api/users/" + userId + "/projects/" + projectId + "/tasks";
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String idFrom(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}

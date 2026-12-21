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
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sprint 02 through the real API: subprojects, project status, lifecycle stage, archive and restore,
 * and their round trip through the workspace export.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProjectHierarchyE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void subprojectCarriesItsParentStatusAndLifecycleStage() throws Exception {
        String userId = createUser("hier");
        String parentId = createProject(userId, Map.of("name", "Programme"));
        String childId = createProject(userId, Map.of("name", "Work package", "parentProjectId", parentId,
                "status", "at_risk", "lifecycleStage", "PLANNING"));

        mvc.perform(get(projectPath(userId, childId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentProjectId").value(parentId))
                .andExpect(jsonPath("$.status").value("AT_RISK"))
                .andExpect(jsonPath("$.lifecycleStage").value("PLANNING"));
        mvc.perform(get(projectPath(userId, parentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentProjectId").value(nullValue()))
                .andExpect(jsonPath("$.status").value(nullValue()))
                .andExpect(jsonPath("$.lifecycleStage").value(nullValue()));
    }

    @Test
    void unknownStatusOrStageIsRejectedBeforeAnyProjectIsCreated() throws Exception {
        String userId = createUser("enum");
        mvc.perform(post(projectsPath(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Bad status", "status", "GREEN"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post(projectsPath(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Bad stage", "lifecycleStage", "ARCHIVED"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post(projectsPath(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Bad parent", "parentProjectId", "missing-project"))))
                .andExpect(status().isNotFound());
        assertEquals(0, list(userId, null).size());
    }

    @Test
    void updateMovesClearsAndRejectsCycles() throws Exception {
        String userId = createUser("cycle");
        String rootId = createProject(userId, Map.of("name", "Root"));
        String middleId = createProject(userId, Map.of("name", "Middle", "parentProjectId", rootId));
        String leafId = createProject(userId, Map.of("name", "Leaf", "parentProjectId", middleId, "status", "ON_TRACK"));

        update(userId, rootId, Map.of("parentProjectId", leafId)).andExpect(status().isBadRequest());
        update(userId, rootId, Map.of("parentProjectId", rootId)).andExpect(status().isBadRequest());
        mvc.perform(get(projectPath(userId, rootId))).andExpect(jsonPath("$.parentProjectId").value(nullValue()));

        // Null leaves the values alone; an empty string clears them.
        update(userId, leafId, Map.of("name", "Leaf renamed")).andExpect(status().isOk())
                .andExpect(jsonPath("$.parentProjectId").value(middleId))
                .andExpect(jsonPath("$.status").value("ON_TRACK"));
        update(userId, leafId, Map.of("parentProjectId", rootId, "status", "paused", "lifecycleStage", "closing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentProjectId").value(rootId))
                .andExpect(jsonPath("$.status").value("PAUSED"))
                .andExpect(jsonPath("$.lifecycleStage").value("CLOSING"));
        update(userId, leafId, Map.of("parentProjectId", "", "status", "", "lifecycleStage", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentProjectId").value(nullValue()))
                .andExpect(jsonPath("$.status").value(nullValue()))
                .andExpect(jsonPath("$.lifecycleStage").value(nullValue()));
        update(userId, leafId, Map.of("status", "DONE", "name", "Must not be saved")).andExpect(status().isBadRequest());
        mvc.perform(get(projectPath(userId, leafId))).andExpect(jsonPath("$.name").value("Leaf renamed"));
    }

    @Test
    void onlyEditorsOfTheParentMayNestUnderIt() throws Exception {
        String ownerId = createUser("owner");
        String viewerId = createUser("viewer");
        String parentId = createProject(ownerId, Map.of("name", "Shared parent"));
        mvc.perform(post(projectPath(ownerId, parentId) + "/members").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", viewerId, "role", "VIEWER"))))
                .andExpect(status().isOk());

        mvc.perform(post(projectsPath(viewerId)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Viewer child", "parentProjectId", parentId))))
                .andExpect(status().isForbidden());
        String outsiderId = createUser("outsider");
        mvc.perform(post(projectsPath(outsiderId)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Outsider child", "parentProjectId", parentId))))
                .andExpect(status().isForbidden());
        assertEquals(0, list(viewerId, null).stream().filter(p -> p.get("name").asText().endsWith("child")).count());
    }

    @Test
    void anEditorOfTheSubprojectOnlySavesItButCannotMoveItWithoutRightsOnTheTarget() throws Exception {
        String ownerId = createUser("lead");
        String partnerId = createUser("partner");
        String parentId = createProject(ownerId, Map.of("name", "Consortium"));
        String otherId = createProject(ownerId, Map.of("name", "Other programme"));
        String childId = createProject(ownerId, Map.of("name", "Work package", "parentProjectId", parentId));
        mvc.perform(post(projectPath(ownerId, childId) + "/members").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", partnerId, "role", "EDITOR"))))
                .andExpect(status().isOk());

        // Re-sending the current parent is not a move: the partner needs no rights on the parent.
        update(partnerId, childId, Map.of("parentProjectId", parentId, "status", "AT_RISK", "name", "Work package 1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AT_RISK"))
                .andExpect(jsonPath("$.parentProjectId").value(parentId));
        update(partnerId, childId, Map.of("description", "Partner notes")).andExpect(status().isOk());
        // A real move still needs rights on the new parent.
        update(partnerId, childId, Map.of("parentProjectId", otherId)).andExpect(status().isForbidden());
        mvc.perform(get(projectPath(ownerId, childId))).andExpect(jsonPath("$.parentProjectId").value(parentId));
    }

    @Test
    void viewersCannotArchiveOrRestore() throws Exception {
        String ownerId = createUser("arch.owner");
        String viewerId = createUser("arch.viewer");
        String projectId = createProject(ownerId, Map.of("name", "Read only for viewers"));
        mvc.perform(post(projectPath(ownerId, projectId) + "/members").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("userId", viewerId, "role", "VIEWER"))))
                .andExpect(status().isOk());
        mvc.perform(patch(projectPath(viewerId, projectId) + "/archived").param("archived", "true"))
                .andExpect(status().isForbidden());
        mvc.perform(get(projectPath(ownerId, projectId))).andExpect(jsonPath("$.archived").value(false));
    }

    @Test
    void archiveRestoreAndDeleteKeepSubprojects() throws Exception {
        String userId = createUser("archive");
        String parentId = createProject(userId, Map.of("name", "Parent"));
        String childId = createProject(userId, Map.of("name", "Child", "parentProjectId", parentId));

        mvc.perform(patch(projectPath(userId, parentId) + "/archived").param("archived", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(true));
        mvc.perform(get(projectsPath(userId)).param("archived", "false"))
                .andExpect(jsonPath("$[*].id", not(hasItem(parentId))))
                .andExpect(jsonPath("$[*].id", hasItem(childId)));
        mvc.perform(get(projectsPath(userId)).param("archived", "true"))
                .andExpect(jsonPath("$[*].id", hasItem(parentId)));
        mvc.perform(patch(projectPath(userId, parentId) + "/archived").param("archived", "false"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(false));
        mvc.perform(get(projectPath(userId, childId))).andExpect(jsonPath("$.parentProjectId").value(parentId));

        mvc.perform(delete(projectPath(userId, parentId))).andExpect(status().isNoContent());
        mvc.perform(get(projectPath(userId, childId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentProjectId").value(nullValue()));
    }

    @Test
    void workspaceExportKeepsHierarchyStatusAndStage() throws Exception {
        String sourceId = createUser("export");
        String parentId = createProject(sourceId, Map.of("name", "Exported parent", "lifecycleStage", "EXECUTION"));
        createProject(sourceId, Map.of("name", "Exported child", "parentProjectId", parentId, "status", "OFF_TRACK"));
        MvcResult exported = mvc.perform(get("/api/users/" + sourceId + "/workspace/export"))
                .andExpect(status().isOk()).andReturn();

        String targetId = createUser("import");
        mvc.perform(post("/api/users/" + targetId + "/workspace/import").contentType(MediaType.APPLICATION_JSON)
                        .content(exported.getResponse().getContentAsString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projects").value(2));

        Map<String, JsonNode> byName = new HashMap<>();
        list(targetId, null).forEach(p -> byName.put(p.get("name").asText(), p));
        JsonNode parent = byName.get("Exported parent");
        JsonNode child = byName.get("Exported child");
        assertEquals("EXECUTION", parent.get("lifecycleStage").asText());
        assertEquals("OFF_TRACK", child.get("status").asText());
        assertEquals(parent.get("id").asText(), child.get("parentProjectId").asText());
    }

    private ResultActions update(String userId, String projectId, Map<String, Object> body) throws Exception {
        return mvc.perform(put(projectPath(userId, projectId)).contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private List<JsonNode> list(String userId, Boolean archived) throws Exception {
        var request = get(projectsPath(userId));
        if (archived != null) request.param("archived", archived.toString());
        JsonNode body = objectMapper.readTree(mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        List<JsonNode> result = new ArrayList<>();
        body.forEach(result::add);
        return result;
    }

    private String createUser(String prefix) throws Exception {
        String username = prefix + "." + UUID.randomUUID().toString().substring(0, 8);
        MvcResult result = mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "email", username + "@example.test",
                                "password", "password123", "displayName", username))))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    private String createProject(String userId, Map<String, Object> body) throws Exception {
        MvcResult result = mvc.perform(post(projectsPath(userId)).contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return idFrom(result);
    }

    private String projectsPath(String userId) {
        return "/api/users/" + userId + "/projects";
    }

    private String projectPath(String userId, String projectId) {
        return projectsPath(userId) + "/" + projectId;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String idFrom(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}

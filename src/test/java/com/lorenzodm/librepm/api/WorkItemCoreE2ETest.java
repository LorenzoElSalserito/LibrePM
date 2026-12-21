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
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sprint 03 through the real API: task types (bug, feature, milestone), relations between tasks,
 * comments and the activity log.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkItemCoreE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void tasksBugsAndMilestonesShareOneEntityAndUnknownTypesAreRejected() throws Exception {
        String userId = createUser("types");
        String projectId = createProject(userId, "Release 1");

        for (String type : List.of("TASK", "BUG", "FEATURE", "MILESTONE")) {
            String taskId = createTask(userId, projectId, Map.of("title", "A " + type, "type", type));
            mvc.perform(get(taskPath(userId, projectId, taskId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.type").value(type));
        }
        mvc.perform(post(tasksPath(userId, projectId)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Typo", "type", "BUGG"))))
                .andExpect(status().isBadRequest());
        assertFalse(titles(userId, projectId).contains("Typo"), "an unknown type must not create a task");

        String bugId = createTask(userId, projectId, Map.of("title", "Crash on save", "type", "BUG"));
        update(userId, projectId, bugId, Map.of("type", "WHATEVER", "title", "Must not be saved"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(taskPath(userId, projectId, bugId)))
                .andExpect(jsonPath("$.type").value("BUG"))
                .andExpect(jsonPath("$.title").value("Crash on save"));
    }

    @Test
    void relationsReadFromBothSidesAndRejectSelfDuplicatesAndUnknownTypes() throws Exception {
        String userId = createUser("rel");
        String projectId = createProject(userId, "Support");
        String original = createTask(userId, projectId, Map.of("title", "Login slow", "type", "BUG"));
        String duplicate = createTask(userId, projectId, Map.of("title", "Login takes ages", "type", "BUG"));
        String feature = createTask(userId, projectId, Map.of("title", "Session cache", "type", "FEATURE"));

        String duplicateRelation = relate(userId, projectId, duplicate, original, "DUPLICATES").andExpect(status().isCreated())
                .andExpect(jsonPath("$.direction").value("OUTGOING"))
                .andExpect(jsonPath("$.taskTitle").value("Login slow"))
                .andReturn().getResponse().getContentAsString();
        relate(userId, projectId, original, feature, "relates").andExpect(status().isCreated());

        mvc.perform(get(relationsPath(userId, projectId, original)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].type").value("DUPLICATES"))
                .andExpect(jsonPath("$[0].direction").value("INCOMING"))
                .andExpect(jsonPath("$[0].taskTitle").value("Login takes ages"))
                .andExpect(jsonPath("$[1].type").value("RELATES"))
                .andExpect(jsonPath("$[1].taskTitle").value("Session cache"));
        mvc.perform(get(relationsPath(userId, projectId, feature)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].taskTitle").value("Login slow"));

        relate(userId, projectId, original, original, "RELATES").andExpect(status().isBadRequest());
        relate(userId, projectId, feature, original, "RELATES").andExpect(status().isConflict());
        relate(userId, projectId, duplicate, original, "DUPLICATES").andExpect(status().isConflict());
        relate(userId, projectId, duplicate, feature, "CAUSED_BY").andExpect(status().isBadRequest());
        relate(userId, projectId, duplicate, UUID.randomUUID().toString(), "RELATES").andExpect(status().isNotFound());

        String relationId = objectMapper.readTree(duplicateRelation).get("id").asText();
        mvc.perform(delete(relationsPath(userId, projectId, original) + "/" + relationId)).andExpect(status().isNoContent());
        mvc.perform(get(relationsPath(userId, projectId, duplicate))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void relationsToTasksTheUserCannotReadAreNeitherCreatedNorListed() throws Exception {
        String alice = createUser("alice");
        String bob = createUser("bob");
        String aliceProject = createProject(alice, "Alice only");
        String bobProject = createProject(bob, "Bob only");
        String aliceTask = createTask(alice, aliceProject, Map.of("title", "Private A"));
        String bobTask = createTask(bob, bobProject, Map.of("title", "Private B"));

        relate(bob, bobProject, bobTask, aliceTask, "RELATES").andExpect(status().isForbidden());
        mvc.perform(get(relationsPath(bob, bobProject, bobTask))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void activityRecordsFieldChangesCommentsRelationsAndBlockersWithAuthor() throws Exception {
        String userId = createUser("act");
        String projectId = createProject(userId, "Activity");
        String taskId = createTask(userId, projectId, Map.of("title", "Write report", "type", "TASK"));
        String other = createTask(userId, projectId, Map.of("title", "Collect data"));

        update(userId, projectId, taskId, Map.of("title", "Write final report", "type", "FEATURE",
                "description", "Secret draft text")).andExpect(status().isOk());
        update(userId, projectId, taskId, Map.of("title", "Write final report")).andExpect(status().isOk());
        mvc.perform(post("/api/tasks/" + taskId + "/notes").header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Kick-off", "content", "Starting today"))))
                .andExpect(status().isCreated());
        relate(userId, projectId, taskId, other, "RELATES").andExpect(status().isCreated());
        mvc.perform(post(taskPath(userId, projectId, taskId) + "/blockers").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("blockerTaskId", other))))
                .andExpect(status().isOk());

        List<JsonNode> activity = activity(userId, projectId, taskId);
        List<String> actions = activity.stream().map(e -> e.get("action").asText()).toList();
        // Newest first; the second update changed nothing and adds no entry.
        assertEquals(List.of("RELATION_ADDED", "RELATION_ADDED", "COMMENTED", "UPDATED", "UPDATED", "UPDATED", "CREATED"), actions);
        assertTrue(activity.stream().allMatch(e -> userId.equals(e.get("actorId").asText())
                && e.get("actorName").asText().startsWith("act.")));

        JsonNode title = field(activity, "title");
        assertEquals("Write report", title.get("oldValue").asText());
        assertEquals("Write final report", title.get("newValue").asText());
        JsonNode type = field(activity, "type");
        assertEquals("TASK", type.get("oldValue").asText());
        assertEquals("FEATURE", type.get("newValue").asText());
        JsonNode description = field(activity, "description");
        assertFalse(description.has("newValue"), "the description text must not be copied into the log");

        assertEquals("BLOCKED_BY", activity.get(0).get("details").get("relation").asText());
        assertEquals("RELATES", activity.get(1).get("details").get("relation").asText());
        assertEquals("Kick-off", activity.get(2).get("details").get("title").asText());
        // The other side sees the same relation and blocker from its point of view.
        List<String> otherRelations = activity(userId, projectId, other).stream()
                .filter(e -> "RELATION_ADDED".equals(e.get("action").asText()))
                .map(e -> e.get("details").get("relation").asText()).toList();
        assertEquals(List.of("BLOCKS", "RELATES"), otherRelations);
    }

    @Test
    void activityIsReadableOnlyByProjectMembers() throws Exception {
        String owner = createUser("own");
        String stranger = createUser("str");
        String projectId = createProject(owner, "Closed");
        String taskId = createTask(owner, projectId, Map.of("title", "Hidden"));
        mvc.perform(get(taskPath(stranger, projectId, taskId) + "/activity"))
                .andExpect(result -> assertTrue(result.getResponse().getStatus() >= 400));
    }

    private ResultActions relate(String userId, String projectId, String taskId, String targetId, String type) throws Exception {
        return mvc.perform(post(relationsPath(userId, projectId, taskId)).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("targetTaskId", targetId, "type", type))));
    }

    private ResultActions update(String userId, String projectId, String taskId, Map<String, Object> body) throws Exception {
        return mvc.perform(put(taskPath(userId, projectId, taskId)).contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private List<JsonNode> activity(String userId, String projectId, String taskId) throws Exception {
        return array(mvc.perform(get(taskPath(userId, projectId, taskId) + "/activity")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private static JsonNode field(List<JsonNode> activity, String name) {
        return activity.stream().map(e -> e.get("details"))
                .filter(d -> name.equals(d.path("field").asText())).findFirst().orElseThrow();
    }

    private List<String> titles(String userId, String projectId) throws Exception {
        return array(mvc.perform(get(tasksPath(userId, projectId))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).stream().map(t -> t.get("title").asText()).toList();
    }

    private List<JsonNode> array(String body) throws Exception {
        List<JsonNode> result = new ArrayList<>();
        objectMapper.readTree(body).forEach(result::add);
        return result;
    }

    private String createUser(String prefix) throws Exception {
        String username = prefix + "." + UUID.randomUUID().toString().substring(0, 8);
        return id(mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "email", username + "@example.test",
                                "password", "password123", "displayName", username))))
                .andExpect(status().isCreated()));
    }

    private String createProject(String userId, String name) throws Exception {
        return id(mvc.perform(post("/api/users/" + userId + "/projects").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", name)))).andExpect(status().isCreated()));
    }

    private String createTask(String userId, String projectId, Map<String, Object> body) throws Exception {
        return id(mvc.perform(post(tasksPath(userId, projectId)).contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated()));
    }

    private static String tasksPath(String userId, String projectId) {
        return "/api/users/" + userId + "/projects/" + projectId + "/tasks";
    }

    private static String taskPath(String userId, String projectId, String taskId) {
        return tasksPath(userId, projectId) + "/" + taskId;
    }

    private static String relationsPath(String userId, String projectId, String taskId) {
        return taskPath(userId, projectId, taskId) + "/relations";
    }

    private String id(ResultActions actions) throws Exception {
        return objectMapper.readTree(actions.andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}

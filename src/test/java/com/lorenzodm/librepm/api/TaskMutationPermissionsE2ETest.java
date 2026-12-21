package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskMutationPermissionsE2ETest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;

    @Test
    void viewerCannotBypassTaskWriteThroughAlternativeMutationsOrMoves() throws Exception {
        String owner = user("Owner");
        String viewer = user("Viewer");
        String stranger = user("Stranger");
        String project = project(owner);
        member(owner, project, viewer, "VIEWER");
        String tasks = tasks(owner, project);
        JsonNode original = send(post(tasks), owner, Map.of("title", "Protected", "sortOrder", 7,
                "assignedToId", viewer, "phaseId", "", "deliverableId", "", "stakeholderId", ""), 201);
        for (String field : List.of("phaseId", "deliverableId", "stakeholderId")) assertTrue(original.get(field).isNull(), field);
        String task = original.get("id").asText();
        String blocker = send(post(tasks), owner, Map.of("title", "Blocker", "sortOrder", 8), 201).get("id").asText();
        send(post(tasks + "/" + task + "/blockers"), owner, Map.of("blockerTaskId", blocker), 200);
        int auditBefore = count("SELECT COUNT(*) FROM audit_events WHERE entity_id = ?", task);
        int historyBefore = count("SELECT COUNT(*) FROM task_status_history WHERE task_id = ?", task);
        String viewerTasks = tasks(viewer, project);
        send(patch(viewerTasks + "/" + task + "/status"), viewer, Map.of("statusId", original.get("statusId").asText()), 403);
        send(patch(viewerTasks + "/" + task + "/archived?archived=true"), viewer, null, 403);
        send(delete(viewerTasks + "/" + task), viewer, null, 403);
        send(put(viewerTasks + "/reorder"), viewer, List.of(blocker, task), 403);
        send(post(viewerTasks + "/" + blocker + "/blockers"), viewer, Map.of("blockerTaskId", task), 403);
        send(delete(viewerTasks + "/" + task + "/blockers/" + blocker), viewer, null, 403);

        String privateProject = project(stranger);
        String privateTask = send(post(tasks(stranger, privateProject)), stranger, Map.of("title", "Private"), 201).get("id").asText();
        send(post(tasks + "/" + task + "/blockers"), owner, Map.of("blockerTaskId", privateTask), 404);
        send(delete(tasks + "/" + task + "/blockers/" + privateTask), owner, null, 404);

        String destination = project(viewer);
        member(viewer, destination, owner, "VIEWER");
        // Assignee owns the destination but cannot write the source project.
        send(put("/api/users/" + viewer + "/inbox/" + task + "/move-to-project"), viewer,
                Map.of("projectId", destination), 403);
        // Existing assignee ownership remains stricter than the project's write permission.
        send(put("/api/users/" + owner + "/inbox/" + task + "/move-to-project"), owner,
                Map.of("projectId", project), 403);
        String inbox = "/api/users/" + owner + "/inbox";
        JsonNode inboxTask = send(post(inbox), owner, Map.of("title", "Inbox protected"), 201);
        String inboxTaskId = inboxTask.get("id").asText();
        String inboxProject = inboxTask.get("projectId").asText();
        // Source is writable; destination is read-only.
        send(put(inbox + "/" + inboxTaskId + "/move-to-project"), owner, Map.of("projectId", destination), 403);
        JsonNode retainedInbox = send(get(tasks(owner, inboxProject) + "/" + inboxTaskId), owner, null, 200);
        assertEquals(inboxProject, retainedInbox.get("projectId").asText());
        assertTrue(retainedInbox.get("inbox").asBoolean());

        JsonNode retained = send(get(tasks + "/" + task), owner, null, 200);
        assertEquals(project, retained.get("projectId").asText());
        assertEquals(original.get("statusId"), retained.get("statusId"));
        assertFalse(retained.get("archived").asBoolean());
        assertEquals(7, retained.get("sortOrder").asInt());
        assertEquals(8, send(get(tasks + "/" + blocker), owner, null, 200).get("sortOrder").asInt());
        assertEquals(1, count("SELECT COUNT(*) FROM task_dependencies WHERE blocked_task_id = ?", task));
        assertEquals(0, count("SELECT COUNT(*) FROM task_dependencies WHERE blocked_task_id = ?", blocker));
        assertEquals(auditBefore, count("SELECT COUNT(*) FROM audit_events WHERE entity_id = ?", task));
        assertEquals(historyBefore, count("SELECT COUNT(*) FROM task_status_history WHERE task_id = ?", task));
        assertEquals(1, count("SELECT COUNT(*) FROM audit_events WHERE entity_id = ?", inboxTaskId));
    }

    private int count(String sql, String id) { return db.queryForObject(sql, Integer.class, id); }

    private String tasks(String actor, String project) {
        return "/api/users/" + actor + "/projects/" + project + "/tasks";
    }

    private String user(String label) throws Exception {
        return send(post("/api/users"), null, Map.of("username", "task-guard-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner) throws Exception {
        return send(post("/api/users/" + owner + "/projects"), owner, Map.of("name", "Task guard"), 201).get("id").asText();
    }

    private void member(String owner, String project, String member, String role) throws Exception {
        send(post("/api/users/" + owner + "/projects/" + project + "/members"), owner,
                Map.of("userId", member, "role", role), 200);
    }

    private JsonNode send(MockHttpServletRequestBuilder request, String actor, Object body, int expected) throws Exception {
        if (actor != null) request.header("X-User-Id", actor);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(expected, response.getStatus(), response.getContentAsString());
        return response.getContentAsString().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.getContentAsString());
    }
}

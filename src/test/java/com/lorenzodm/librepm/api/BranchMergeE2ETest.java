package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.core.entity.ProjectBranch;
import com.lorenzodm.librepm.core.entity.BranchModification;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.repository.ProjectBranchRepository;
import com.lorenzodm.librepm.repository.BranchModificationRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.argThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BranchMergeE2ETest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ProjectBranchRepository branches;
    @Autowired BranchModificationRepository modifications;
    @MockitoSpyBean TaskRepository tasks;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;

    @Test
    void mergeAppliesOnlyExplicitFieldsClearsDescriptionAndPreservesImmutableAudit() throws Exception {
        Fixture f = fixture();
        String task = task(f, "Original");
        String branch = branch(f);
        Map<String, Object> proposal = new LinkedHashMap<>();
        proposal.put("title", "Merged <literal>");
        proposal.put("description", null);
        JsonNode change = modification(f, branch, task, proposal, 200);
        assertEquals("Original", json.readTree(change.get("oldValueJson").asText()).get("title").asText());
        assertEquals("Existing description", json.readTree(change.get("oldValueJson").asText()).get("description").asText());
        JsonNode merged = send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 200);
        assertEquals("MERGED", merged.get("status").asText());
        assertTrue(merged.get("mergeVerified").asBoolean());
        assertFalse(merged.get("canEdit").asBoolean());
        assertFalse(merged.get("canMerge").asBoolean());
        JsonNode updated = send(get(f.tasks + "/" + task), f.actor, null, 200);
        assertEquals("Merged <literal>", updated.get("title").asText());
        assertTrue(updated.get("description").isNull());
        JsonNode log = send(get(f.base + "/decisions"), f.actor, null, 200);
        assertEquals(1, log.size());
        assertTrue(log.get(0).get("immutable").asBoolean());
        assertEquals(f.actor, log.get(0).get("decidedBy").asText());
        assertEquals("Original", json.readTree(log.get(0).get("impactSummary").asText()).get(0).get("before").get("title").asText());
        send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 409);
        send(put(f.base + "/branches/" + branch), f.actor, Map.of("name", "Changed"), 409);
        send(delete(f.base + "/branches/" + branch), f.actor, null, 409);
        modification(f, branch, task, Map.of("title", "Not applied"), 409);
        send(delete(f.base + "/branches/" + branch + "/modifications/" + change.get("id").asText()), f.actor, null, 409);
        String decisionId = log.get(0).get("id").asText();
        send(put(f.base + "/decisions/" + decisionId), f.actor, Map.of("decision", "Forged"), 409);
        send(delete(f.base + "/decisions/" + decisionId), f.actor, null, 409);
        assertEquals(1, send(get(f.base + "/decisions"), f.actor, null, 200).size());
        assertEquals("Merged <literal>", send(get(f.tasks + "/" + task), f.actor, null, 200).get("title").asText());
    }

    @Test
    void manualDecisionLinkedToMergedBranchIsAlsoReportedReadOnly() throws Exception {
        Fixture f = fixture();
        String task = task(f, "Before decision merge");
        String branch = branch(f);
        JsonNode decision = send(post(f.base + "/decisions"), f.actor,
                Map.of("title", "Manual review", "decision", "Reviewed", "branchId", branch), 200);
        assertFalse(decision.get("immutable").asBoolean());
        modification(f, branch, task, Map.of("title", "After decision merge"), 200);
        send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 200);
        JsonNode records = send(get(f.base + "/decisions"), f.actor, null, 200);
        assertEquals(2, records.size());
        for (JsonNode record : records) assertTrue(record.get("immutable").asBoolean());
        String decisionId = decision.get("id").asText();
        send(put(f.base + "/decisions/" + decisionId), f.actor, Map.of("decision", "Changed"), 409);
        send(delete(f.base + "/decisions/" + decisionId), f.actor, null, 409);
        assertEquals(2, send(get(f.base + "/decisions"), f.actor, null, 200).size());
    }

    @Test
    void conflictInSecondTaskRollsBackEveryChangeAndPreservesProposal() throws Exception {
        Fixture f = fixture();
        String first = task(f, "First");
        String second = task(f, "Second");
        String branch = branch(f);
        modification(f, branch, second, Map.of("title", "Second proposed"), 200);
        modification(f, branch, first, Map.of("title", "First proposed"), 200);
        assertEquals(first, send(get(f.base + "/branches/" + branch + "/modifications"), f.actor, null, 200).get(0).get("entityId").asText());
        send(put(f.tasks + "/" + second), f.actor, Map.of("title", "Changed elsewhere"), 200);
        send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 409);
        assertEquals("First", send(get(f.tasks + "/" + first), f.actor, null, 200).get("title").asText());
        assertEquals("Changed elsewhere", send(get(f.tasks + "/" + second), f.actor, null, 200).get("title").asText());
        assertEquals("ACTIVE", findBranch(f, branch).get("status").asText());
        assertEquals(2, send(get(f.base + "/branches/" + branch + "/modifications"), f.actor, null, 200).size());
        assertEquals(0, send(get(f.base + "/decisions"), f.actor, null, 200).size());
        send(put(f.tasks + "/" + second), f.actor, Map.of("title", "Second"), 200);
        send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 200);
        assertEquals("First proposed", send(get(f.tasks + "/" + first), f.actor, null, 200).get("title").asText());
        assertEquals("Second proposed", send(get(f.tasks + "/" + second), f.actor, null, 200).get("title").asText());
    }

    @Test
    void unsupportedOrStaleProposalsNeverChangeTaskOrConsumeBranch() throws Exception {
        Fixture f = fixture();
        String task = task(f, "Original");
        String branch = branch(f);
        for (String value : List.of("{\"projectId\":\"foreign\"}", "{\"title\":\" \"}", "{\"title\":null}",
                "{\"description\":42}", "{\"title\":\"one\",\"title\":\"two\"}", "{\"title\":\"one\"} {}")) {
            Map<String, Object> body = new HashMap<>(proposal(task, Map.of("title", "Unused")));
            body.put("newValueJson", value);
            send(post(f.base + "/branches/" + branch + "/modifications"), f.actor, body, 400);
        }
        for (String type : List.of("CREATE", "DELETE")) {
            Map<String, Object> body = new HashMap<>(proposal(task, Map.of("title", "Unused")));
            body.put("modificationType", type);
            send(post(f.base + "/branches/" + branch + "/modifications"), f.actor, body, 400);
        }
        Map<String, Object> nonTask = new HashMap<>(proposal(task, Map.of("title", "Unused")));
        nonTask.put("entityType", "PROJECT");
        send(post(f.base + "/branches/" + branch + "/modifications"), f.actor, nonTask, 400);
        Map<String, Object> stale = new HashMap<>(proposal(task, Map.of("title", "Unused")));
        stale.put("oldValueJson", "{\"title\":\"Stale\"}");
        send(post(f.base + "/branches/" + branch + "/modifications"), f.actor, stale, 409);
        send(put(f.base + "/branches/" + branch), f.actor, Map.of("status", "MERGED"), 409);
        send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 409);
        assertEquals(0, send(get(f.base + "/branches/" + branch + "/modifications"), f.actor, null, 200).size());
        assertEquals("ACTIVE", findBranch(f, branch).get("status").asText());
        assertEquals("Original", send(get(f.tasks + "/" + task), f.actor, null, 200).get("title").asText());
        modification(f, branch, task, Map.of("title", "Proposed"), 200);
        modification(f, branch, task, Map.of("title", "Overlap"), 409);
    }

    @Test
    void projectRolesAndEveryNestedResourceRespectTheActualActor() throws Exception {
        Fixture f = fixture();
        Fixture other = project(f.actor);
        String task = task(f, "Own");
        String foreignTask = task(other, "Other");
        String branch = branch(f);
        String foreignBranch = branch(other);
        JsonNode ownMod = modification(f, branch, task, Map.of("title", "Own proposed"), 200);
        JsonNode foreignMod = modification(other, foreignBranch, foreignTask, Map.of("title", "Other proposed"), 200);
        String request = send(post(other.base + "/requests"), f.actor, Map.of("title", "Foreign request"), 200).get("id").asText();
        String decision = send(post(other.base + "/decisions"), f.actor, Map.of("title", "Foreign decision", "decidedBy", "spoof"), 200).get("id").asText();
        send(put(f.base + "/requests/" + request), f.actor, Map.of("title", "Cross"), 404);
        send(delete(f.base + "/requests/" + request), f.actor, null, 404);
        send(post(f.base + "/branches"), f.actor, Map.of("name", "Cross", "changeRequestId", request), 404);
        send(put(f.base + "/branches/" + foreignBranch), f.actor, Map.of("name", "Cross"), 404);
        send(delete(f.base + "/branches/" + foreignBranch), f.actor, null, 404);
        send(post(f.base + "/branches/" + foreignBranch + "/merge"), f.actor, null, 404);
        send(get(f.base + "/branches/" + foreignBranch + "/modifications"), f.actor, null, 404);
        modification(f, branch, foreignTask, Map.of("title", "Cross"), 404);
        send(delete(f.base + "/branches/" + branch + "/modifications/" + foreignMod.get("id").asText()), f.actor, null, 404);
        send(put(f.base + "/decisions/" + decision), f.actor, Map.of("title", "Cross"), 404);
        send(delete(f.base + "/decisions/" + decision), f.actor, null, 404);
        send(post(f.base + "/decisions"), f.actor, Map.of("title", "Cross", "branchId", foreignBranch), 404);

        String viewer = user();
        String editor = user();
        String stranger = user();
        String members = "/api/users/" + f.actor + "/projects/" + f.project + "/members";
        send(post(members), f.actor, Map.of("userId", viewer, "role", "VIEWER"), 200);
        send(post(members), f.actor, Map.of("userId", editor, "role", "EDITOR"), 200);
        for (String suffix : List.of("/requests", "/branches", "/decisions")) {
            send(get(f.base + suffix), stranger, null, 403);
            send(post(f.base + suffix), viewer, Map.of(), 403);
        }
        send(get(f.base + "/branches/" + branch + "/modifications"), stranger, null, 403);
        send(post(f.base + "/branches/" + branch + "/merge"), editor, null, 403);
        send(post(f.base + "/branches/" + branch + "/merge"), viewer, null, 403);
        JsonNode viewerBranches = send(get(f.base + "/branches"), viewer, null, 200);
        assertFalse(viewerBranches.get(0).get("canEdit").asBoolean());
        assertFalse(viewerBranches.get(0).get("canMerge").asBoolean());
        JsonNode created = send(post(f.base + "/branches"), editor, Map.of("name", "Editor branch", "createdBy", stranger), 200);
        assertEquals(editor, created.get("createdBy").asText());
        assertTrue(created.get("canEdit").asBoolean());
        assertFalse(created.get("canMerge").asBoolean());
        send(patch(members + "/" + editor + "/role"), f.actor, Map.of("role", "ADMIN"), 200);
        send(post(f.base + "/branches/" + branch + "/merge"), editor, null, 200);
        assertEquals(ownMod.get("id").asText(), send(get(f.base + "/branches/" + branch + "/modifications"), f.actor, null, 200).get(0).get("id").asText());
        assertEquals(editor, send(get(f.base + "/decisions"), f.actor, null, 200).get(0).get("decidedBy").asText());
    }

    @Test
    void legacyMergedMetadataIsPreservedWithoutClaimingVerifiedApplication() throws Exception {
        Fixture f = fixture();
        String task = task(f, "Untouched");
        String id = branch(f);
        ProjectBranch legacy = branches.findById(id).orElseThrow();
        legacy.setStatus("MERGED");
        legacy.setSnapshotJson("{\"legacy\":\"keep\"}");
        branches.saveAndFlush(legacy);
        JsonNode historical = findBranch(f, id);
        assertFalse(historical.get("mergeVerified").asBoolean());
        assertFalse(historical.get("canEdit").asBoolean());
        send(post(f.base + "/branches/" + id + "/merge"), f.actor, null, 409);
        send(put(f.base + "/branches/" + id), f.actor, Map.of("status", "ACTIVE"), 409);
        assertEquals("{\"legacy\":\"keep\"}", branches.findById(id).orElseThrow().getSnapshotJson());
        assertEquals("Untouched", send(get(f.tasks + "/" + task), f.actor, null, 200).get("title").asText());
        assertEquals(0, send(get(f.base + "/decisions"), f.actor, null, 200).size());
    }

    @Test
    void unsupportedHistoricalModificationRemainsIntactAndBlocksAllApplication() throws Exception {
        Fixture f = fixture();
        String task = task(f, "Original");
        String branch = branch(f);
        BranchModification legacy = new BranchModification();
        legacy.setBranchId(branch);
        legacy.setEntityType("BUDGET_LINE");
        legacy.setEntityId(task);
        legacy.setModificationType("CREATE");
        legacy.setOldValueJson("{\"preserve\":1}");
        legacy.setNewValueJson("{\"preserve\":2}");
        modifications.saveAndFlush(legacy);
        modification(f, branch, task, Map.of("title", "Proposed"), 400);
        send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 409);
        assertEquals("{\"preserve\":1}", modifications.findById(legacy.getId()).orElseThrow().getOldValueJson());
        assertEquals("{\"preserve\":2}", modifications.findById(legacy.getId()).orElseThrow().getNewValueJson());
        assertEquals("ACTIVE", findBranch(f, branch).get("status").asText());
        assertEquals("Original", send(get(f.tasks + "/" + task), f.actor, null, 200).get("title").asText());
        assertEquals(0, send(get(f.base + "/decisions"), f.actor, null, 200).size());
    }

    @Test
    void twoConcurrentMergeRequestsApplyOnceAndProduceOneDecision() throws Exception {
        Fixture f = fixture();
        String task = task(f, "Original");
        String branch = branch(f);
        modification(f, branch, task, Map.of("title", "Once"), 200);
        CountDownLatch start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var action = (java.util.concurrent.Callable<Integer>) () -> {
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return mvc.perform(post(f.base + "/branches/" + branch + "/merge").header("X-User-Id", f.actor))
                        .andReturn().getResponse().getStatus();
            };
            var first = workers.submit(action);
            var second = workers.submit(action);
            start.countDown();
            List<Integer> statuses = new ArrayList<>(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)));
            Collections.sort(statuses);
            assertEquals(List.of(200, 409), statuses);
        }
        assertEquals("Once", send(get(f.tasks + "/" + task), f.actor, null, 200).get("title").asText());
        assertEquals(1, send(get(f.base + "/decisions"), f.actor, null, 200).size());
        assertTrue(findBranch(f, branch).get("mergeVerified").asBoolean());
    }

    @Test
    void realVersionConflictReturns409AndRollsBackBranchAndAudit() throws Exception {
        Fixture f = fixture();
        String task = task(f, "Original");
        String branch = branch(f);
        modification(f, branch, task, Map.of("title", "Proposed"), 200);
        TransactionTemplate concurrent = new TransactionTemplate(transactions);
        concurrent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        try {
            // Write a real committed competing version after merge preflight and before its flush.
            doAnswer(invocation -> {
                concurrent.executeWithoutResult(transaction -> assertEquals(1,
                        jdbc.update("UPDATE tasks SET title = ?, version = version + 1 WHERE id = ?", "Concurrent winner", task)));
                return invocation.getArgument(0);
            }).when(tasks).save(argThat((Task value) -> value != null && task.equals(value.getId())));
            send(post(f.base + "/branches/" + branch + "/merge"), f.actor, null, 409);
        } finally {
            reset(tasks);
        }
        assertEquals("Concurrent winner", send(get(f.tasks + "/" + task), f.actor, null, 200).get("title").asText());
        assertEquals("ACTIVE", findBranch(f, branch).get("status").asText());
        assertEquals(1, send(get(f.base + "/branches/" + branch + "/modifications"), f.actor, null, 200).size());
        assertEquals(0, send(get(f.base + "/decisions"), f.actor, null, 200).size());
    }

    private Fixture fixture() throws Exception { return project(user()); }
    private Fixture project(String actor) throws Exception {
        String project = send(post("/api/users/" + actor + "/projects"), actor, Map.of("name", "Branch tests"), 201).get("id").asText();
        return new Fixture(actor, project, "/api/projects/" + project + "/changes", "/api/users/" + actor + "/projects/" + project + "/tasks");
    }
    private String user() throws Exception {
        String name = "branch-" + UUID.randomUUID();
        return send(post("/api/users"), null, Map.of("username", name, "displayName", name, "password", "password123"), 201).get("id").asText();
    }
    private String task(Fixture f, String title) throws Exception {
        return send(post(f.tasks), f.actor, Map.of("title", title, "description", "Existing description"), 201).get("id").asText();
    }
    private String branch(Fixture f) throws Exception {
        return send(post(f.base + "/branches"), f.actor, Map.of("name", "Scenario"), 200).get("id").asText();
    }
    private Map<String, Object> proposal(String task, Map<String, Object> values) throws Exception {
        return Map.of("entityType", "TASK", "entityId", task, "modificationType", "MODIFY", "newValueJson", json.writeValueAsString(values));
    }
    private JsonNode modification(Fixture f, String branch, String task, Map<String, Object> values, int status) throws Exception {
        return send(post(f.base + "/branches/" + branch + "/modifications"), f.actor, proposal(task, values), status);
    }
    private JsonNode findBranch(Fixture f, String id) throws Exception {
        for (JsonNode branch : send(get(f.base + "/branches"), f.actor, null, 200)) {
            if (id.equals(branch.get("id").asText())) return branch;
        }
        throw new AssertionError("Branch missing: " + id);
    }
    private JsonNode send(MockHttpServletRequestBuilder request, String actor, Object body, int expected) throws Exception {
        if (actor != null) request.header("X-User-Id", actor);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(expected, response.getStatus(), response.getContentAsString());
        return response.getContentAsString().isBlank() ? json.nullNode() : json.readTree(response.getContentAsString());
    }
    private record Fixture(String actor, String project, String base, String tasks) {}
}

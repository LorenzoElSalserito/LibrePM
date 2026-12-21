package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.core.entity.ConflictRecord;
import com.lorenzodm.librepm.repository.ConflictRecordRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Change control end to end on a SQLite database built by the migrations: the request flow and who decides it,
 * branches that change task planning fields and budget figures, the read-only comparison with its impact and a
 * baseline, the merge proposal that submits a request for approval, and the resolution of a recorded conflict.
 * {@link ChangeControlMariaDbE2ETest} runs the same scenarios on MariaDB.
 */
class ChangeControlE2ETest {

    @TempDir static Path data;
    static ConfigurableApplicationContext context;
    static String base;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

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

    @Test
    void theRequestFlowIsCheckedAndOnlyWhoManagesTheProjectDecides() throws Exception {
        String owner = user("Owner");
        String editor = user("Editor");
        String project = project(owner);
        member(owner, project, editor, "EDITOR");
        String changes = "/api/projects/" + project + "/changes";

        send("POST", changes + "/requests", editor, Map.of("title", "Self approved", "status", "APPROVED"), 400);
        JsonNode request = send("POST", changes + "/requests", editor, Map.of("title", "Extend testing"), 200);
        String id = request.get("id").asText();
        assertEquals("DRAFT", request.get("status").asText());
        assertEquals(List.of("SUBMITTED"), strings(request.get("nextStatuses")));
        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "APPROVED"), 409);
        JsonNode submitted = send("PUT", changes + "/requests/" + id, editor, Map.of("status", "SUBMITTED"), 200);
        assertEquals(List.of("DRAFT"), strings(submitted.get("nextStatuses")));
        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "IN_REVIEW"), 403);
        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "NOPE"), 400);

        JsonNode forOwner = find(send("GET", changes + "/requests", owner, null, 200), id);
        assertEquals(List.of("APPROVED", "DRAFT", "IN_REVIEW", "REJECTED"), strings(forOwner.get("nextStatuses")));
        send("PUT", changes + "/requests/" + id, owner, Map.of("status", "IN_REVIEW"), 200);
        JsonNode approved = send("PUT", changes + "/requests/" + id, owner, Map.of("status", "APPROVED"), 200);
        assertEquals(owner, approved.get("approvedBy").asText());
        assertFalse(approved.get("resolvedAt").isNull());

        // A decided request is a record: its content, its deletion and IMPLEMENTED by hand are refused.
        send("PUT", changes + "/requests/" + id, owner, Map.of("title", "Rewritten"), 409);
        send("PUT", changes + "/requests/" + id, owner, Map.of("status", "IMPLEMENTED"), 409);
        send("DELETE", changes + "/requests/" + id, owner, null, 409);
        // Reopening is a manager's step, and it clears the approval.
        send("PUT", changes + "/requests/" + id, editor, Map.of("status", "IN_REVIEW"), 403);
        JsonNode reopened = send("PUT", changes + "/requests/" + id, owner, Map.of("status", "IN_REVIEW"), 200);
        assertTrue(reopened.get("approvedBy").isNull());

        String rejected = send("POST", changes + "/requests", editor, Map.of("title", "Drop QA", "status", "SUBMITTED"), 200).get("id").asText();
        send("PUT", changes + "/requests/" + rejected, owner, Map.of("status", "REJECTED"), 200);
        send("PUT", changes + "/requests/" + rejected, owner, Map.of("status", "DRAFT"), 409);
        send("DELETE", changes + "/requests/" + rejected, owner, null, 204);
    }

    @Test
    void planningChangesWaitForTheApprovedRequestAndImplementIt() throws Exception {
        String owner = user("Owner");
        String editor = user("Editor");
        String project = project(owner);
        member(owner, project, editor, "EDITOR");
        String changes = "/api/projects/" + project + "/changes";
        String tasks = "/api/users/" + owner + "/projects/" + project + "/tasks";
        String task = send("POST", tasks, owner, Map.of("title", "Field tests", "plannedStart", "2027-03-01T09:00:00",
                "plannedFinish", "2027-03-05T17:00:00", "deadline", "2027-03-10", "estimatedEffort", 600), 201).get("id").asText();
        String branch = send("POST", changes + "/branches", editor, Map.of("name", "Longer tests", "branchType", "REFORECAST"), 200).get("id").asText();

        proposal(editor, changes, branch, "TASK", task, Map.of("estimatedEffort", 1.5), 400);
        proposal(editor, changes, branch, "TASK", task, Map.of("plannedFinish", "next week"), 400);
        proposal(editor, changes, branch, "TASK", task, Map.of("priority", "HIGH"), 400);
        JsonNode change = proposal(editor, changes, branch, "TASK", task,
                Map.of("plannedFinish", "2027-03-12T17:00:00", "deadline", "2027-03-15", "estimatedEffort", 1200), 200);
        assertEquals(json.readTree("{\"plannedFinish\":\"2027-03-05T17:00\",\"deadline\":\"2027-03-10\",\"estimatedEffort\":600}"),
                json.readTree(change.get("oldValueJson").asText()));

        // Proposing the merge creates the request, submits it and links it; the proposals are then fixed.
        JsonNode proposed = send("POST", changes + "/branches/" + branch + "/propose", editor, Map.of("expectedImpact", "One more week"), 200);
        String request = proposed.get("id").asText();
        assertEquals("SUBMITTED", proposed.get("status").asText());
        assertEquals("SCHEDULE", proposed.get("scope").asText());
        assertEquals("One more week", proposed.get("expectedImpact").asText());
        assertEquals(branch, proposed.get("branches").get(0).get("id").asText());
        JsonNode linked = find(send("GET", changes + "/branches", owner, null, 200), branch);
        assertEquals(request, linked.get("changeRequestId").asText());
        assertEquals("SUBMITTED", linked.get("changeRequestStatus").asText());
        proposal(editor, changes, branch, "TASK", task, Map.of("title", "Sneaked in"), 409);
        send("DELETE", changes + "/branches/" + branch + "/modifications/" + change.get("id").asText(), editor, null, 409);
        send("POST", changes + "/branches", editor, Map.of("name", "Late link", "changeRequestId", request), 409);

        JsonNode compare = send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200);
        assertEquals("READY", compare.get("rows").get(0).get("state").asText());
        assertEquals("Field tests", compare.get("rows").get(0).get("label").asText());
        JsonNode schedule = compare.get("impact").get("schedule");
        assertEquals("2027-03-10", schedule.get("endNow").asText());
        assertEquals("2027-03-15", schedule.get("endAfter").asText());
        assertEquals(5, schedule.get("endShiftDays").asInt());
        assertEquals(10.0, schedule.get("effortHoursNow").asDouble());
        assertEquals(20.0, schedule.get("effortHoursAfter").asDouble());
        assertEquals(List.of("REQUEST_NOT_APPROVED"), strings(compare.get("mergeBlockers")));
        assertFalse(compare.get("canMerge").asBoolean());
        send("POST", changes + "/branches/" + branch + "/merge", owner, null, 409);

        send("PUT", changes + "/requests/" + request, owner, Map.of("status", "APPROVED"), 200);
        assertTrue(send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200).get("canMerge").asBoolean());
        JsonNode editorView = send("GET", changes + "/branches/" + branch + "/compare", editor, null, 200);
        assertEquals(List.of("NOT_MANAGER"), strings(editorView.get("mergeBlockers")));
        send("POST", changes + "/branches/" + branch + "/merge", editor, null, 403);
        assertEquals("MERGED", send("POST", changes + "/branches/" + branch + "/merge", owner, null, 200).get("status").asText());

        JsonNode merged = send("GET", tasks + "/" + task, owner, null, 200);
        assertEquals("2027-03-12T17:00:00", merged.get("plannedFinish").asText());
        assertEquals("2027-03-15", merged.get("deadline").asText());
        assertEquals(1200, merged.get("estimatedEffort").asInt());
        assertEquals("Field tests", merged.get("title").asText());
        JsonNode implemented = find(send("GET", changes + "/requests", owner, null, 200), request);
        assertEquals("IMPLEMENTED", implemented.get("status").asText());
        assertEquals(List.of(), strings(implemented.get("nextStatuses")));
        JsonNode decision = send("GET", changes + "/decisions", owner, null, 200).get(0);
        assertTrue(decision.get("immutable").asBoolean());
        assertEquals(request, decision.get("changeRequestId").asText());
        assertEquals("Longer tests", decision.get("changeRequestTitle").asText());
        assertEquals("Longer tests", decision.get("branchName").asText());
        assertEquals(decision.get("id").asText(), implemented.get("decisions").get(0).get("id").asText());
    }

    @Test
    void aFinishBeforeTheStartIsRefusedAtMergeAndNothingChanges() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String changes = "/api/projects/" + project + "/changes";
        String tasks = "/api/users/" + owner + "/projects/" + project + "/tasks";
        String task = send("POST", tasks, owner, Map.of("title", "Survey", "plannedStart", "2027-05-10T09:00:00",
                "plannedFinish", "2027-05-12T17:00:00"), 201).get("id").asText();
        String branch = send("POST", changes + "/branches", owner, Map.of("name", "Backwards"), 200).get("id").asText();
        proposal(owner, changes, branch, "TASK", task, Map.of("plannedFinish", "2027-05-01T17:00:00"), 200);
        send("POST", changes + "/branches/" + branch + "/merge", owner, null, 400);
        assertEquals("2027-05-12T17:00:00", send("GET", tasks + "/" + task, owner, null, 200).get("plannedFinish").asText());
        assertEquals(0, send("GET", changes + "/decisions", owner, null, 200).size());
        assertEquals("ACTIVE", find(send("GET", changes + "/branches", owner, null, 200), branch).get("status").asText());
    }

    @Test
    void budgetFiguresOfABudgetInForceChangeOnlyInADraftRevision() throws Exception {
        String owner = user("Owner");
        String lead = user("Lead");
        String project = project(owner);
        member(owner, project, lead, "EDITOR");
        send("PATCH", "/api/users/" + owner + "/projects/" + project + "/members/" + lead + "/role", owner,
                Map.of("systemRoleId", "role-lead"), 200);
        String finance = "/api/projects/" + project + "/finance";
        String changes = "/api/projects/" + project + "/changes";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Plan", "currency", "EUR"), 200).get("id").asText();
        String travel = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Travel", "category", "TRAVEL", "plannedAmount", 1000), 200).get("id").asText();
        String staff = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Staff", "category", "PERSONNEL", "quantity", 10, "unitCost", 40), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);

        String branch = send("POST", changes + "/branches", owner, Map.of("name", "More travel"), 200).get("id").asText();
        proposal(owner, changes, branch, "BUDGET_LINE", staff, Map.of("plannedAmount", 500), 409);
        proposal(owner, changes, branch, "BUDGET_LINE", travel, Map.of("plannedAmount", -1), 400);
        proposal(owner, changes, branch, "BUDGET_LINE", travel, Map.of("plannedAmount", "lots"), 400);
        proposal(owner, changes, branch, "BUDGET_LINE", travel, Map.of("name", "Trips"), 400);
        proposal(lead, changes, branch, "BUDGET_LINE", travel, Map.of("plannedAmount", 1500), 403);
        proposal(owner, changes, branch, "BUDGET_LINE", travel, Map.of("plannedAmount", 1500.004), 200);

        // Who cannot read budgets sees neither the proposal nor its figures.
        assertEquals(0, send("GET", changes + "/branches/" + branch + "/modifications", lead, null, 200).size());
        JsonNode leadView = send("GET", changes + "/branches/" + branch + "/compare", lead, null, 200);
        assertEquals(0, leadView.get("rows").size());
        assertFalse(leadView.get("impact").has("budget"));
        JsonNode ownerView = send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200);
        JsonNode impact = ownerView.get("impact").get("budget").get(0);
        assertEquals(1400.0, impact.get("plannedNow").asDouble());
        assertEquals(1900.0, impact.get("plannedAfter").asDouble());
        assertEquals("TRAVEL", impact.get("categories").get(0).get("category").asText());
        assertEquals(1500.0, ownerView.get("rows").get(0).get("fields").get(0).get("proposed").asDouble());

        // The proposal reads a figure the revision in progress no longer holds: nothing is applied.
        String revision = send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 200).get("id").asText();
        String revisedTravel = line(owner, finance, revision, "Travel").get("id").asText();
        send("PUT", finance + "/lines/" + revisedTravel, owner, Map.of("plannedAmount", 1200), 200);
        JsonNode stale = send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200);
        assertEquals("CHANGED", stale.get("rows").get(0).get("state").asText());
        assertEquals(1200.0, stale.get("rows").get(0).get("fields").get(0).get("current").asDouble());
        assertFalse(stale.get("canMerge").asBoolean());
        send("POST", changes + "/branches/" + branch + "/merge", owner, null, 409);
        assertEquals(1200.0, line(owner, finance, revision, "Travel").get("plannedAmount").asDouble());
        assertEquals(0, send("GET", changes + "/decisions", owner, null, 200).size());

        // Back to the approved figure, the merge writes into that revision and leaves the budget in force alone.
        send("PUT", finance + "/lines/" + revisedTravel, owner, Map.of("plannedAmount", 1000), 200);
        send("POST", changes + "/branches/" + branch + "/merge", owner, null, 200);
        assertEquals(1500.0, line(owner, finance, revision, "Travel").get("plannedAmount").asDouble());
        assertEquals(1000.0, line(owner, finance, budget, "Travel").get("plannedAmount").asDouble());
        JsonNode audit = json.readTree(send("GET", changes + "/decisions", owner, null, 200).get(0).get("impactSummary").asText()).get(0);
        assertEquals(revision, audit.get("budgetId").asText());
        assertEquals(travel, audit.get("budgetLineId").asText());
        // The merge record shows the amounts only to who reads the budget, like the proposal did.
        JsonNode leadRecord = send("GET", changes + "/decisions", lead, null, 200).get(0);
        assertEquals("[]", leadRecord.get("impactSummary").asText());

        // Once the revision is approved the old budget is superseded and takes no proposals.
        send("POST", finance + "/budgets/" + revision + "/approve", owner, null, 200);
        String late = send("POST", changes + "/branches", owner, Map.of("name", "Too late"), 200).get("id").asText();
        proposal(owner, changes, late, "BUDGET_LINE", travel, Map.of("plannedAmount", 2000), 409);
    }

    @Test
    void theComparisonRefusesWhatTheMergeWouldRefuseAndNothingIsRecordedThatWasNotWritten() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String finance = "/api/projects/" + project + "/finance";
        String changes = "/api/projects/" + project + "/changes";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Plan"), 200).get("id").asText();
        String staff = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Staff", "category", "PERSONNEL", "plannedAmount", 400), 200).get("id").asText();
        String travel = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Travel", "category", "TRAVEL", "plannedAmount", 100), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);

        // In the revision in progress the line becomes 10 × 40, still 400: the merge would record 600 and write 400.
        String branch = send("POST", changes + "/branches", owner, Map.of("name", "More staff"), 200).get("id").asText();
        proposal(owner, changes, branch, "BUDGET_LINE", staff, Map.of("plannedAmount", 600), 200);
        String revision = send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 200).get("id").asText();
        JsonNode revisedStaff = line(owner, finance, revision, "Staff");
        send("PUT", finance + "/lines/" + revisedStaff.get("id").asText(), owner, Map.of("quantity", 10, "unitCost", 40), 200);
        JsonNode view = send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200);
        assertEquals("LOCKED", view.get("rows").get(0).get("state").asText());
        assertFalse(view.get("canMerge").asBoolean());
        send("POST", changes + "/branches/" + branch + "/merge", owner, null, 409);
        assertEquals(400.0, line(owner, finance, revision, "Staff").get("plannedAmount").asDouble());
        assertEquals(0, send("GET", changes + "/decisions", owner, null, 200).size());

        // A proposal on the line in force and one on its revision copy change the same line: the second is refused.
        String travelCopy = line(owner, finance, revision, "Travel").get("id").asText();
        String trips = send("POST", changes + "/branches", owner, Map.of("name", "Trips"), 200).get("id").asText();
        JsonNode first = proposal(owner, changes, trips, "BUDGET_LINE", travel, Map.of("plannedAmount", 150), 200);
        assertEquals(100.0, json.readTree(first.get("oldValueJson").asText()).get("plannedAmount").asDouble());
        proposal(owner, changes, trips, "BUDGET_LINE", travelCopy, Map.of("plannedAmount", 175), 409);

        // Once the revision is approved, the budget it replaced takes nothing: the comparison says so before the merge.
        send("POST", finance + "/budgets/" + revision + "/approve", owner, null, 200);
        JsonNode superseded = send("GET", changes + "/branches/" + trips + "/compare", owner, null, 200);
        assertEquals("LOCKED", superseded.get("rows").get(0).get("state").asText());
        assertFalse(superseded.get("canMerge").asBoolean());
        send("POST", changes + "/branches/" + trips + "/merge", owner, null, 409);
    }

    @Test
    void missingValuesAreBadRequestsAndARequestCoversOneBranch() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String changes = "/api/projects/" + project + "/changes";
        String request = send("POST", changes + "/requests", owner, Map.of("title", "One branch"), 200).get("id").asText();
        Map<String, Object> noStatus = new HashMap<>();
        noStatus.put("status", null);
        send("PUT", changes + "/requests/" + request, owner, noStatus, 400);
        String branch = send("POST", changes + "/branches", owner, Map.of("name", "First", "changeRequestId", request), 200).get("id").asText();
        send("POST", changes + "/branches", owner, Map.of("name", "Second", "changeRequestId", request), 409);
        send("POST", changes + "/branches/" + branch + "/modifications", owner,
                Map.of("entityId", "anything", "newValueJson", "{\"title\":\"x\"}"), 400);
    }

    @Test
    void aDraftBudgetTakesTheProposalDirectlyAndRevisionsAreCreatedWhenMissing() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String finance = "/api/projects/" + project + "/finance";
        String changes = "/api/projects/" + project + "/changes";
        String draft = send("POST", finance + "/budgets", owner, Map.of("name", "Draft"), 200).get("id").asText();
        String equipment = send("POST", finance + "/budgets/" + draft + "/lines", owner,
                Map.of("name", "Equipment", "category", "EQUIPMENT", "plannedAmount", 300), 200).get("id").asText();
        String branch = send("POST", changes + "/branches", owner, Map.of("name", "Cheaper"), 200).get("id").asText();
        proposal(owner, changes, branch, "BUDGET_LINE", equipment, Map.of("plannedAmount", 250), 200);
        JsonNode proposed = send("POST", changes + "/branches/" + branch + "/propose", owner, null, 200);
        assertEquals("BUDGET", proposed.get("scope").asText());
        send("PUT", changes + "/requests/" + proposed.get("id").asText(), owner, Map.of("status", "APPROVED"), 200);
        send("POST", changes + "/branches/" + branch + "/merge", owner, null, 200);
        assertEquals(250.0, line(owner, finance, draft, "Equipment").get("plannedAmount").asDouble());
        assertEquals(1, send("GET", finance + "/budgets", owner, null, 200).size());

        send("POST", finance + "/budgets/" + draft + "/approve", owner, null, 200);
        String second = send("POST", changes + "/branches", owner, Map.of("name", "Dearer"), 200).get("id").asText();
        proposal(owner, changes, second, "BUDGET_LINE", equipment, Map.of("plannedAmount", 400), 200);
        send("POST", changes + "/branches/" + second + "/merge", owner, null, 200);
        JsonNode budgets = send("GET", finance + "/budgets", owner, null, 200);
        assertEquals(2, budgets.size());
        String revision = null;
        for (JsonNode b : budgets) if (!draft.equals(b.get("id").asText())) revision = b.get("id").asText();
        assertEquals("DRAFT", find(budgets, revision).get("status").asText());
        assertEquals(400.0, line(owner, finance, revision, "Equipment").get("plannedAmount").asDouble());
        assertEquals(250.0, line(owner, finance, draft, "Equipment").get("plannedAmount").asDouble());
    }

    @Test
    void theComparisonReadsABaselineOfTheSameProjectOnly() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String other = project(owner);
        String changes = "/api/projects/" + project + "/changes";
        String tasks = "/api/users/" + owner + "/projects/" + project + "/tasks";
        String task = send("POST", tasks, owner, Map.of("title", "Pilot", "plannedStart", "2027-06-01T09:00:00",
                "plannedFinish", "2027-06-04T17:00:00", "estimatedEffort", 480), 201).get("id").asText();
        String baseline = send("POST", "/api/users/" + owner + "/projects/" + project + "/baselines", owner, Map.of("name", "Signed plan"), 201).get("id").asText();
        String foreign = send("POST", "/api/users/" + owner + "/projects/" + other + "/baselines", owner, Map.of("name", "Elsewhere"), 201).get("id").asText();
        String branch = send("POST", changes + "/branches", owner, Map.of("name", "Slip"), 200).get("id").asText();
        proposal(owner, changes, branch, "TASK", task, Map.of("plannedFinish", "2027-06-09T17:00:00"), 200);

        JsonNode compare = send("GET", changes + "/branches/" + branch + "/compare?baselineId=" + baseline, owner, null, 200);
        JsonNode row = compare.get("baseline").get("tasks").get(0);
        assertEquals("Signed plan", compare.get("baseline").get("name").asText());
        assertEquals(task, row.get("taskId").asText());
        assertEquals(5, row.get("finishVarianceDays").asInt());
        assertEquals(480, row.get("proposedEffort").asInt());
        send("GET", changes + "/branches/" + branch + "/compare?baselineId=" + foreign, owner, null, 404);

        // A task changed after the proposal shows as changed and blocks the merge in the comparison too.
        send("PUT", tasks + "/" + task, owner, Map.of("plannedFinish", "2027-06-05T17:00:00"), 200);
        JsonNode changed = send("GET", changes + "/branches/" + branch + "/compare", owner, null, 200);
        assertEquals("CHANGED", changed.get("rows").get(0).get("state").asText());
        assertTrue(strings(changed.get("mergeBlockers")).contains("CHANGED_SINCE_PROPOSAL"));
        assertFalse(changed.get("canMerge").asBoolean());
    }

    @Test
    void aRecordedConflictKeepsTheChosenVersionAndWritesBackOnlyWhatATaskCanTake() throws Exception {
        String owner = user("Owner");
        String viewer = user("Viewer");
        String project = project(owner);
        member(owner, project, viewer, "VIEWER");
        String tasks = "/api/users/" + owner + "/projects/" + project + "/tasks";
        String task = send("POST", tasks, owner, Map.of("title", "Kickoff", "plannedStart", "2027-02-01T09:00:00",
                "plannedFinish", "2027-02-01T17:00:00"), 201).get("id").asText();
        String local = conflict("Task", task, "{\"title\":\"Kick-off meeting\",\"plannedFinish\":\"2027-02-02T17:00:00\",\"status\":\"DONE\",\"colour\":1}");
        String composed = conflict("Task", task, "{\"title\":\"Ignored\"}");
        String whole = conflict("Project", project, "{\"name\":\"Elsewhere\"}");

        JsonNode pending = send("GET", "/api/sync/conflicts", owner, null, 200);
        assertTrue(find(pending, local).get("writable").asBoolean());
        assertFalse(find(pending, whole).get("writable").asBoolean());
        send("POST", "/api/sync/conflicts/" + local + "/resolve", owner, Map.of("strategy", "KEEP_LOCAL"), 400);
        send("POST", "/api/sync/conflicts/" + local + "/resolve", owner, Map.of("resolution", "MERGE"), 400);
        send("POST", "/api/sync/conflicts/" + local + "/resolve", viewer, Map.of("resolution", "LOCAL"), 403);

        assertEquals("LOCAL", send("POST", "/api/sync/conflicts/" + local + "/resolve", owner, Map.of("resolution", "LOCAL"), 200).get("resolution").asText());
        JsonNode written = send("GET", tasks + "/" + task, owner, null, 200);
        assertEquals("Kick-off meeting", written.get("title").asText());
        assertEquals("2027-02-02T17:00:00", written.get("plannedFinish").asText());
        assertNotEquals("DONE", written.get("statusName").asText(""));
        // Resolving twice changes nothing.
        assertEquals("LOCAL", send("POST", "/api/sync/conflicts/" + local + "/resolve", owner, Map.of("resolution", "REMOTE"), 200).get("resolution").asText());

        send("POST", "/api/sync/conflicts/" + composed + "/resolve", owner, Map.of("resolution", "MANUAL"), 400);
        send("POST", "/api/sync/conflicts/" + composed + "/resolve", owner, Map.of("resolution", "MANUAL", "mergedState", "{\"title\":\"\"}"), 409);
        send("POST", "/api/sync/conflicts/" + composed + "/resolve", owner, Map.of("resolution", "MANUAL", "mergedState", "{\"title\":\"Composed\"}"), 200);
        assertEquals("Composed", send("GET", tasks + "/" + task, owner, null, 200).get("title").asText());

        send("POST", "/api/sync/conflicts/" + whole + "/resolve", owner, Map.of("resolution", "LOCAL"), 409);
        send("POST", "/api/sync/conflicts/" + whole + "/resolve", owner, Map.of("resolution", "REMOTE"), 200);
        assertEquals(0, send("GET", "/api/sync/conflicts/count", owner, null, 200).get("pendingConflicts").asInt());
    }

    private String conflict(String type, String id, String localState) {
        ConflictRecord record = new ConflictRecord();
        record.setEntityType(type);
        record.setEntityId(id);
        record.setLocalState(localState);
        record.setRemoteState("{}");
        record.setDetectedAt(LocalDateTime.now());
        record.setPolicyUsed("MANUAL");
        return context.getBean(ConflictRecordRepository.class).save(record).getId();
    }

    private JsonNode proposal(String actor, String changes, String branch, String type, String entity, Map<String, Object> values, int status) throws Exception {
        return send("POST", changes + "/branches/" + branch + "/modifications", actor, Map.of("entityType", type, "entityId", entity,
                "modificationType", "MODIFY", "newValueJson", json.writeValueAsString(values)), status);
    }

    private JsonNode line(String actor, String finance, String budget, String name) throws Exception {
        for (JsonNode l : send("GET", finance + "/budgets/" + budget + "/lines", actor, null, 200)) {
            if (name.equals(l.get("name").asText())) return l;
        }
        throw new AssertionError("Line not listed: " + name);
    }

    private static JsonNode find(JsonNode list, String id) {
        for (JsonNode item : list) if (id.equals(item.get("id").asText())) return item;
        throw new AssertionError("Not listed: " + id);
    }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(item -> out.add(item.asText()));
        return out;
    }

    private void member(String owner, String project, String user, String role) throws Exception {
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", user, "role", role), 200);
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "changes-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Change control"), 201).get("id").asText();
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

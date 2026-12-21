package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Project-scoped routes (finance, grants, stakeholders, phases, reviews, evidence, reports, forecast,
 * resources, asset versions): identity required, domain permission enforced, and a resource of another
 * project is never reachable through the URL of a project the caller belongs to.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProjectApiAccessE2ETest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    String owner;
    String viewer;
    String stranger;
    String project;
    String other;

    @BeforeEach
    void setUp() throws Exception {
        owner = user("Owner");
        viewer = user("Viewer");
        stranger = user("Stranger");
        project = project(owner, "Protected");
        other = project(owner, "Other");
        send(post("/api/users/" + owner + "/projects/" + project + "/members"), owner,
                Map.of("userId", viewer, "role", "VIEWER"), 200);
    }

    @Test
    void everyProjectRouteRequiresIdentityAndMembership() throws Exception {
        for (String route : List.of("/finance/budgets", "/grants/calls", "/stakeholders", "/stakeholders/sponsors",
                "/phases", "/status-reviews", "/evidence-packs", "/forecast/earned-value",
                "/resources?startDate=2026-01-01&endDate=2026-01-31")) {
            String url = api(project) + route;
            send(get(url), null, null, 400);
            send(get(url), stranger, null, 403);
            send(get(url), viewer, null, 200);
        }
        send(get(api(project) + "/report"), stranger, null, 403);
        send(get(api("missing-project") + "/finance/budgets"), owner, null, 404);
    }

    @Test
    void viewerCannotWriteAndRolesStillReachOwnData() throws Exception {
        String base = api(project);
        send(post(base + "/finance/budgets"), viewer, Map.of("name", "Nope"), 403);
        send(post(base + "/grants/calls"), viewer, Map.of("title", "Nope"), 403);
        send(post(base + "/stakeholders"), viewer, Map.of("name", "Nope"), 403);
        send(post(base + "/phases"), viewer, Map.of("name", "Nope"), 403);
        send(post(base + "/status-reviews"), viewer, Map.of("overallStatus", "GREEN"), 403);
        send(post(base + "/evidence-packs"), viewer, Map.of("name", "Nope"), 403);
        send(post(base + "/phases/recalculate"), viewer, null, 403);
    }

    @Test
    void financeKeepsResourcesInsideTheirProjectAndActualsInStep() throws Exception {
        String base = api(project);
        String budget = send(post(base + "/finance/budgets"), owner, Map.of("name", "B1", "totalAmount", 1000), 200).get("id").asText();
        String line = send(post(base + "/finance/budgets/" + budget + "/lines"), owner,
                Map.of("name", "Travel", "plannedAmount", 400), 200).get("id").asText();
        String foreignBudget = send(post(api(other) + "/finance/budgets"), owner, Map.of("name", "Other"), 200).get("id").asText();

        // A budget of another project is "not found" through this project's URL, for reads and writes.
        send(get(base + "/finance/budgets/" + foreignBudget + "/lines"), owner, null, 404);
        send(put(base + "/finance/budgets/" + foreignBudget), owner, Map.of("name", "Hijack"), 404);
        send(delete(base + "/finance/budgets/" + foreignBudget), owner, null, 404);
        send(delete(api(other) + "/finance/lines/" + line), owner, null, 404);

        // Approval records the caller, not a client-supplied name.
        assertEquals(owner, send(post(base + "/finance/budgets/" + budget + "/approve"), owner, null, 200).get("approvedBy").asText());

        // Costs move the line's actual amount, and deleting a cost moves it back.
        String cost = send(post(base + "/finance/costs"), owner,
                Map.of("budgetLineId", line, "amount", 120.5, "costDate", "2026-03-02", "description", "Train"), 200).get("id").asText();
        send(post(base + "/finance/costs"), owner, Map.of("budgetLineId", line, "amount", 30, "costDate", "2026-03-03", "description", "Bus"), 200);
        assertEquals(150.5, actual(base, budget, line), 0.0001);
        send(delete(api(other) + "/finance/costs/" + cost), owner, null, 404);
        send(delete(base + "/finance/costs/" + cost), owner, null, 204);
        assertEquals(30, actual(base, budget, line), 0.0001);

        // Invalid input is a 400, not a server error.
        send(post(base + "/finance/costs"), owner, Map.of("budgetLineId", line, "amount", -1, "costDate", "2026-03-02"), 400);
        send(post(base + "/finance/costs"), owner, Map.of("budgetLineId", line, "amount", 5, "costDate", "02/03/2026"), 400);
        send(post(base + "/finance/costs"), owner, Map.of("amount", 5, "costDate", "2026-03-02", "description", "No line"), 400);
        send(post(base + "/finance/costs"), owner, Map.of("budgetLineId", line, "amount", 5, "costDate", "2026-03-02"), 400);
        send(post(base + "/finance/budgets"), owner, Map.of("totalAmount", "a lot"), 400);
        assertEquals(30, actual(base, budget, line), 0.0001);

        // Allocations only join a funding source and a line of the same project.
        String fund = send(post(base + "/finance/funding"), owner, Map.of("name", "Grant", "totalAmount", 500), 200).get("id").asText();
        String foreignFund = send(post(api(other) + "/finance/funding"), owner, Map.of("name", "Other fund"), 200).get("id").asText();
        send(post(base + "/finance/allocations"), owner, Map.of("fundingSourceId", foreignFund, "budgetLineId", line, "allocatedAmount", 10), 404);
        send(post(base + "/finance/allocations"), owner, Map.of("fundingSourceId", fund, "budgetLineId", line, "allocatedAmount", 10), 200);
    }

    @Test
    void grantChildrenBelongToTheirCallAndPeriodsAreConsistent() throws Exception {
        String base = api(project);
        String call = send(post(base + "/grants/calls"), owner, Map.of("title", "Call", "deadline", "2026-06-30"), 200).get("id").asText();
        String foreignCall = send(post(api(other) + "/grants/calls"), owner, Map.of("title", "Other call"), 200).get("id").asText();
        String requirement = send(post(base + "/grants/calls/" + call + "/requirements"), owner,
                Map.of("description", "Statute"), 200).get("id").asText();

        send(get(base + "/grants/calls/" + foreignCall + "/requirements"), owner, null, 404);
        send(post(base + "/grants/calls/" + foreignCall + "/submissions"), owner, Map.of("name", "Sub"), 404);
        send(put(api(other) + "/grants/calls/" + foreignCall + "/requirements/" + requirement), owner, Map.of("description", "Moved"), 404);
        send(delete(base + "/grants/calls/" + foreignCall), owner, null, 404);
        send(post(base + "/grants/calls"), owner, Map.of("title", "Bad date", "deadline", "tomorrow"), 400);

        send(post(base + "/grants/reporting-periods"), owner,
                Map.of("name", "Q1", "periodStart", "2026-03-31", "periodEnd", "2026-01-01"), 400);
        String period = send(post(base + "/grants/reporting-periods"), owner,
                Map.of("name", "Q1", "periodStart", "2026-01-01", "periodEnd", "2026-03-31"), 200).get("id").asText();
        send(delete(api(other) + "/grants/reporting-periods/" + period), owner, null, 404);
    }

    @Test
    void sponsorsAndDonorsAreVisibleOnlyInTheirProject() throws Exception {
        String base = api(project);
        String sponsor = send(post(base + "/stakeholders/sponsors"), owner, Map.of("name", "Acme"), 200).get("id").asText();
        String donor = send(post(base + "/stakeholders/donors"), owner, Map.of("name", "Ada"), 200).get("id").asText();

        assertEquals(1, send(get(base + "/stakeholders/sponsors"), viewer, null, 200).size());
        assertEquals(0, send(get(api(other) + "/stakeholders/sponsors"), owner, null, 200).size());
        assertEquals(0, send(get(api(other) + "/stakeholders/donors"), owner, null, 200).size());
        send(put(api(other) + "/stakeholders/sponsors/" + sponsor), owner, Map.of("name", "Hijack"), 404);
        send(post(api(other) + "/stakeholders/commitments"), owner, Map.of("sponsorId", sponsor, "committedAmount", 10), 404);
        send(post(api(other) + "/stakeholders/donations"), owner, Map.of("donorId", donor, "amount", 10), 404);
        send(post(base + "/stakeholders/donations"), owner, Map.of("donorId", donor, "amount", -5), 400);
        send(post(base + "/stakeholders/donations"), owner, Map.of("donorId", donor, "amount", 25, "donationDate", "2026-02-01"), 200);
    }

    @Test
    void phasesReviewsEvidenceReportsAndVersionsStayInTheirProject() throws Exception {
        String base = api(project);
        String phase = send(post(base + "/phases"), owner, Map.of("name", "Design", "plannedStart", "2026-01-01",
                "plannedEnd", "2026-02-01"), 200).get("id").asText();
        send(put(api(other) + "/phases/" + phase), owner, Map.of("name", "Moved"), 404);
        send(delete(api(other) + "/phases/" + phase), owner, null, 404);
        send(put(base + "/phases/" + phase), owner, Map.of("status", "SOMEWHERE"), 400);
        send(post(base + "/phases"), owner, Map.of("name", "Backwards", "plannedStart", "2026-02-01", "plannedEnd", "2026-01-01"), 400);

        JsonNode review = send(post(base + "/status-reviews"), owner,
                Map.of("overallStatus", "GREEN", "reviewerId", stranger), 200);
        assertEquals(owner, review.get("reviewerId").asText(), "the reviewer is the caller");
        send(post(base + "/status-reviews"), owner, Map.of("overallStatus", "PURPLE"), 400);
        send(delete(api(other) + "/status-reviews/" + review.get("id").asText()), owner, null, 404);

        String pack = send(post(base + "/evidence-packs"), owner, Map.of("name", "Audit", "packType", "AUDIT"), 200).get("id").asText();
        send(get(api(other) + "/evidence-packs/" + pack + "/items"), owner, null, 404);
        send(patch(api(other) + "/evidence-packs/" + pack + "/finalize"), owner, null, 404);
        send(post(base + "/evidence-packs/" + pack + "/items"), owner, Map.of("assetId", "missing"), 404);
        send(post(base + "/evidence-packs/" + pack + "/items"), owner, Map.of(), 400);
        send(post(base + "/evidence-packs"), owner, Map.of("name", "Bad", "packType", "CRATE"), 400);

        send(get(base + "/report?type=NOT_A_REPORT"), owner, null, 400);
        send(get(base + "/forecast/earned-value?asOfDate=yesterday"), owner, null, 400);
        send(get(base + "/forecast/resource-issues?from=2026-02-01&to=2026-01-01"), owner, null, 400);
        send(get(base + "/assets/missing-asset/versions"), owner, null, 404);
    }

    private double actual(String base, String budget, String line) throws Exception {
        for (JsonNode l : send(get(base + "/finance/budgets/" + budget + "/lines"), owner, null, 200)) {
            if (l.get("id").asText().equals(line)) return l.get("actualAmount").asDouble();
        }
        throw new AssertionError("line not listed");
    }

    private static String api(String projectId) {
        return "/api/projects/" + projectId;
    }

    private String user(String label) throws Exception {
        return send(post("/api/users"), null, Map.of("username", "project-api-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String actor, String name) throws Exception {
        return send(post("/api/users/" + actor + "/projects"), actor, Map.of("name", name), 201).get("id").asText();
    }

    private JsonNode send(MockHttpServletRequestBuilder request, String actor, Object body, int expected) throws Exception {
        if (actor != null) request.header("X-User-Id", actor);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(expected, response.getStatus(), request + " -> " + response.getContentAsString());
        String text = response.getContentAsString();
        return text.isBlank() || !text.trim().startsWith("{") && !text.trim().startsWith("[")
                ? json.getNodeFactory().nullNode() : json.readTree(text);
    }
}

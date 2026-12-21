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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Ids stored on budget lines, costs, commitments and donations point inside the same project, and a
 * line's actual amount only comes from its recorded costs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProjectReferencesE2ETest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void storedReferencesStayInsideTheProjectAndActualsComeFromCosts() throws Exception {
        String owner = send(post("/api/users"), null, Map.of("username", "references-" + UUID.randomUUID(),
                "displayName", "Owner", "password", "password123"), 201).get("id").asText();
        String project = send(post("/api/users/" + owner + "/projects"), owner, Map.of("name", "Mine"), 201).get("id").asText();
        String other = send(post("/api/users/" + owner + "/projects"), owner, Map.of("name", "Other"), 201).get("id").asText();
        String base = "/api/projects/" + project;
        String phase = send(post(base + "/phases"), owner, Map.of("name", "Design"), 200).get("id").asText();
        String foreignPhase = send(post("/api/projects/" + other + "/phases"), owner, Map.of("name", "Elsewhere"), 200).get("id").asText();
        String budget = send(post(base + "/finance/budgets"), owner, Map.of("name", "B"), 200).get("id").asText();

        // Budget lines: a phase of this project is kept, one of another project or an unknown id is refused.
        JsonNode line = send(post(base + "/finance/budgets/" + budget + "/lines"), owner,
                Map.of("name", "Staff", "phaseId", phase, "deliverableId", ""), 200);
        assertEquals(phase, line.get("phaseId").asText());
        assertTrue(line.get("deliverableId").isNull());
        send(post(base + "/finance/budgets/" + budget + "/lines"), owner, Map.of("name", "X", "phaseId", foreignPhase), 404);
        send(post(base + "/finance/budgets/" + budget + "/lines"), owner, Map.of("name", "X", "deliverableId", "missing"), 404);

        // Costs, commitments and donations only accept attachments of this project.
        String lineId = line.get("id").asText();
        send(post(base + "/finance/costs"), owner, Map.of("budgetLineId", lineId, "amount", 10, "costDate", "2026-03-02",
                "description", "Desk", "evidenceAssetId", "missing-asset"), 404);
        String sponsor = send(post(base + "/stakeholders/sponsors"), owner, Map.of("name", "Acme"), 200).get("id").asText();
        send(post(base + "/stakeholders/commitments"), owner, Map.of("sponsorId", sponsor, "committedAmount", 10,
                "agreementAssetId", "missing-asset"), 404);
        String donor = send(post(base + "/stakeholders/donors"), owner, Map.of("name", "Ada"), 200).get("id").asText();
        send(post(base + "/stakeholders/donations"), owner, Map.of("donorId", donor, "amount", 5, "receiptAssetId", "missing-asset"), 404);
        send(post(base + "/stakeholders/donations"), owner, Map.of("donorId", donor, "amount", 5), 200);

        // The actual amount follows the costs; a value sent by hand is ignored.
        send(post(base + "/finance/costs"), owner, Map.of("budgetLineId", lineId, "amount", 42, "costDate", "2026-03-02", "description", "Chair"), 200);
        JsonNode updated = send(put(base + "/finance/lines/" + lineId), owner, Map.of("actualAmount", 9999, "plannedAmount", 100), 200);
        assertEquals(42, updated.get("actualAmount").asDouble(), 0.0001);
        assertEquals(100, updated.get("plannedAmount").asDouble(), 0.0001);
    }

    private JsonNode send(MockHttpServletRequestBuilder request, String actor, Object body, int expected) throws Exception {
        if (actor != null) request.header("X-User-Id", actor);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(expected, response.getStatus(), request + " -> " + response.getContentAsString());
        String text = response.getContentAsString();
        return text.isBlank() ? json.getNodeFactory().nullNode() : json.readTree(text);
    }
}

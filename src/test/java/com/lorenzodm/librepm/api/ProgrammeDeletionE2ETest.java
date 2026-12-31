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

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** A deleted programme leaves nothing of itself behind, and keeps its projects; a deleted project leaves its programme. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProgrammeDeletionE2ETest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    @Test
    void programmesAndProjectsAreDeletedWithoutLeftovers() throws Exception {
        String owner = send(post("/api/users"), null, Map.of("username", "programme-" + UUID.randomUUID(),
                "displayName", "Owner", "password", "password123")).get("id").asText();
        String projects = "/api/users/" + owner + "/projects";
        String stays = send(post(projects), owner, Map.of("name", "Library")).get("id").asText();
        String goes = send(post(projects), owner, Map.of("name", "Festival")).get("id").asText();
        String programme = "/api/programmes/" + send(post("/api/programmes"), owner, Map.of("name", "Culture", "ownerId", owner)).get("id").asText();
        String id = programme.substring(programme.lastIndexOf('/') + 1);
        send(post(programme + "/projects"), owner, Map.of("projectId", stays));
        String membership = send(post(programme + "/projects"), owner, Map.of("projectId", goes)).get("id").asText();
        send(post(programme + "/milestones"), owner, Map.of("name", "Opening", "linkedProjectId", goes));

        JsonNode festival = send(get(programme + "/overview"), owner, null).get("projects").get(1);
        assertEquals("OK", festival.get("health").asText());
        assertEquals(membership, festival.get("membershipId").asText());

        send(delete(projects + "/" + goes), owner, null);
        JsonNode overview = send(get(programme + "/overview"), owner, null);
        assertEquals(1, overview.get("projectCount").asInt());
        assertEquals(1, rows("programme_memberships", id));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM programme_milestones WHERE linked_project_id = ?", Integer.class, goes));
        assertEquals("Opening", overview.get("milestones").get(0).get("name").asText());

        send(delete(programme), owner, null);
        assertEquals(0, rows("programme_memberships", id));
        assertEquals(0, rows("programme_milestones", id));
        assertEquals("Library", send(get(projects + "/" + stays), owner, null).get("name").asText());
    }

    private int rows(String table, String programme) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE programme_id = ?", Integer.class, programme);
    }

    private JsonNode send(MockHttpServletRequestBuilder request, String user, Object body) throws Exception {
        if (user != null) request.header("X-User-Id", user);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        var response = mvc.perform(request).andReturn().getResponse();
        assertEquals(2, response.getStatus() / 100, response.getContentAsString());
        return json.readTree(response.getContentAsString());
    }
}

package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.repository.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reading projects computes their health for the response but never writes: a write inside a read collided with
 * concurrent writes on SQLite (the first load after sign-in failed with "database busy") and bumped the version.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProjectReadsDoNotWriteE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void readingProjectsReportsHealthWithoutChangingThem() throws Exception {
        String username = "reads." + UUID.randomUUID().toString().substring(0, 8);
        String userId = json(mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("username", username, "email", username + "@example.test", "password", "password123"))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText();
        String projects = "/api/users/" + userId + "/projects";
        String projectId = json(mvc.perform(post(projects).contentType(MediaType.APPLICATION_JSON).content(body(Map.of("name", "Health"))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText();
        mvc.perform(post(projects + "/" + projectId + "/tasks").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("title", "Late", "deadline", "2020-01-15")))).andExpect(status().isCreated());
        Long before = projectRepository.findById(projectId).orElseThrow().getVersion();

        JsonNode one = json(mvc.perform(get(projects + "/" + projectId)).andExpect(status().isOk()).andReturn());
        assertEquals("WARNING", one.get("health").asText());
        assertEquals(1, one.get("overdueCount").asInt());
        JsonNode list = json(mvc.perform(get(projects)).andExpect(status().isOk()).andReturn());
        JsonNode listed = null;
        for (JsonNode item : list.has("content") ? list.get("content") : list) if (projectId.equals(item.get("id").asText())) listed = item;
        assertEquals("WARNING", listed.get("health").asText());

        assertEquals(before, projectRepository.findById(projectId).orElseThrow().getVersion(), "a read must not write the project");
    }

    private String body(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}

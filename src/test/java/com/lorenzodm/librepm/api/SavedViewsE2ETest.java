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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Saved table views: private to their owner, tied to a project the owner can read, and never able to take over
 * another person's view through an id sent in the request.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SavedViewsE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void viewsArePrivateAndBoundToReadableProjects() throws Exception {
        String anna = user("anna");
        String bruno = user("bruno");
        String annaProject = project(anna, "Bando");
        String brunoProject = project(bruno, "Sede");

        JsonNode brunoView = json(mvc.perform(post(views(bruno)).contentType(MediaType.APPLICATION_JSON)
                        .content(body(view("Mie", brunoProject))))
                .andExpect(status().isCreated()).andReturn());

        // An id in the request is ignored: Bruno's view is not overwritten nor taken over.
        Map<String, Object> hijack = view("Presa", annaProject);
        hijack.put("id", brunoView.get("id").asText());
        hijack.put("userId", bruno);
        JsonNode created = json(mvc.perform(post(views(anna)).contentType(MediaType.APPLICATION_JSON).content(body(hijack)))
                .andExpect(status().isCreated()).andReturn());
        assertNotEquals(brunoView.get("id").asText(), created.get("id").asText());
        assertEquals(anna, created.get("userId").asText());
        assertEquals("TABLE", created.get("viewType").asText());
        JsonNode brunoViews = json(mvc.perform(get(views(bruno) + "/project/" + brunoProject)).andExpect(status().isOk()).andReturn());
        assertEquals(1, brunoViews.size());
        assertEquals("Mie", brunoViews.get(0).get("name").asText());

        // A view of a project needs access to it, and so does listing a project's views.
        mvc.perform(post(views(anna)).contentType(MediaType.APPLICATION_JSON).content(body(view("Altrui", brunoProject))))
                .andExpect(status().isForbidden());
        mvc.perform(get(views(anna) + "/project/" + brunoProject)).andExpect(status().isForbidden());

        // Private views stay with their owner.
        JsonNode annaViews = json(mvc.perform(get(views(anna) + "/project/" + annaProject)).andExpect(status().isOk()).andReturn());
        assertEquals(1, annaViews.size());

        // Another member of the same project does not see Anna's private view, only the ones she shares.
        mvc.perform(post("/api/users/" + anna + "/projects/" + annaProject + "/members").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("userId", bruno, "role", "VIEWER"))))
                .andExpect(status().isOk());
        assertEquals(0, json(mvc.perform(get(views(bruno) + "/project/" + annaProject)).andExpect(status().isOk()).andReturn()).size());
        Map<String, Object> shared = view("Condivisa", annaProject);
        shared.put("shared", true);
        mvc.perform(post(views(anna)).contentType(MediaType.APPLICATION_JSON).content(body(shared))).andExpect(status().isCreated());
        JsonNode seenByBruno = json(mvc.perform(get(views(bruno) + "/project/" + annaProject)).andExpect(status().isOk()).andReturn());
        assertEquals(1, seenByBruno.size());
        assertEquals("Condivisa", seenByBruno.get(0).get("name").asText());

        mvc.perform(post(views(anna)).contentType(MediaType.APPLICATION_JSON).content(body(view("   ", annaProject))))
                .andExpect(status().isBadRequest());
        Map<String, Object> huge = view("Enorme", annaProject);
        huge.put("filtersJson", "x".repeat(8_001));
        mvc.perform(post(views(anna)).contentType(MediaType.APPLICATION_JSON).content(body(huge)))
                .andExpect(status().isBadRequest());
    }

    private String user(String name) throws Exception {
        String username = name + "." + UUID.randomUUID().toString().substring(0, 8);
        return json(mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("username", username, "email", username + "@example.test", "password", "password123"))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText();
    }

    private String project(String userId, String name) throws Exception {
        return json(mvc.perform(post("/api/users/" + userId + "/projects").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", name))))
                .andExpect(status().isCreated()).andReturn()).get("id").asText();
    }

    private static String views(String userId) {
        return "/api/users/" + userId + "/views";
    }

    private static Map<String, Object> view(String name, String projectId) {
        Map<String, Object> view = new HashMap<>();
        view.put("name", name);
        view.put("projectId", projectId);
        view.put("viewType", "TABLE");
        view.put("filtersJson", "{\"types\":[\"MILESTONE\"],\"overdue\":true}");
        return view;
    }

    private String body(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}

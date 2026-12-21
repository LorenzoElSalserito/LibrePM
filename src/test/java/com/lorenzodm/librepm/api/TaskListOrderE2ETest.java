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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The task list follows the order set in the Planner; a task created afterwards goes to the end. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskListOrderE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listFollowsTheSavedOrderAndNewTasksGoLast() throws Exception {
        String username = "order." + UUID.randomUUID().toString().substring(0, 8);
        String userId = id(mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "email", username + "@example.test", "password", "password123"))))
                .andExpect(status().isCreated()).andReturn());
        String projectId = id(mvc.perform(post("/api/users/" + userId + "/projects").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Ordered"))))
                .andExpect(status().isCreated()).andReturn());
        String tasks = "/api/users/" + userId + "/projects/" + projectId + "/tasks";
        String alpha = createTask(tasks, "Alpha");
        String beta = createTask(tasks, "Beta");
        String gamma = createTask(tasks, "Gamma");
        assertEquals(List.of("Alpha", "Beta", "Gamma"), titles(tasks));

        mvc.perform(put(tasks + "/reorder").contentType(MediaType.APPLICATION_JSON).content(json(List.of(gamma, alpha, beta))))
                .andExpect(status().is2xxSuccessful());
        assertEquals(List.of("Gamma", "Alpha", "Beta"), titles(tasks));

        createTask(tasks, "Delta");
        assertEquals(List.of("Gamma", "Alpha", "Beta", "Delta"), titles(tasks));
    }

    private String createTask(String tasks, String title) throws Exception {
        return id(mvc.perform(post(tasks).contentType(MediaType.APPLICATION_JSON).content(json(Map.of("title", title))))
                .andExpect(status().isCreated()).andReturn());
    }

    private List<String> titles(String tasks) throws Exception {
        List<String> out = new ArrayList<>();
        JsonNode list = objectMapper.readTree(mvc.perform(get(tasks)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        list.forEach(task -> out.add(task.get("title").asText()));
        return out;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String id(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}

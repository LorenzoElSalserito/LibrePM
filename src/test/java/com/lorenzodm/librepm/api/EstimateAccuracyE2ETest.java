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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The accuracy of the estimates compares only tasks that have both an estimate and recorded time. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EstimateAccuracyE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void tasksWithoutRecordedTimeDoNotLowerTheAverage() throws Exception {
        String user = "/api/users/" + create("/api/users", Map.of("username", "acc." + UUID.randomUUID(), "password", "password123", "displayName", "Accuracy"));
        String measured = create(user + "/projects", Map.of("name", "Measured"));
        String planned = create(user + "/projects", Map.of("name", "Only planned"));
        create(user + "/projects/" + measured + "/tasks", Map.of("title", "Longer", "estimatedEffort", 60, "actualEffort", 90));
        create(user + "/projects/" + measured + "/tasks", Map.of("title", "Shorter", "estimatedEffort", 100, "actualEffort", 90));
        create(user + "/projects/" + measured + "/tasks", Map.of("title", "Not started", "estimatedEffort", 600));
        create(user + "/projects/" + planned + "/tasks", Map.of("title", "Later", "estimatedEffort", 120));

        JsonNode all = read(get(user + "/analytics/estimates"));
        assertThat(all.get("globalDeviationPercentage").asDouble()).isEqualTo(20.0);
        assertThat(all.get("projectAnalytics")).hasSize(1);
        assertThat(all.get("projectAnalytics").get(0).get("projectId").asText()).isEqualTo(measured);
        assertThat(all.get("projectAnalytics").get(0).get("deviationPercentage").asDouble()).isEqualTo(20.0);
        assertThat(all.get("topOverestimatedTasks")).hasSize(1);
        assertThat(all.get("topOverestimatedTasks").get(0).get("taskTitle").asText()).isEqualTo("Shorter");

        assertThat(read(get(user + "/analytics/estimates").param("projectId", planned)).get("projectAnalytics")).isEmpty();
    }

    private String create(String url, Map<String, Object> body) throws Exception {
        String answer = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(answer).get("id").asText();
    }

    private JsonNode read(MockHttpServletRequestBuilder request) throws Exception {
        return objectMapper.readTree(mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
}

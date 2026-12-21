package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project register: projects are numbered LPM-year-number in one sequence per year, tasks inside their
 * project; numbers are given once and never reused, also when many rows are created in one transaction.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProjectRegisterNumbersE2ETest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void projectsAndTasksGetConsecutiveRegisterNumbersThatAreNeverReused() throws Exception {
        String userId = createUser("reg");
        JsonNode first = createProject(userId, "Register one");
        JsonNode second = createProject(userId, "Register two");
        String year = String.valueOf(Year.now(ZoneOffset.UTC).getValue());
        assertTrue(first.get("reference").asText().matches("LPM-" + year + "-\\d{3,}"), first.get("reference").asText());
        assertEquals(number(first) + 1, number(second));

        String projectId = first.get("id").asText();
        JsonNode taskA = createTask(userId, projectId, "First task");
        JsonNode taskB = createTask(userId, projectId, "Second task");
        assertEquals(1, taskA.get("referenceNumber").asInt());
        assertEquals(2, taskB.get("referenceNumber").asInt());
        assertEquals(1, createTask(userId, second.get("id").asText(), "Other project").get("referenceNumber").asInt());

        mvc.perform(delete(tasksPath(userId, projectId) + "/" + taskB.get("id").asText())).andExpect(status().is2xxSuccessful());
        assertEquals(3, createTask(userId, projectId, "After a deletion").get("referenceNumber").asInt());

        MvcResult read = mvc.perform(get(projectsPath(userId) + "/" + projectId)).andExpect(status().isOk()).andReturn();
        assertEquals(first.get("reference").asText(), objectMapper.readTree(read.getResponse().getContentAsString()).get("reference").asText());

        // Every printed report carries the register code at the top.
        MvcResult report = mvc.perform(get("/api/projects/" + projectId + "/report").header("X-User-Id", userId))
                .andExpect(status().isOk()).andReturn();
        try (PDDocument pdf = PDDocument.load(report.getResponse().getContentAsByteArray())) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.startsWith(first.get("reference").asText()), text.substring(0, Math.min(80, text.length())));
        }
    }

    @Test
    void reportsOpenWithTheBandOfPhasesAndTheirStateInWords() throws Exception {
        String userId = createUser("band");
        JsonNode project = createProject(userId, "Dossier");
        String projectId = project.get("id").asText();
        List<String> ids = new ArrayList<>();
        for (String name : List.of("Kick-off", "Delivery", "Closure")) {
            MvcResult phase = mvc.perform(post("/api/projects/" + projectId + "/phases").header("X-User-Id", userId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("name", name, "sortOrder", ids.size()))))
                    .andExpect(status().isOk()).andReturn();
            ids.add(idFrom(phase));
        }
        mvc.perform(put("/api/projects/" + projectId + "/phases/" + ids.get(0)).header("X-User-Id", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "Kick-off", "status", "COMPLETED")))).andExpect(status().isOk());
        mvc.perform(put("/api/projects/" + projectId + "/phases/" + ids.get(1)).header("X-User-Id", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "Delivery", "status", "IN_PROGRESS")))).andExpect(status().isOk());

        MvcResult report = mvc.perform(get("/api/projects/" + projectId + "/report").header("X-User-Id", userId))
                .andExpect(status().isOk()).andReturn();
        try (PDDocument pdf = PDDocument.load(report.getResponse().getContentAsByteArray())) {
            String text = new PDFTextStripper().getText(pdf).replaceAll("\\s+", " ");
            assertTrue(text.startsWith(project.get("reference").asText()), text.substring(0, Math.min(80, text.length())));
            assertTrue(text.contains("Phase 1 Kick-off Completed Phase 2 Delivery In progress (current) Phase 3 Closure Not started"),
                    text.substring(0, Math.min(200, text.length())));
        }
    }

    @Test
    void tasksCreatedTogetherFromATemplateGetDistinctNumbers() throws Exception {
        String userId = createUser("tpl");
        String structure = objectMapper.writeValueAsString(Map.of("phases", List.of(
                Map.of("name", "Phase A", "tasks", List.of(Map.of("title", "A1"), Map.of("title", "A2"))),
                Map.of("name", "Phase B", "tasks", List.of(Map.of("title", "B1"))))));
        MvcResult template = mvc.perform(post("/api/templates").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Register template " + UUID.randomUUID(), "structureJson", structure))))
                .andExpect(status().isCreated()).andReturn();
        MvcResult created = mvc.perform(post(projectsPath(userId) + "/from-template/" + idFrom(template))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("projectName", "From template"))))
                .andExpect(status().isCreated()).andReturn();
        String projectId = idFrom(created);

        MvcResult tasks = mvc.perform(get(tasksPath(userId, projectId))).andExpect(status().isOk()).andReturn();
        List<Integer> numbers = new ArrayList<>();
        for (JsonNode task : objectMapper.readTree(tasks.getResponse().getContentAsString())) numbers.add(task.get("referenceNumber").asInt());
        numbers.sort(Integer::compare);
        List<Integer> expected = new ArrayList<>();
        for (int i = 1; i <= numbers.size(); i++) expected.add(i);
        assertTrue(numbers.size() >= 3, "template tasks: " + numbers);
        assertEquals(expected, numbers);
    }

    private int number(JsonNode project) {
        String reference = project.get("reference").asText();
        return Integer.parseInt(reference.substring(reference.lastIndexOf('-') + 1));
    }

    private String createUser(String prefix) throws Exception {
        String username = prefix + "." + UUID.randomUUID().toString().substring(0, 8);
        MvcResult result = mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "email", username + "@example.test",
                                "password", "password123", "displayName", username))))
                .andExpect(status().isCreated()).andReturn();
        return idFrom(result);
    }

    private JsonNode createProject(String userId, String name) throws Exception {
        MvcResult result = mvc.perform(post(projectsPath(userId)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode createTask(String userId, String projectId, String title) throws Exception {
        MvcResult result = mvc.perform(post(tasksPath(userId, projectId)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", title))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String projectsPath(String userId) {
        return "/api/users/" + userId + "/projects";
    }

    private String tasksPath(String userId, String projectId) {
        return projectsPath(userId) + "/" + projectId + "/tasks";
    }

    private String idFrom(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}

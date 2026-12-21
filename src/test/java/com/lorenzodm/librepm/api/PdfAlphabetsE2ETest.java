package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Names in Greek or Cyrillic print in every PDF the app makes: the app's font (Outfit) has no such letters, so the
 * embedded Noto Sans answers for them, and the text can still be found and copied.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PdfAlphabetsE2ETest {

    private static final String GREEK = "Συνέλευση μελών";
    private static final String CYRILLIC = "Собрание участников";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void greekAndCyrillicPrintInTheProjectReportAndTheMeetingMinutes() throws Exception {
        String owner = send("/api/users", null, Map.of("username", "pdf-" + UUID.randomUUID(), "displayName", "Ελένη Петрова",
                "password", "password123")).get("id").asText();
        String project = send("/api/users/" + owner + "/projects", owner, Map.of("name", GREEK + " · " + CYRILLIC)).get("id").asText();
        String meeting = send("/api/projects/" + project + "/meetings", owner, Map.of("title", CYRILLIC + " — " + GREEK,
                "startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T11:00")).get("id").asText();

        check(pdf("/api/projects/" + project + "/report", owner));
        check(pdf("/api/projects/" + project + "/meetings/" + meeting + "/pdf?lang=it", owner));
    }

    private void check(byte[] bytes) throws Exception {
        try (PDDocument pdf = PDDocument.load(bytes)) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains(GREEK) && text.contains(CYRILLIC), text);
            Set<String> fonts = new TreeSet<>();
            for (PDPage page : pdf.getPages()) {
                for (COSName name : page.getResources().getFontNames()) {
                    PDFont font = page.getResources().getFont(name);
                    fonts.add(font.getName() + (font.isEmbedded() ? "" : " (not embedded)"));
                }
            }
            assertTrue(fonts.stream().anyMatch(f -> f.contains("Outfit") && !f.contains("not embedded")), fonts.toString());
            assertTrue(fonts.stream().anyMatch(f -> f.contains("NotoSans") && !f.contains("not embedded")), fonts.toString());
            assertTrue(fonts.stream().noneMatch(f -> f.contains("not embedded")), "every font travels with the document: " + fonts);
        }
    }

    private byte[] pdf(String path, String actor) throws Exception {
        return mvc.perform(get(path).header("X-User-Id", actor)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
    }

    private JsonNode send(String path, String actor, Object body) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (actor != null) request.header("X-User-Id", actor);
        return json.readTree(mvc.perform(request).andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString());
    }
}

package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.service.TableReader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * The ODS and XLSX reports end their first sheet with the notice the other app of the suite writes: organisation,
 * document, when it was made and the clause asking to check the document, in the language of the request.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportNoticeE2ETest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void spreadsheetsCarryTheNoticeWithOrganisationDocumentDateAndClause() throws Exception {
        String owner = json.readTree(send(post("/api/users"), null, Map.of("username", "notice-" + UUID.randomUUID(),
                "displayName", "Owner", "password", "password123"))).get("id").asText();
        String project = json.readTree(send(post("/api/users/" + owner + "/projects"), owner, Map.of("name", "Festival"))).get("id").asText();
        String stake = "/api/projects/" + project + "/stakeholders";
        send(post(stake + "/partners"), owner, Map.of("name", "Associazione Partner", "roleInProject", "PARTNER"));
        send(post(stake + "/partners"), owner, Map.of("name", "Coop Aurora", "roleInProject", "COORDINATOR"));

        for (String format : List.of("ods", "xlsx")) {
            List<List<String>> first = TableReader.read("r." + format,
                    send(get("/api/projects/" + project + "/reports/budget?format=" + format + "&lang=it"), owner, null)).get(0).rows();
            int at = first.indexOf(List.of("Avvertenza"));
            assertTrue(at > 0, format + ": " + first);
            assertEquals(List.of("Organizzazione", "Coop Aurora"), first.get(at + 1), "the coordinating partner");
            assertEquals("Documento", first.get(at + 2).get(0));
            assertTrue(first.get(at + 2).get(1).contains("Festival"), first.get(at + 2).toString());
            assertEquals("Generato il", first.get(at + 3).get(0));
            assertTrue(first.get(at + 3).get(1).matches(".*\\d{4}.*\\d{1,2}[:.]\\d{2}.*"), "date and time: " + first.get(at + 3));
            assertEquals(List.of("LibrePM può commettere errori: controllare sempre i documenti prima di inoltrarli."), first.get(at + 4));
            assertEquals(at + 5, first.size(), "the notice ends the sheet");
        }

        // Spanning projects (portfolio), there is no single organisation; French follows its typography.
        List<List<String>> portfolio = TableReader.read("p.xlsx",
                send(get("/api/users/" + owner + "/reports/portfolio?format=xlsx&lang=fr"), owner, null)).get(0).rows();
        int at = portfolio.indexOf(List.of("Avertissement"));
        assertTrue(at > 0, portfolio.toString());
        assertEquals("Document", portfolio.get(at + 1).get(0));
        assertEquals(List.of("LibrePM peut se tromper : vérifiez toujours les documents avant de les transmettre."), portfolio.get(at + 3));
    }

    @Test
    void everyInterfaceLanguageHasItsOwnNotice() throws Exception {
        for (String language : List.of("it", "de", "es", "fr", "nl", "pl", "pt")) {
            ResourceBundle bundle = ResourceBundle.getBundle("reports.labels", Locale.forLanguageTag(language),
                    ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
            ResourceBundle english = ResourceBundle.getBundle("reports.labels", Locale.ROOT);
            // The language's own file, not the English one a bundle falls back to.
            Properties own = new Properties();
            try (var in = getClass().getResourceAsStream("/reports/labels_" + language + ".properties")) {
                own.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            for (String key : List.of("notice.title", "notice.organization", "notice.document", "notice.clause", "generated")) {
                assertTrue(own.containsKey(key), language + " " + key);
            }
            // «Organisation» and «Document» are the same word in some languages; the title and the clause never are.
            for (String key : List.of("notice.title", "notice.clause")) {
                assertNotEquals(english.getString(key), bundle.getString(key), language + " " + key);
            }
            assertTrue(bundle.getString("notice.clause").contains("LibrePM"), language);
        }
    }

    private byte[] send(MockHttpServletRequestBuilder request, String actor, Object body) throws Exception {
        if (actor != null) request.header("X-User-Id", actor);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        var response = mvc.perform(request).andReturn().getResponse();
        assertTrue(response.getStatus() < 300, request + " -> " + response.getStatus() + " " + response.getContentAsString());
        return response.getContentAsByteArray();
    }
}

package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Budgets with their states, revisions and history, planned costs from quantity and unit cost, hourly rates and the
 * cost of recorded time, the summary of the budget in force, the report of a period and finance in the workspace
 * export, on a real SQLite database built by the migrations.
 */
class FinanceBudgetE2ETest {

    @TempDir static Path data;
    private static ConfigurableApplicationContext context;
    private static String base;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() {
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    @Test
    void anApprovedBudgetKeepsItsPlanAndARevisionTakesOverItsCosts() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Bilancio");
        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Piano", "currency", "eur"), 200).get("id").asText();
        assertEquals("EUR", budgetField(owner, finance, budget, "currency"));
        String travel = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Trasferte", "category", "TRAVEL", "plannedAmount", 1000), 200).get("id").asText();
        // Quantity times unit cost makes the planned amount.
        JsonNode staff = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Personale", "category", "PERSONNEL", "quantity", 10, "unitCost", 45.5), 200);
        assertEquals(455.0, staff.get("plannedAmount").asDouble(), 0.001);
        send("POST", finance + "/budgets/" + budget + "/lines", owner, Map.of("name", "X", "category", "NOPE"), 400);
        send("POST", finance + "/budgets", owner, Map.of("name", "Valuta", "currency", "EURO"), 400);

        // Only a draft is approved; nothing revises a draft.
        send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 409);
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 409);

        // Approved: planned figures, name and lines are locked; committed and forecast still move; costs are recorded.
        send("PUT", finance + "/budgets/" + budget, owner, Map.of("name", "Altro"), 409);
        send("PUT", finance + "/lines/" + travel, owner, Map.of("plannedAmount", 2000), 409);
        send("POST", finance + "/budgets/" + budget + "/lines", owner, Map.of("name", "Nuova"), 409);
        send("DELETE", finance + "/lines/" + travel, owner, null, 409);
        send("DELETE", finance + "/budgets/" + budget, owner, null, 409);
        send("PUT", finance + "/lines/" + travel, owner, Map.of("plannedAmount", 1000, "committedAmount", 200, "forecastAmount", 900), 200);
        String train = send("POST", finance + "/costs", owner, Map.of("budgetLineId", travel, "amount", 120,
                "costDate", "2031-03-02", "description", "Treno"), 200).get("id").asText();
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", travel, "amount", 80,
                "costDate", "2031-04-10", "description", "Bus"), 200);
        String grant = send("POST", finance + "/funding", owner, Map.of("name", "Bando", "totalAmount", 900), 200).get("id").asText();
        send("POST", finance + "/allocations", owner, Map.of("fundingSourceId", grant, "budgetLineId", travel, "allocatedAmount", 300), 200);

        // A second budget is not approved while one is in force.
        String rival = send("POST", finance + "/budgets", owner, Map.of("name", "Rivale"), 200).get("id").asText();
        send("POST", finance + "/budgets/" + rival + "/approve", owner, null, 409);
        send("DELETE", finance + "/budgets/" + rival, owner, null, 204);

        // The revision is a draft that points at the approved lines; one revision at a time.
        JsonNode revision = send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 200);
        String revised = revision.get("id").asText();
        assertEquals(2, revision.get("version").asInt());
        assertEquals("DRAFT", revision.get("status").asText());
        send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 409);
        Map<String, JsonNode> lines = lines(owner, finance, revised);
        JsonNode travelCopy = lines.get("Trasferte");
        assertEquals(travel, travelCopy.get("sourceLineId").asText());
        assertEquals(0.0, travelCopy.get("actualAmount").asDouble(), 0.001, "no actual without its costs");
        assertEquals("APPROVED", budgetField(owner, finance, budget, "status"), "the approved budget stays in force");
        // A line carrying recorded costs stays in the revision.
        send("DELETE", finance + "/lines/" + travelCopy.get("id").asText(), owner, null, 409);
        send("PUT", finance + "/lines/" + travelCopy.get("id").asText(), owner, Map.of("plannedAmount", 1500), 200);
        send("DELETE", finance + "/lines/" + lines.get("Personale").get("id").asText(), owner, null, 204);

        // Approving the revision supersedes the source and moves costs and funding onto the revised lines.
        send("POST", finance + "/budgets/" + revised + "/approve", owner, null, 200);
        assertEquals("SUPERSEDED", budgetField(owner, finance, budget, "status"));
        JsonNode moved = lines(owner, finance, revised).get("Trasferte");
        assertEquals(200.0, moved.get("actualAmount").asDouble(), 0.001);
        assertEquals(1500.0, moved.get("plannedAmount").asDouble(), 0.001);
        assertEquals(0.0, lines(owner, finance, budget).get("Trasferte").get("actualAmount").asDouble(), 0.001);
        assertEquals(2, send("GET", finance + "/costs?budgetLineId=" + moved.get("id").asText(), owner, null, 200).size());
        JsonNode allocation = send("GET", finance + "/funding/" + grant + "/allocations", owner, null, 200).get(0);
        assertEquals(moved.get("id").asText(), allocation.get("budgetLineId").asText());
        // The superseded budget is read only, costs included.
        send("PUT", finance + "/lines/" + travel, owner, Map.of("committedAmount", 1), 409);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", travel, "amount", 5,
                "costDate", "2031-03-02", "description", "Tardi"), 409);
        send("PUT", finance + "/costs/" + train, owner, Map.of("amount", 130), 200);
        assertEquals(210.0, lines(owner, finance, revised).get("Trasferte").get("actualAmount").asDouble(), 0.001);

        // The history follows the budget across its versions, newest first.
        JsonNode history = send("GET", finance + "/budgets/" + revised + "/history", owner, null, 200);
        List<String> actions = new ArrayList<>();
        history.forEach(event -> actions.add(event.get("version").asInt() + ":" + event.get("action").asText()));
        assertEquals("2:APPROVAL_GRANTED", actions.get(0));
        assertTrue(actions.contains("1:STATUS_CHANGED"), actions.toString());
        assertTrue(actions.contains("2:DELETED"), actions.toString());
        assertTrue(actions.contains("1:APPROVAL_GRANTED"), actions.toString());
        assertTrue(actions.contains("1:CREATED"), actions.toString());
        JsonNode plannedChange = null;
        for (JsonNode event : history) {
            if ("plannedAmount".equals(event.path("details").path("field").asText())) plannedChange = event;
        }
        assertNotNull(plannedChange);
        assertEquals("1000.00", plannedChange.get("details").get("oldValue").asText());
        assertEquals("1500.00", plannedChange.get("details").get("newValue").asText());
        assertEquals("Titolare", plannedChange.get("userName").asText());
    }

    @Test
    void ratesPriceRecordedTimeAndTheSummaryAndReportShowIt() throws Exception {
        String owner = user("Responsabile");
        String colleague = user("Collega");
        String viewer = user("Lettore");
        String outsider = user("Esterno");
        String project = project(owner, "Costi");
        member(owner, project, colleague, "EDITOR");
        member(owner, project, viewer, "VIEWER");
        String finance = "/api/projects/" + project + "/finance";
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Analisi"), 201).get("id").asText();

        // A project rate and a member's own rate; periods of the same rate never overlap.
        String projectRate = send("POST", finance + "/rates", owner,
                Map.of("hourlyRate", 40, "effectiveFrom", "2031-01-01"), 200).get("id").asText();
        send("POST", finance + "/rates", owner, Map.of("hourlyRate", 50, "effectiveFrom", "2031-06-01"), 409);
        send("POST", finance + "/rates", owner, Map.of("userId", colleague, "hourlyRate", 60,
                "effectiveFrom", "2031-02-01", "effectiveTo", "2031-12-31"), 200);
        send("POST", finance + "/rates", owner, Map.of("userId", outsider, "hourlyRate", 10, "effectiveFrom", "2031-01-01"), 400);
        send("POST", finance + "/rates", owner, Map.of("hourlyRate", -1, "effectiveFrom", "2032-01-01"), 400);
        send("POST", finance + "/rates", owner, Map.of("userId", colleague, "hourlyRate", 1,
                "effectiveFrom", "2033-02-01", "effectiveTo", "2033-01-01"), 400);
        send("GET", finance + "/rates", viewer, null, 200);
        send("POST", finance + "/rates", viewer, Map.of("hourlyRate", 1, "effectiveFrom", "2040-01-01"), 403);
        send("GET", finance + "/rates", outsider, null, 403);
        // The old open route stays gone.
        send("GET", "/api/rate-cards?scope=PROJECT&entityId=" + project, owner, null, 404);
        // An update keeps what it does not mention.
        JsonNode closed = send("PUT", finance + "/rates/" + projectRate, owner, Map.of("effectiveTo", "2031-12-31"), 200);
        assertEquals(40.0, closed.get("hourlyRate").asDouble(), 0.001);
        assertEquals("2031-01-01", closed.get("effectiveFrom").asText());

        // Time: the owner's at the project rate, the colleague's at their own rate, one hour before any rate.
        entry(owner, task, "2031-01-15", 90);
        entry(colleague, task, "2031-03-10", 120);
        entry(owner, task, "2030-12-20", 60);

        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Costi"), 200).get("id").asText();
        String staff = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Personale", "category", "PERSONNEL", "plannedAmount", 500), 200).get("id").asText();
        String supplies = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Forniture", "category", "SUPPLIERS", "plannedAmount", 1000), 200).get("id").asText();
        send("PUT", finance + "/lines/" + supplies, owner, Map.of("committedAmount", 300), 200);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", supplies, "amount", 250,
                "costDate", "2031-03-05", "description", "Carta"), 200);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", staff, "amount", 100,
                "costDate", "2031-05-01", "description", "Consulenza"), 200);
        String cancelled = send("POST", finance + "/funding", owner, Map.of("name", "Ritirato", "totalAmount", 5000), 200).get("id").asText();
        send("PUT", finance + "/funding/" + cancelled, owner, Map.of("status", "CANCELLED"), 200);
        send("POST", finance + "/funding", owner, Map.of("name", "Fondo", "totalAmount", 1200), 200);

        JsonNode summary = send("GET", finance + "/analytics", viewer, null, 200);
        assertEquals(budget, summary.get("budgetId").asText());
        assertEquals(1500.0, summary.get("totalPlanned").asDouble(), 0.001);
        assertEquals(350.0, summary.get("totalActual").asDouble(), 0.001);
        assertEquals(300.0, summary.get("totalCommitted").asDouble(), 0.001);
        assertEquals(850.0, summary.get("totalAvailable").asDouble(), 0.001);
        assertEquals(1.5 * 40 + 2 * 60, summary.get("laborCost").asDouble(), 0.001);
        assertEquals(4.5, summary.get("laborHours").asDouble(), 0.001);
        assertEquals(1.0, summary.get("unratedHours").asDouble(), 0.001);
        assertEquals(500.0, summary.get("personnelPlanned").asDouble(), 0.001);
        assertEquals(1200.0, summary.get("totalFunding").asDouble(), 0.001, "cancelled funding is left out");

        JsonNode report = send("GET", finance + "/report?from=2031-01-01&to=2031-03-31", viewer, null, 200);
        JsonNode months = report.get("months");
        assertEquals(3, months.size());
        assertEquals("2031-01", months.get(0).get("month").asText());
        assertEquals(60.0, months.get(0).get("labor").asDouble(), 0.001);
        assertEquals(0.0, months.get(1).get("total").asDouble(), 0.001);
        assertEquals(250.0, months.get(2).get("byCategory").get("SUPPLIERS").asDouble(), 0.001);
        assertEquals(120.0, months.get(2).get("labor").asDouble(), 0.001);
        assertEquals(370.0, months.get(2).get("total").asDouble(), 0.001);
        assertEquals(250.0, report.get("totalCosts").asDouble(), 0.001);
        assertEquals(430.0, report.get("total").asDouble(), 0.001);
        assertEquals(0.0, report.get("unratedHours").asDouble(), 0.001);
        send("GET", finance + "/report?from=2031-04-01&to=2031-03-01", owner, null, 400);
        send("GET", finance + "/report?from=2020-01-01&to=2031-03-01", owner, null, 400);
        send("GET", finance + "/report", owner, null, 400);
        send("GET", finance + "/report?from=2031-01-01&to=2031-03-31", outsider, null, 403);
    }

    @Test
    void theWorkspaceExportCarriesFinanceAndTheImportRestoresIt() throws Exception {
        String owner = user("Esportatore");
        String project = project(owner, "Da esportare");
        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Esportato", "totalAmount", 2000), 200).get("id").asText();
        String line = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Viaggi", "category", "TRAVEL", "quantity", 4, "unitCost", 100), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 75,
                "costDate", "2031-02-02", "description", "Volo"), 200);
        String fund = send("POST", finance + "/funding", owner, Map.of("name", "Sponsor", "totalAmount", 800), 200).get("id").asText();
        send("POST", finance + "/allocations", owner, Map.of("fundingSourceId", fund, "budgetLineId", line, "allocatedAmount", 200), 200);
        send("POST", finance + "/rates", owner, Map.of("hourlyRate", 33, "effectiveFrom", "2031-01-01"), 200);

        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        String other = user("Importatore");
        send("POST", "/api/users/" + other + "/workspace/import", other, json.convertValue(exported, Map.class), 200);
        String imported = null;
        for (JsonNode p : send("GET", "/api/users/" + other + "/projects", other, null, 200)) {
            if ("Da esportare".equals(p.get("name").asText())) imported = p.get("id").asText();
        }
        assertNotNull(imported);
        String importedFinance = "/api/projects/" + imported + "/finance";
        JsonNode budgets = send("GET", importedFinance + "/budgets", other, null, 200);
        assertEquals(1, budgets.size());
        assertEquals("APPROVED", budgets.get(0).get("status").asText());
        JsonNode importedLine = send("GET", importedFinance + "/budgets/" + budgets.get(0).get("id").asText() + "/lines", other, null, 200).get(0);
        assertEquals(400.0, importedLine.get("plannedAmount").asDouble(), 0.001);
        assertEquals(4.0, importedLine.get("quantity").asDouble(), 0.001);
        assertEquals(75.0, importedLine.get("actualAmount").asDouble(), 0.001);
        assertEquals(1, send("GET", importedFinance + "/costs", other, null, 200).size());
        JsonNode funds = send("GET", importedFinance + "/funding", other, null, 200);
        assertEquals(1, funds.size());
        assertEquals(1, send("GET", importedFinance + "/funding/" + funds.get(0).get("id").asText() + "/allocations", other, null, 200).size());
        assertEquals(33.0, send("GET", importedFinance + "/rates", other, null, 200).get(0).get("hourlyRate").asDouble(), 0.001);
    }

    @Test
    void costsRecordedOnARevisionStillCountWhenItComesIntoForce() throws Exception {
        String owner = user("Revisora");
        String project = project(owner, "Costi sulla revisione");
        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Piano"), 200).get("id").asText();
        String hall = send("POST", finance + "/budgets/" + budget + "/lines", owner, Map.of("name", "Sala", "plannedAmount", 500), 200).get("id").asText();
        String print = send("POST", finance + "/budgets/" + budget + "/lines", owner, Map.of("name", "Stampa", "plannedAmount", 100), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", hall, "amount", 100, "costDate", "2031-01-10", "description", "Acconto"), 200);
        String fund = send("POST", finance + "/funding", owner, Map.of("name", "Comune", "totalAmount", 300), 200).get("id").asText();
        String allocation = send("POST", finance + "/allocations", owner,
                Map.of("fundingSourceId", fund, "budgetLineId", print, "allocatedAmount", 50), 200).get("id").asText();

        String revision = send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 200).get("id").asText();
        Map<String, JsonNode> copies = lines(owner, finance, revision);
        // A copied line carrying funding of the budget in force stays, like one carrying costs.
        send("DELETE", finance + "/lines/" + copies.get("Stampa").get("id").asText(), owner, null, 409);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", copies.get("Sala").get("id").asText(), "amount", 50,
                "costDate", "2031-01-12", "description", "Saldo"), 200);
        send("POST", finance + "/budgets/" + revision + "/approve", owner, null, 200);

        Map<String, JsonNode> inForce = lines(owner, finance, revision);
        assertEquals(150.0, inForce.get("Sala").get("actualAmount").asDouble(), 0.001);
        assertEquals(150.0, send("GET", finance + "/analytics", owner, null, 200).get("totalActual").asDouble(), 0.001);
        assertEquals(0.0, lines(owner, finance, budget).get("Sala").get("actualAmount").asDouble(), 0.001);
        // Funding moved with its line.
        JsonNode moved = send("GET", finance + "/funding/" + fund + "/allocations", owner, null, 200).get(0);
        assertEquals(allocation, moved.get("id").asText());
        assertEquals(inForce.get("Stampa").get("id").asText(), moved.get("budgetLineId").asText());
        // Funding currency follows the same rule as budgets and rates.
        send("POST", finance + "/funding", owner, Map.of("name", "Estero", "currency", "EURO"), 400);
        send("PUT", finance + "/funding/" + fund, owner, Map.of("currency", "us"), 400);
        assertEquals("CHF", send("PUT", finance + "/funding/" + fund, owner, Map.of("currency", "chf"), 200).get("currency").asText());
    }

    @Test
    void aWorkspaceImportSkipsAFaultyRateAndKeepsOneBudgetInForce() throws Exception {
        String owner = user("Fonte");
        String project = project(owner, "File non conforme");
        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Primo"), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        send("POST", finance + "/rates", owner, Map.of("hourlyRate", 30, "effectiveFrom", "2031-01-01"), 200);

        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        com.fasterxml.jackson.databind.node.ObjectNode financeNode = null;
        for (JsonNode p : exported.get("projects")) {
            if ("File non conforme".equals(p.get("name").asText())) financeNode = (com.fasterxml.jackson.databind.node.ObjectNode) p.get("finance");
        }
        assertNotNull(financeNode);
        com.fasterxml.jackson.databind.node.ArrayNode budgets = (com.fasterxml.jackson.databind.node.ArrayNode) financeNode.get("budgets");
        com.fasterxml.jackson.databind.node.ObjectNode second = budgets.get(0).deepCopy();
        second.put("name", "Secondo");
        second.remove(List.of("ref", "lines"));
        budgets.add(second);
        com.fasterxml.jackson.databind.node.ArrayNode rates = (com.fasterxml.jackson.databind.node.ArrayNode) financeNode.get("rates");
        rates.addObject().put("hourlyRate", 40).put("effectiveFrom", "2031-06-01");
        rates.addObject().put("effectiveFrom", "2032-01-01");

        String other = user("Destinazione");
        JsonNode summary = send("POST", "/api/users/" + other + "/workspace/import", other, json.convertValue(exported, Map.class), 200);
        String warnings = summary.get("warnings").toString();
        assertTrue(warnings.contains("A rate of project 'File non conforme' was skipped"), warnings);
        assertTrue(warnings.contains("was imported as replaced"), warnings);
        String imported = null;
        for (JsonNode p : send("GET", "/api/users/" + other + "/projects", other, null, 200)) {
            if ("File non conforme".equals(p.get("name").asText())) imported = p.get("id").asText();
        }
        assertNotNull(imported);
        String importedFinance = "/api/projects/" + imported + "/finance";
        Map<String, String> statuses = new HashMap<>();
        send("GET", importedFinance + "/budgets", other, null, 200).forEach(b -> statuses.put(b.get("name").asText(), b.get("status").asText()));
        assertEquals(Map.of("Primo", "APPROVED", "Secondo", "SUPERSEDED"), statuses);
        JsonNode importedRates = send("GET", importedFinance + "/rates", other, null, 200);
        assertEquals(1, importedRates.size());
        assertEquals(30.0, importedRates.get(0).get("hourlyRate").asDouble(), 0.001);
    }

    private void entry(String actor, String task, String day, int minutes) throws Exception {
        send("POST", "/api/time-entries", actor, Map.of("taskId", task, "entryDate", day, "durationMinutes", minutes), 201);
    }

    private Map<String, JsonNode> lines(String actor, String finance, String budget) throws Exception {
        Map<String, JsonNode> byName = new HashMap<>();
        send("GET", finance + "/budgets/" + budget + "/lines", actor, null, 200).forEach(l -> byName.put(l.get("name").asText(), l));
        return byName;
    }

    private String budgetField(String actor, String finance, String budget, String field) throws Exception {
        for (JsonNode b : send("GET", finance + "/budgets", actor, null, 200)) {
            if (budget.equals(b.get("id").asText())) return b.get(field).asText();
        }
        throw new AssertionError("Budget not listed: " + budget);
    }

    private void member(String owner, String project, String user, String role) throws Exception {
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner,
                Map.of("userId", user, "role", role), 200);
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "finance-" + UUID.randomUUID(),
                "displayName", label, "password", "password123"), 201).get("id").asText();
    }

    private String project(String owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", name), 201).get("id").asText();
    }

    private JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}

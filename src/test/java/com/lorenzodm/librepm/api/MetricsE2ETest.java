package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.service.MetricRegistry;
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
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The metric registry on a real SQLite database: a project's metrics from its tasks, milestones, risks, budget,
 * funding, obligations and reports, each with its level; budget and grant figures only for who may read them; the
 * portfolio of the projects a person reads, and nothing measured per person.
 */
class MetricsE2ETest {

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
    void aProjectAndThePortfolioAreMeasuredFromTheRegistry() throws Exception {
        String owner = user("metriche.titolare", "Titolare");
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Festival"), 201).get("id").asText();
        String tasks = "/api/users/" + owner + "/projects/" + project + "/tasks";
        LocalDate today = LocalDate.now();
        send("POST", tasks, owner, Map.of("title", "Locandina", "deadline", today.minusDays(2).toString()), 201);
        send("POST", tasks, owner, Map.of("title", "Palco", "deadline", today.plusDays(10).toString()), 201);
        send("POST", tasks, owner, Map.of("title", "Apertura", "type", "MILESTONE", "deadline", today.minusDays(20).toString()), 201);
        send("POST", tasks, owner, Map.of("title", "Chiusura", "type", "MILESTONE", "deadline", today.plusDays(30).toString()), 201);
        send("POST", "/api/users/" + owner + "/projects/" + project + "/risks", owner,
                Map.of("description", "Pioggia", "probability", "MEDIUM", "impact", "HIGH"), 201);

        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Piano", "currency", "EUR"), 200).get("id").asText();
        String line = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Trasferte", "category", "TRAVEL", "plannedAmount", 1000), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 900, "costDate", today.toString(), "description", "Acconto"), 200);
        send("POST", finance + "/funding", owner, Map.of("name", "Comune", "totalAmount", 600), 200);

        String grants = "/api/projects/" + project + "/grants";
        send("POST", grants + "/obligations", owner, Map.of("title", "Rendiconto", "deadline", today.minusDays(1).toString()), 200);
        send("POST", grants + "/obligations", owner, Map.of("title", "Logo", "deadline", today.plusDays(5).toString()), 200);
        send("POST", grants + "/reporting-periods", owner, Map.of("name", "Q1", "periodStart", today.minusDays(90).toString(),
                "periodEnd", today.minusDays(30).toString(), "dueDate", today.minusDays(3).toString()), 200);

        Map<String, JsonNode> metrics = byId(send("GET", "/api/projects/" + project + "/metrics", owner, null, 200));
        assertEquals(0.0, value(metrics, "completion"), "none of the four tasks is done");
        assertEquals(2.0, value(metrics, "overdue_tasks"), "the late milestone is an overdue task too, as in the project health");
        assertEquals("WARNING", metrics.get("overdue_tasks").get("level").asText(), "the project's threshold, as its health");
        assertEquals(1.0, value(metrics, "late_milestones"));
        assertEquals(20.0, value(metrics, "milestone_slippage_days"));
        assertEquals("CRITICAL", metrics.get("milestone_slippage_days").get("level").asText());
        assertEquals(1.0, value(metrics, "high_risks"));
        assertEquals(1000.0, value(metrics, "budget_planned"));
        assertEquals("EUR", metrics.get("budget_planned").get("currency").asText());
        assertEquals(900.0, value(metrics, "budget_actual"));
        assertEquals(100.0, value(metrics, "budget_variance"), "planned minus actual");
        assertEquals(90.0, value(metrics, "budget_burn"));
        assertEquals("WARNING", metrics.get("budget_burn").get("level").asText());
        assertEquals(60.0, value(metrics, "funding_coverage"));
        assertEquals("WARNING", metrics.get("funding_coverage").get("level").asText());
        assertEquals(1.0, value(metrics, "obligations_due_soon"));
        assertEquals(1.0, value(metrics, "obligations_overdue"));
        assertEquals(1.0, value(metrics, "reports_overdue"));

        // Every metric of the registry is an aggregate: no person is ever its subject.
        for (MetricRegistry.Definition d : context.getBean(MetricRegistry.class).definitions()) {
            assertFalse(d.id().matches(".*(user|person|member|people|productivity|score|rank).*"), d.id());
        }
        for (JsonNode m : send("GET", "/api/projects/" + project + "/metrics", owner, null, 200)) {
            assertEquals(Set.of("id", "unit", "better", "value", "currency", "level"), fields(m));
        }

        // An empty project measures nothing yet, rather than zero.
        String empty = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Archivio storico"), 201).get("id").asText();
        Map<String, JsonNode> none = byId(send("GET", "/api/projects/" + empty + "/metrics", owner, null, 200));
        assertTrue(none.get("completion").get("value").isNull());
        assertTrue(none.get("budget_planned").get("value").isNull(), "no budget in force");
        assertTrue(none.get("milestone_slippage_days").get("value").isNull(), "no milestones");
        assertEquals("NONE", none.get("budget_burn").get("level").asText());

        // A reader sees the project's metrics; budget and grant figures go with their modules.
        String reader = user("metriche.lettore", "Lettore");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", reader, "role", "VIEWER"), 200);
        assertEquals(metrics.keySet(), byId(send("GET", "/api/projects/" + project + "/metrics", reader, null, 200)).keySet());
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("finance", false, "grants", false), 200);
        Map<String, JsonNode> plain = byId(send("GET", "/api/projects/" + project + "/metrics", owner, null, 200));
        assertEquals(Set.of("completion", "overdue_tasks", "late_milestones", "milestone_slippage_days", "high_risks"), plain.keySet());
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("finance", true, "grants", true), 200);

        // The portfolio: every active project the person reads, by name; nobody else's, nor another person's.
        String outsider = user("metriche.esterno", "Esterno");
        send("GET", "/api/projects/" + project + "/metrics", outsider, null, 403);
        send("GET", "/api/users/" + owner + "/portfolio/metrics", outsider, null, 403);
        JsonNode portfolio = send("GET", "/api/users/" + owner + "/portfolio/metrics", owner, null, 200);
        assertEquals(List.of("Archivio storico", "Festival"), names(portfolio));
        assertEquals(1.0, value(byId(portfolio.get(1).get("metrics")), "late_milestones"));
        assertEquals(List.of("Festival"), names(send("GET", "/api/users/" + reader + "/portfolio/metrics", reader, null, 200)));
        assertEquals(0, send("GET", "/api/users/" + outsider + "/portfolio/metrics", outsider, null, 200).size());

        // The late lists follow the same rule as the counts: earliest first, with the totals; nothing for an outsider.
        JsonNode late = send("GET", "/api/users/" + owner + "/portfolio/late", owner, null, 200);
        assertEquals(2, late.get("overdueTotal").asInt());
        assertEquals(List.of("Apertura", "Locandina"), titles(late.get("overdue")));
        assertEquals(1, late.get("lateMilestonesTotal").asInt());
        assertEquals("Festival", late.get("lateMilestones").get(0).get("projectName").asText());
        assertEquals(today.minusDays(20).toString(), late.get("lateMilestones").get(0).get("due").asText());
        assertEquals(2, send("GET", "/api/users/" + reader + "/portfolio/late", reader, null, 200).get("overdueTotal").asInt());
        assertEquals(0, send("GET", "/api/users/" + outsider + "/portfolio/late", outsider, null, 200).get("overdueTotal").asInt());
        send("GET", "/api/users/" + owner + "/portfolio/late", outsider, null, 403);
        for (int i = 0; i < 11; i++) {
            send("POST", tasks, owner, Map.of("title", "Arretrato " + i, "deadline", today.minusDays(1).toString()), 201);
        }
        JsonNode many = send("GET", "/api/users/" + owner + "/portfolio/late", owner, null, 200);
        assertEquals(13, many.get("overdueTotal").asInt());
        assertEquals(10, many.get("overdue").size(), "at most ten listed");
        assertEquals(13.0, value(byId(send("GET", "/api/projects/" + project + "/metrics", owner, null, 200)), "overdue_tasks"));
    }

    @Test
    void eachPersonKeepsTheirOwnDashboardLayout() throws Exception {
        String owner = user("layout.titolare", "Titolare");
        String other = user("layout.altra", "Altra");
        String path = "/api/users/" + owner + "/dashboard-layout";

        JsonNode fresh = send("GET", path, owner, null, 200);
        assertTrue(fresh.get("widgets").isNull(), "no layout yet: the default one");
        List<String> available = new ArrayList<>();
        fresh.get("available").forEach(w -> available.add(w.asText()));
        assertTrue(available.containsAll(List.of("kpi:completion", "kpi:overdue_tasks", "project_health", "budget", "obligations", "notes")));
        assertFalse(available.contains("kpi:budget_actual"), "money is never a tile: it is not added up across currencies");

        List<String> chosen = List.of("obligations", "kpi:overdue_tasks", "project_health");
        assertEquals(chosen, strings(send("PUT", path, owner, Map.of("widgets", chosen), 200).get("widgets")));
        assertEquals(chosen, strings(send("GET", path, owner, null, 200).get("widgets")));
        assertTrue(send("GET", "/api/users/" + other + "/dashboard-layout", other, null, 200).get("widgets").isNull(), "per person");
        send("GET", path, other, null, 403);
        send("PUT", path, other, Map.of("widgets", List.of()), 403);

        // Only known widgets, each once, at most forty; nothing changes when refused.
        send("PUT", path, owner, Map.of("widgets", List.of("project_health", "<script>")), 400);
        send("PUT", path, owner, Map.of("widgets", List.of("kpi:budget_actual")), 400);
        send("PUT", path, owner, Map.of("widgets", List.of("notes", "notes")), 400);
        send("PUT", path, owner, Map.of(), 400);
        List<String> tooMany = new ArrayList<>(Collections.nCopies(41, "notes"));
        send("PUT", path, owner, Map.of("widgets", tooMany), 400);
        assertEquals(chosen, strings(send("GET", path, owner, null, 200).get("widgets")));

        // An empty dashboard is a choice, kept as such; restoring goes back to the default.
        assertEquals(List.of(), strings(send("PUT", path, owner, Map.of("widgets", List.of()), 200).get("widgets")));
        assertEquals(List.of(), strings(send("GET", path, owner, null, 200).get("widgets")));
        send("DELETE", path, owner, null, 204);
        assertTrue(send("GET", path, owner, null, 200).get("widgets").isNull());
        send("DELETE", path, owner, null, 204);

        // The layout goes with the profile.
        send("PUT", path, owner, Map.of("widgets", chosen), 200);
        send("DELETE", "/api/bootstrap/profiles/" + owner, owner, null, 204);
        assertEquals(0, new org.springframework.jdbc.core.JdbcTemplate(context.getBean(javax.sql.DataSource.class))
                .queryForObject("SELECT COUNT(*) FROM dashboard_layouts WHERE user_id = ?", Integer.class, owner));
    }

    @Test
    void theBudgetAlertWarnsTheResponsibleOncePerShare() throws Exception {
        String owner = user("soglia.titolare", "Titolare della soglia");
        String reader = user("soglia.lettore", "Lettore");
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Sagra d'autunno"), 201).get("id").asText();
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", reader, "role", "VIEWER"), 200);
        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Piano", "currency", "EUR"), 200).get("id").asText();
        String line = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Stand", "category", "EVENTS", "plannedAmount", 1000), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        assertEquals(80, send("GET", finance + "/budgets", owner, null, 200).get(0).get("alertThreshold").asInt());
        String day = LocalDate.now().toString();

        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 500, "costDate", day, "description", "Acconto"), 200);
        assertEquals(0, alerts(owner).size(), "below the threshold nothing is reported");
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 350, "costDate", day, "description", "Saldo"), 200);
        JsonNode first = alerts(owner);
        assertEquals(1, first.size());
        assertEquals(List.of("BUDGET", budget, project, "Sagra d'autunno"), List.of(first.get(0).get("referenceType").asText(),
                first.get(0).get("referenceId").asText(), first.get(0).get("projectId").asText(), first.get(0).get("subject").asText()));
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 20, "costDate", day, "description", "Extra"), 200);
        assertEquals(1, alerts(owner).size(), "a share is reported once");
        assertEquals(0, alerts(reader).size(), "only the person responsible is warned");
        assertEquals("WARNING", byId(send("GET", "/api/projects/" + project + "/metrics", owner, null, 200)).get("budget_burn").get("level").asText());

        // A higher threshold than the spending re-arms it; the threshold is a whole percent from 1 to 100 for writers only.
        // Numbers beyond an int are refused as they are, not wrapped round to a valid share (2^32 + 50 is not 50 %).
        for (Object bad : List.of(0, 101, 50.5, "90", 4294967346L, new java.math.BigInteger("18446744073709551666"))) send("PUT", finance + "/budgets/" + budget + "/threshold", owner, Map.of("threshold", bad), 400);
        send("PUT", finance + "/budgets/" + budget + "/threshold", reader, Map.of("threshold", 90), 403);
        // The import keeps a share only on the same rule.
        assertNull(com.lorenzodm.librepm.service.BudgetAlerts.share(4294967346d));
        assertEquals(60, com.lorenzodm.librepm.service.BudgetAlerts.share(60d));
        assertEquals(90, send("PUT", finance + "/budgets/" + budget + "/threshold", owner, Map.of("threshold", 90), 200).get("alertThreshold").asInt());
        assertEquals("OK", byId(send("GET", "/api/projects/" + project + "/metrics", owner, null, 200)).get("budget_burn").get("level").asText(),
                "the tile follows the budget's own threshold");
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 40, "costDate", day, "description", "Luci"), 200);
        assertEquals(2, alerts(owner).size());
        String over = send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 100, "costDate", day, "description", "Imprevisto"), 200)
                .get("id").asText();
        assertEquals(3, alerts(owner).size(), "the whole plan is a share of its own");
        assertEquals("CRITICAL", byId(send("GET", "/api/projects/" + project + "/metrics", owner, null, 200)).get("budget_burn").get("level").asText());
        send("DELETE", finance + "/costs/" + over, owner, null, 204);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", line, "amount", 100, "costDate", day, "description", "Imprevisto"), 200);
        assertEquals(4, alerts(owner).size(), "falling back below a share arms it again");

        // A revision keeps the threshold, and approving it does not report again what was reported.
        String revision = send("POST", finance + "/budgets/" + budget + "/new-version", owner, null, 200).get("id").asText();
        assertEquals(90, send("GET", finance + "/budgets", owner, null, 200).get(0).get("alertThreshold").asInt());
        send("POST", finance + "/budgets/" + revision + "/approve", owner, null, 200);
        assertEquals(4, alerts(owner).size());
        assertTrue(send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200).toString().contains("\"alertThreshold\":90"),
                "the threshold travels with the export");
    }

    private JsonNode alerts(String person) throws Exception {
        return send("GET", "/api/notifications?types=BUDGET_THRESHOLD", person, null, 200).get("items");
    }

    private static List<String> titles(JsonNode items) {
        List<String> out = new ArrayList<>();
        items.forEach(i -> out.add(i.get("title").asText()));
        return out;
    }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(i -> out.add(i.asText()));
        return out;
    }

    private static Map<String, JsonNode> byId(JsonNode metrics) {
        Map<String, JsonNode> out = new LinkedHashMap<>();
        metrics.forEach(m -> out.put(m.get("id").asText(), m));
        return out;
    }

    private static Double value(Map<String, JsonNode> metrics, String id) {
        JsonNode value = metrics.get(id).get("value");
        return value.isNull() ? null : value.asDouble();
    }

    private static Set<String> fields(JsonNode node) {
        Set<String> out = new HashSet<>();
        node.fieldNames().forEachRemaining(out::add);
        return out;
    }

    private static List<String> names(JsonNode portfolio) {
        List<String> out = new ArrayList<>();
        portfolio.forEach(p -> out.add(p.get("name").asText()));
        return out;
    }

    private String user(String username, String name) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", username, "displayName", name, "password", "password123"), 201).get("id").asText();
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

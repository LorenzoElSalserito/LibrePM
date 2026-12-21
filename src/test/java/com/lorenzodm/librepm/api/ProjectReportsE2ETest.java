package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.service.TableReader;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The budget and the time and cost reports on a real SQLite database: the same figures as the finance screens, in
 * every format, with labels in the requested language, only for who reads the budget, and no row about a person.
 */
class ProjectReportsE2ETest {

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
    void budgetAndTimeReportsCarryTheFinanceFiguresInEveryFormat() throws Exception {
        String owner = user("report.titolare", "Ada Contabile");
        String viewer = user("report.lettore", "Lettore");
        String outsider = user("report.esterno", "Esterno");
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Bilancio sociale"), 201).get("id").asText();
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Redazione"), 201).get("id").asText();
        String finance = "/api/projects/" + project + "/finance";
        String reports = "/api/projects/" + project + "/reports";

        // Before any budget the report says so instead of failing.
        List<TableReader.Sheet> empty = TableReader.read("b.ods", download(reports + "/budget", owner, 200).body());
        assertEquals(1, empty.size());
        assertTrue(empty.get(0).rows().stream().anyMatch(r -> r.contains("No budget in force for this project")), "English by default");

        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Piano 2031"), 200).get("id").asText();
        String travel = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Treni", "category", "TRAVEL", "plannedAmount", 1000), 200).get("id").asText();
        String staff = send("POST", finance + "/budgets/" + budget + "/lines", owner,
                Map.of("name", "Redattrice", "category", "PERSONNEL", "plannedAmount", 500), 200).get("id").asText();
        send("PUT", finance + "/lines/" + travel, owner, Map.of("committedAmount", 300), 200);
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", travel, "amount", 250, "costDate", "2031-03-05", "description", "Roma"), 200);
        send("POST", finance + "/costs", owner, Map.of("budgetLineId", staff, "amount", 100, "costDate", "2031-04-01", "description", "Bozza"), 200);
        send("POST", finance + "/rates", owner, Map.of("hourlyRate", 40, "effectiveFrom", "2031-01-01"), 200);
        entry(owner, task, "2031-03-10", 90, "MEETING");
        entry(owner, task, "2031-03-11", 60, "WORK");
        entry(owner, task, "2031-04-02", 30, "WORK");
        entry(owner, task, "2030-12-20", 45, "WORK");

        // ODS in Italian, read back: typed figures as the finance analytics give them.
        HttpResponse<byte[]> ods = download(reports + "/budget?format=ods&lang=it", viewer, 200);
        assertEquals("application/vnd.oasis.opendocument.spreadsheet", ods.headers().firstValue("Content-Type").orElseThrow());
        assertTrue(ods.headers().firstValue("Content-Disposition").orElseThrow().matches("attachment; filename=\"report-di-budget-bilancio-sociale-\\d{4}-\\d{2}-\\d{2}\\.ods\".*"));
        List<TableReader.Sheet> sheets = TableReader.read("b.ods", ods.body());
        assertEquals(List.of("Totali", "Per categoria", "Voci di budget"), sheets.subList(1, 4).stream().map(TableReader.Sheet::name).toList());
        assertTrue(sheets.get(0).rows().contains(List.of("Stato", "Approvato")));
        assertEquals(List.of("1500", "350", "300", "0", "1150", "0.2333"), sheets.get(1).rows().get(1));
        JsonNode analytics = send("GET", finance + "/analytics", viewer, null, 200);
        assertEquals(analytics.get("totalActual").asDouble(), Double.parseDouble(sheets.get(1).rows().get(1).get(1)), 0.001);
        assertEquals(List.of("Personale", "Viaggi"), sheets.get(2).rows().subList(1, 3).stream().map(r -> r.get(0)).toList(), "by label");
        assertEquals(List.of("Treni", "Viaggi", "1000", "250", "300", "0", "750", "0.25"), sheets.get(3).rows().get(1));

        // The same report in the other formats.
        String csv = new String(download(reports + "/budget?format=csv&lang=pl", viewer, 200).body(), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("﻿"));
        assertTrue(csv.contains("Pozycje budżetu"));
        assertTrue(csv.contains("Treni,Podróże,1000,250,300,0,750,25"));
        String markdown = new String(download(reports + "/budget?format=md&lang=de", viewer, 200).body(), StandardCharsets.UTF_8);
        assertTrue(markdown.startsWith("# Budgetbericht — Bilancio sociale"));
        HttpResponse<byte[]> pdf = download(reports + "/budget?format=pdf&lang=fr", viewer, 200);
        assertEquals("application/pdf", pdf.headers().firstValue("Content-Type").orElseThrow());
        assertEquals("%PDF", new String(pdf.body(), 0, 4, StandardCharsets.US_ASCII));
        HttpResponse<byte[]> xlsx = download(reports + "/budget?format=xlsx&lang=es", viewer, 200);
        assertEquals("Partidas del presupuesto", TableReader.read("b.xlsx", xlsx.body()).get(3).name());

        // Time and costs by month and kind of work, as the period report counts them.
        String period = reports + "/time-cost?from=2031-03-01&to=2031-04-30&lang=it";
        List<TableReader.Sheet> time = TableReader.read("t.ods", download(period, viewer, 200).body());
        assertEquals(List.of(List.of("Mese", "Ore", "Costo del lavoro", "Costi registrati", "Totale"),
                List.of("2031-03", "2.5", "100", "250", "350"), List.of("2031-04", "0.5", "20", "100", "120")), time.get(1).rows());
        assertEquals(List.of(List.of("2031-03", "Lavoro", "1", "0", "40"), List.of("2031-03", "Riunione", "1.5", "0", "60"),
                List.of("2031-04", "Lavoro", "0.5", "0", "20")), time.get(2).rows().subList(1, 4));
        assertEquals(List.of(List.of("2031-03", "Viaggi", "250"), List.of("2031-04", "Personale", "100")), time.get(3).rows().subList(1, 3));
        JsonNode same = send("GET", finance + "/report?from=2031-03-01&to=2031-04-30", viewer, null, 200);
        assertEquals(same.get("totalLabor").asDouble(), 120.0, 0.001);
        List<TableReader.Sheet> unrated = TableReader.read("t.ods", download(reports + "/time-cost?from=2030-12-01&to=2030-12-31", owner, 200).body());
        assertEquals(List.of("2030-12", "Work", "0.75", "0.75", "0"), unrated.get(2).rows().get(1), "time before any rate counts as unrated");

        // Aggregates only: nobody's name, in any report.
        for (String path : List.of(reports + "/budget?format=csv", reports + "/time-cost?from=2030-01-01&to=2031-12-31&format=csv")) {
            assertFalse(new String(download(path, owner, 200).body(), StandardCharsets.UTF_8).contains("Ada Contabile"), path);
        }

        // Requests that cannot be served, and people who may not read the budget.
        assertEquals("REPORT_FORMAT_UNKNOWN", error(download(reports + "/budget?format=docx", owner, 400)));
        assertEquals("REPORT_PERIOD_REQUIRED", error(download(reports + "/time-cost?from=2031-01-01", owner, 400)));
        assertEquals("REPORT_PERIOD_REVERSED", error(download(reports + "/time-cost?from=2031-05-01&to=2031-04-01", owner, 400)));
        download(reports + "/time-cost?from=2020-01-01&to=2031-12-31", owner, 400);
        download(reports + "/budget", outsider, 403);
        download(reports + "/time-cost?from=2031-01-01&to=2031-01-31", outsider, 403);
        download("/api/projects/nessuno/reports/budget", owner, 404);
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("finance", false), 200);
        download(reports + "/budget", owner, 403);
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("finance", true), 200);
        download(reports + "/budget", owner, 200);
    }

    @Test
    void grantHealthAndPortfolioReportsFollowTheRegistryRules() throws Exception {
        String owner = user("report.bandi", "Responsabile bandi");
        String outsider = user("report.altro", "Altro");
        java.time.LocalDate today = java.time.LocalDate.now();
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Rete civica"), 201).get("id").asText();
        String other = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Archivio"), 201).get("id").asText();
        send("POST", "/api/users/" + outsider + "/projects", outsider, Map.of("name", "Non mio"), 201);
        String finance = "/api/projects/" + project + "/finance";
        String grants = "/api/projects/" + project + "/grants";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "Piano", "currency", "EUR"), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/lines", owner, Map.of("name", "Eventi", "category", "EVENTS", "plannedAmount", 1000), 200);
        send("POST", finance + "/budgets/" + budget + "/approve", owner, null, 200);
        send("POST", finance + "/funding", owner, Map.of("name", "Comune", "type", "GRANT", "totalAmount", 600), 200);
        send("POST", finance + "/funding", owner, Map.of("name", "Amici", "type", "DONATION", "totalAmount", 100, "currency", "USD"), 200);
        send("POST", grants + "/obligations", owner, Map.of("title", "Rendiconto intermedio", "deadline", today.minusDays(2).toString()), 200);
        String done = send("POST", grants + "/obligations", owner, Map.of("title", "Firma convenzione", "deadline", today.minusDays(9).toString()), 200).get("id").asText();
        send("PUT", grants + "/obligations/" + done, owner, Map.of("status", "COMPLETED"), 200);
        String going = send("POST", grants + "/obligations", owner, Map.of("title", "Logo sul sito", "deadline", today.plusDays(4).toString()), 200).get("id").asText();
        send("PUT", grants + "/obligations/" + going, owner, Map.of("status", "IN_PROGRESS"), 200);
        send("POST", grants + "/reporting-periods", owner, Map.of("name", "Primo semestre", "periodStart", today.minusDays(200).toString(),
                "periodEnd", today.minusDays(20).toString(), "dueDate", today.minusDays(1).toString(), "status", "OPEN"), 200);
        send("POST", grants + "/reporting-periods", owner, Map.of("name", "Avvio", "periodStart", today.minusDays(300).toString(),
                "periodEnd", today.minusDays(250).toString(), "dueDate", today.minusDays(240).toString(), "status", "ACCEPTED"), 200);

        String reports = "/api/projects/" + project + "/reports";
        List<TableReader.Sheet> sheets = TableReader.read("g.ods", download(reports + "/grants?lang=it", owner, 200).body());
        assertEquals(List.of("Copertura del finanziamento", "Fonti di finanziamento", "Obblighi per stato", "Periodi di rendicontazione", "Scadenze aperte"),
                sheets.subList(1, sheets.size()).stream().map(TableReader.Sheet::name).toList());
        assertEquals(List.of("1000", "600", "0.6", "400", "1"), sheets.get(1).rows().get(1), "only funding in the budget's currency covers it");
        assertEquals(List.of(List.of("Amici", "Donazione", "Attivo", "USD", "100"), List.of("Comune", "Bando", "Attivo", "EUR", "600")),
                sheets.get(2).rows().subList(1, 3));
        assertEquals(List.of(List.of("In sospeso", "1", "1"), List.of("In corso", "1", "0"), List.of("Completato", "1", "0")), sheets.get(3).rows().subList(1, 4));
        assertEquals(List.of("Primo semestre", "Sì"), List.of(sheets.get(4).rows().get(2).get(0), sheets.get(4).rows().get(2).get(5)));
        assertEquals(List.of("Rendiconto intermedio", "Primo semestre", "Logo sul sito"),
                sheets.get(5).rows().subList(1, 4).stream().map(r -> r.get(1)).toList(), "what is still to do, by day");
        assertEquals(4, sheets.get(5).rows().size(), "completed obligations and accepted reports are done");
        JsonNode metrics = send("GET", "/api/projects/" + project + "/metrics", owner, null, 200);
        metrics.forEach(m -> {
            if (m.get("id").asText().equals("obligations_overdue")) assertEquals(1, m.get("value").asInt());
            if (m.get("id").asText().equals("reports_overdue")) assertEquals(1, m.get("value").asInt());
        });

        // Without the budget the funding sheets are left out; without the grants module, no report.
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("finance", false), 200);
        assertEquals(4, TableReader.read("g.ods", download(reports + "/grants", owner, 200).body()).size());
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("finance", true, "grants", false), 200);
        download(reports + "/grants", owner, 403);
        send("PUT", "/api/users/" + owner + "/modules", owner, Map.of("grants", true), 200);
        download(reports + "/grants", outsider, 403);
        assertTrue(new String(download(reports + "/grants?format=md&lang=en", owner, 200).body(), StandardCharsets.UTF_8)
                .startsWith("# Grant health report — Rete civica"));

        // The portfolio: the person's readable active projects by name, health as on the dashboard; nobody else's.
        List<TableReader.Sheet> portfolio = TableReader.read("p.xlsx", download("/api/users/" + owner + "/reports/portfolio?format=xlsx&lang=it", owner, 200).body());
        List<List<String>> rows = portfolio.get(1).rows();
        assertEquals(List.of("Progetto", "Salute", "Completamento", "Task in ritardo", "Milestone in ritardo", "Slittamento delle milestone (giorni)",
                "Rischi alti", "Valuta", "Budget pianificato", "Spesa effettiva", "Copertura", "Obblighi scaduti", "Rendiconti in ritardo",
                "Capacità del gruppo questo mese (h)", "Lavoro assegnato questo mese (h)", "Carico del gruppo"), rows.get(0));
        assertEquals(3, rows.size());
        assertEquals(List.of("Archivio", "In regola"), rows.get(1).subList(0, 2));
        assertEquals(List.of("Rete civica", "In regola", "", "0", "0", "", "0", "EUR", "1000", "0", "0.6", "1", "1"), rows.get(2).subList(0, 13));
        assertTrue(rows.get(2).stream().skip(13).allMatch(String::isEmpty), "a team of one has no load in the report: it would be that person's");
        download("/api/users/" + owner + "/reports/portfolio", outsider, 403);
        assertEquals(List.of("Non mio"), TableReader.read("p.ods", download("/api/users/" + outsider + "/reports/portfolio", outsider, 200).body())
                .get(1).rows().subList(1, 2).stream().map(r -> r.get(0)).toList());
        assertNotNull(other);
    }

    /** PRD-08: overload per person only for who manages the team; management reports and the portfolio only aggregate. */
    @Test
    void workloadIsAggregatedOutsideTheTeamManagersView() throws Exception {
        String owner = user("etica.titolare", "Coordinatrice Ada");
        String viewer = user("etica.lettore", "Lettore Bruno");
        String member = user("etica.socia", "Socia Carla");
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Squadra"), 201).get("id").asText();
        String members = "/api/users/" + owner + "/projects/" + project + "/members";
        send("POST", members, owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        send("POST", members, owner, Map.of("userId", member, "role", "EDITOR"), 200);

        String period = "from=" + java.time.LocalDate.now().withDayOfMonth(1) + "&to=" + java.time.LocalDate.now();
        send("GET", "/api/projects/" + project + "/forecast/resource-issues?" + period, viewer, null, 403);
        send("GET", "/api/projects/" + project + "/forecast/resource-issues?" + period, owner, null, 200);
        send("GET", "/api/users/" + viewer + "/projects/" + project + "/workload?" + period, viewer, null, 403);
        send("GET", "/api/users/" + owner + "/projects/" + project + "/workload?" + period, owner, null, 200);
        JsonNode summary = send("GET", "/api/users/" + owner + "/projects/" + project + "/dashboard", owner, null, 200);
        assertFalse(summary.has("overbookedUsersCount"), "no count of overbooked people in a management summary");

        String csv = new String(download("/api/users/" + viewer + "/reports/portfolio?format=csv&lang=it", viewer, 200).body(), StandardCharsets.UTF_8);
        for (String name : List.of("Coordinatrice Ada", "Lettore Bruno", "Socia Carla")) assertFalse(csv.contains(name), name);
        List<List<String>> rows = TableReader.read("p.ods", download("/api/users/" + viewer + "/reports/portfolio", viewer, 200).body()).get(1).rows();
        List<String> squadra = rows.stream().filter(r -> r.get(0).equals("Squadra")).findFirst().orElseThrow();
        assertTrue(Double.parseDouble(squadra.get(13)) > 0, "a team of three shows its summed capacity");
        assertEquals(List.of("0", "0"), squadra.subList(14, 16));
    }

    private void entry(String actor, String task, String day, int minutes, String activity) throws Exception {
        send("POST", "/api/time-entries", actor, Map.of("taskId", task, "entryDate", day, "durationMinutes", minutes, "activity", activity), 201);
    }

    private String error(HttpResponse<byte[]> response) throws Exception {
        return json.readTree(response.body()).get("message").asText();
    }

    private String user(String username, String name) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", username, "displayName", name, "password", "password123"), 201).get("id").asText();
    }

    private HttpResponse<byte[]> download(String path, String actor, int expected) throws Exception {
        HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).header("X-User-Id", actor).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(expected, response.statusCode(), path + ": " + new String(response.body(), StandardCharsets.UTF_8));
        return response;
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

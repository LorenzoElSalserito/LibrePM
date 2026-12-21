package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.core.entity.SponsorCommitment;
import com.lorenzodm.librepm.repository.*;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Grant calls with eligibility and submissions, a project started from an awarded call (also as the suite contract),
 * obligation reminders, sponsors and donors, project deletion and the workspace export, on a real SQLite database.
 */
class GrantsGovernanceE2ETest {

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
    void wrongValuesAreRefusedAndEmptyOnesClearTheField() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Valori");
        String other = project(owner, "Altro");
        String grants = "/api/projects/" + project + "/grants";
        String stake = "/api/projects/" + project + "/stakeholders";

        send("POST", grants + "/calls", owner, Map.of("description", "senza titolo"), 400);
        send("POST", grants + "/calls", owner, Map.of("title", "Bando", "status", "FORSE"), 400);
        send("POST", grants + "/calls", owner, Map.of("title", "Bando", "currency", "EURO"), 400);
        send("POST", grants + "/calls", owner, Map.of("title", "Bando", "startDate", "2027-05-01", "endDate", "2027-01-01"), 400);
        String call = send("POST", grants + "/calls", owner, Map.of("title", "Bando", "deadline", "2027-03-01",
                "budgetAvailable", 5000, "currency", "eur"), 200).get("id").asText();
        Map<String, Object> clear = new HashMap<>();
        clear.put("deadline", "");
        clear.put("budgetAvailable", null);
        clear.put("title", null);
        send("PUT", grants + "/calls/" + call, owner, clear, 400);
        clear.remove("title");
        JsonNode cleared = send("PUT", grants + "/calls/" + call, owner, clear, 200);
        assertTrue(cleared.get("deadline").isNull());
        assertTrue(cleared.get("budgetAvailable").isNull());
        assertEquals("EUR", cleared.get("currency").asText());

        String req = grants + "/calls/" + call + "/requirements";
        send("POST", req, owner, Map.of("description", "Statuto", "isMet", "sì"), 400);
        send("POST", req, owner, Map.of("description", "Statuto", "sortOrder", "primo"), 400);
        send("POST", req, owner, Map.of("description", "Statuto", "requirementType", "ALTRO"), 400);
        send("POST", req, owner, Map.of("description", " "), 400);

        String obligations = grants + "/obligations";
        send("POST", obligations, owner, Map.of("title", "Relazione", "status", "OVERDUE"), 400);
        send("POST", obligations, owner, Map.of("title", "Relazione", "remindDaysBefore", 400), 400);
        send("POST", obligations, owner, Map.of("title", "Relazione", "responsibleUserId", user("Estraneo")), 404);
        String foreignBudget = send("POST", "/api/projects/" + other + "/finance/budgets", owner, Map.of("name", "B"), 200).get("id").asText();
        String foreignLine = send("POST", "/api/projects/" + other + "/finance/budgets/" + foreignBudget + "/lines", owner,
                Map.of("name", "Linea"), 200).get("id").asText();
        send("POST", obligations, owner, Map.of("title", "Relazione", "linkedBudgetLineId", foreignLine), 404);
        JsonNode obligation = send("POST", obligations, owner, Map.of("title", "Relazione", "deadline", "2020-01-01",
                "type", "reporting"), 200);
        assertEquals("REPORTING", obligation.get("type").asText());
        assertTrue(obligation.get("overdue").asBoolean(), "past its deadline and not completed");
        assertFalse(send("PUT", obligations + "/" + obligation.get("id").asText(), owner, Map.of("status", "COMPLETED"), 200)
                .get("overdue").asBoolean());

        send("POST", grants + "/reporting-periods", owner, Map.of("periodStart", "2027-01-01", "periodEnd", "2027-03-31"), 400);
        send("POST", grants + "/reporting-periods", owner, Map.of("name", "Q1", "periodStart", "2027-01-01",
                "periodEnd", "2027-03-31", "status", "CHIUSO"), 400);

        send("POST", stake, owner, Map.of("name", ""), 400);
        send("POST", stake, owner, Map.of("name", "Comune", "influenceLevel", "ENORME"), 400);
        JsonNode stakeholder = send("POST", stake, owner, Map.of("name", "Comune", "channel", ""), 200);
        assertTrue(stakeholder.get("channel").isNull());
        send("POST", stake + "/sponsors", owner, Map.of("name", "Acme", "type", "ALIENO"), 400);
        String sponsor = send("POST", stake + "/sponsors", owner, Map.of("name", "Acme"), 200).get("id").asText();
        String commitment = send("POST", stake + "/commitments", owner, Map.of("sponsorId", sponsor, "committedAmount", 100,
                "agreementDate", "2027-02-01"), 200).get("id").asText();
        JsonNode undated = send("PUT", stake + "/commitments/" + commitment, owner, Map.of("agreementDate", ""), 200);
        assertTrue(undated.get("agreementDate").isNull());
        send("PUT", stake + "/commitments/" + commitment, owner, Map.of("status", "FORSE"), 400);
        String donor = send("POST", stake + "/donors", owner, Map.of("name", "Ada"), 200).get("id").asText();
        send("POST", stake + "/donations", owner, Map.of("donorId", donor, "amount", 10, "isRestricted", "no"), 400);
        send("POST", stake + "/partners", owner, Map.of("name", "Partner", "roleInProject", "CAPO"), 400);
        JsonNode partner = send("POST", stake + "/partners", owner, Map.of("name", "Partner", "budgetShare", 20), 200);
        Map<String, Object> noShare = new HashMap<>();
        noShare.put("budgetShare", null);
        assertTrue(send("PUT", stake + "/partners/" + partner.get("id").asText(), owner, noShare, 200).get("budgetShare").isNull());
    }

    @Test
    void aCallIsSubmittedOnlyWhenEligibleAndASentSubmissionIsOnlyWithdrawn() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Candidatura");
        String grants = "/api/projects/" + project + "/grants";
        String call = send("POST", grants + "/calls", owner, Map.of("title", "Bando", "status", "PREPARING"), 200).get("id").asText();
        String req = grants + "/calls/" + call + "/requirements";
        String statute = send("POST", req, owner, Map.of("description", "Statuto"), 200).get("id").asText();
        send("POST", req, owner, Map.of("description", "Lettere di sostegno", "mandatory", false), 200);

        JsonNode eligibility = send("GET", grants + "/calls/" + call + "/eligibility", owner, null, 200);
        assertFalse(eligibility.get("eligible").asBoolean());
        assertEquals(1, eligibility.get("mandatory").asInt());
        assertEquals(1, eligibility.get("optional").asInt());
        assertEquals("Statuto", eligibility.get("missing").get(0).get("description").asText());

        String subs = grants + "/calls/" + call + "/submissions";
        JsonNode draft = send("POST", subs, owner, Map.of("notes", "Prima stesura", "status", "SUBMITTED"), 200);
        assertEquals("DRAFT", draft.get("status").asText(), "a submission starts as a draft");
        String sub = draft.get("id").asText();
        send("PUT", subs + "/" + sub, owner, Map.of("status", "WITHDRAWN"), 409);
        send("PUT", subs + "/" + sub, owner, Map.of("status", "SUBMITTED"), 409);

        send("PUT", req + "/" + statute, owner, Map.of("isMet", true, "evidenceNote", "Allegato"), 200);
        assertTrue(send("GET", grants + "/calls/" + call + "/eligibility", owner, null, 200).get("eligible").asBoolean());
        JsonNode sent = send("PUT", subs + "/" + sub, owner, Map.of("status", "SUBMITTED"), 200);
        assertEquals(owner, sent.get("submittedBy").asText());
        assertFalse(sent.get("submittedAt").isNull());
        assertEquals("SUBMITTED", callOf(owner, grants, call).get("status").asText(), "a call being prepared becomes submitted");

        send("PUT", subs + "/" + sub, owner, Map.of("notes", "Modifica"), 409);
        send("DELETE", subs + "/" + sub, owner, null, 409);
        send("PUT", subs + "/" + sub, owner, Map.of("status", "WITHDRAWN"), 200);
        send("PUT", subs + "/" + sub, owner, Map.of("status", "SUBMITTED"), 409);
        String spare = send("POST", subs, owner, Map.of(), 200).get("id").asText();
        send("DELETE", subs + "/" + spare, owner, null, 204);

        // A call goes with its requirements and submissions.
        send("DELETE", grants + "/calls/" + call, owner, null, 204);
        assertTrue(context.getBean(CallRequirementRepository.class).findByCallIdOrderBySortOrderAsc(call).isEmpty());
        assertTrue(context.getBean(SubmissionPackageRepository.class).findByCallIdOrderByCreatedAtDesc(call).isEmpty());
    }

    @Test
    void anAwardedCallStartsOneProjectWithItsRequirementsAndFunding() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Ricerca bandi");
        String grants = "/api/projects/" + project + "/grants";
        String call = send("POST", grants + "/calls", owner, Map.of("title", "Bando cultura", "referenceCode", "CULT-7",
                "issuer", "Regione", "status", "SUBMITTED", "awardedAmount", 25000, "currency", "EUR",
                "startDate", "2027-02-01", "endDate", "2027-11-30"), 200).get("id").asText();
        send("POST", grants + "/calls/" + call + "/requirements", owner, Map.of("description", "Statuto", "isMet", true), 200);
        send("POST", grants + "/calls/" + call + "/start-project", owner, Map.of(), 409);
        send("PUT", grants + "/calls/" + call, owner, Map.of("status", "AWARDED"), 200);
        // A reader of the call cannot start its project, which would then belong to them alone.
        String reader = user("Lettrice");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", reader, "role", "VIEWER"), 200);
        send("POST", grants + "/calls/" + call + "/start-project", reader, Map.of(), 403);
        assertTrue(callOf(owner, grants, call).path("startedProjectId").isMissingNode()
                || callOf(owner, grants, call).get("startedProjectId").isNull(), "nothing was started");

        JsonNode started = send("POST", grants + "/calls/" + call + "/start-project", owner,
                Map.of("templateId", "tpl-publiccall", "projectName", "Cultura 2027"), 200);
        assertTrue(started.get("created").asBoolean());
        String newProject = started.get("projectId").asText();
        JsonNode again = send("POST", grants + "/calls/" + call + "/start-project", owner, Map.of(), 200);
        assertFalse(again.get("created").asBoolean());
        assertEquals(newProject, again.get("projectId").asText());
        assertEquals(newProject, callOf(owner, grants, call).get("startedProjectId").asText());

        JsonNode copied = send("GET", "/api/projects/" + newProject + "/grants/calls", owner, null, 200).get(0);
        assertEquals("AWARDED", copied.get("status").asText());
        assertEquals("librepm", copied.get("origin").get("app").asText());
        assertEquals(call, copied.get("origin").get("id").asText());
        assertEquals(1, send("GET", "/api/projects/" + newProject + "/grants/calls/" + copied.get("id").asText()
                + "/requirements", owner, null, 200).size());
        JsonNode funding = send("GET", "/api/projects/" + newProject + "/finance/funding", owner, null, 200);
        assertEquals(1, funding.size());
        assertEquals("GRANT", funding.get(0).get("type").asText());
        assertEquals(25000.0, funding.get(0).get("totalAmount").asDouble(), 0.001);
        assertFalse(send("GET", "/api/users/" + owner + "/projects/" + newProject + "/tasks", owner, null, 200).isEmpty(),
                "the template's phases and tasks are there");

        // Someone who cannot read the started project is not handed it.
        String colleague = user("Collega");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", colleague, "role", "EDITOR"), 200);
        send("POST", grants + "/calls/" + call + "/start-project", colleague, Map.of(), 409);
    }

    @Test
    void aCallWithoutAnAwardedAmountStartsAProjectWithoutGrantFunding() throws Exception {
        String owner = user("Progettista");
        String project = project(owner, "Bandi aperti");
        String grants = "/api/projects/" + project + "/grants";
        send("POST", grants + "/calls", owner, Map.of("title", "Centesimi", "awardedAmount", 100.555), 400);
        String call = send("POST", grants + "/calls", owner, Map.of("title", "Programma quadro", "status", "AWARDED",
                "budgetAvailable", 10000000, "currency", "EUR"), 200).get("id").asText();
        String newProject = send("POST", grants + "/calls/" + call + "/start-project", owner, Map.of(), 200).get("projectId").asText();
        assertTrue(send("GET", "/api/projects/" + newProject + "/finance/funding", owner, null, 200).isEmpty(),
                "the call's total envelope is not the project's funding");
    }

    @Test
    void theSuiteContractStartsAProjectOnceWithExactAmounts() throws Exception {
        String owner = user("Titolare");
        Map<?, ?> request;
        try (InputStream in = getClass().getResourceAsStream("/contracts/grant-project-request.json")) {
            request = json.readValue(in, Map.class);
        }
        String route = "/api/users/" + owner + "/projects/from-grant";
        send("POST", route, user("Altro"), request, 403);
        JsonNode started = send("POST", route, owner, request, 200);
        assertTrue(started.get("created").asBoolean());
        String project = started.get("projectId").asText();
        assertFalse(send("POST", route, owner, request, 200).get("created").asBoolean());

        JsonNode call = send("GET", "/api/projects/" + project + "/grants/calls", owner, null, 200).get(0);
        assertEquals("Comunità che leggono", call.get("title").asText());
        assertEquals("BANDO-CULT-2027-04", call.get("referenceCode").asText());
        assertEquals(48000.10, call.get("awardedAmount").asDouble(), 0.0001);
        assertEquals(12000.20, call.get("cofinancingAmount").asDouble(), 0.0001);
        assertEquals("associago", call.get("origin").get("app").asText());
        assertEquals("application", call.get("origin").get("type").asText());
        assertEquals("app-2027-0042", call.get("origin").get("id").asText());

        assertEquals(2, send("GET", "/api/projects/" + project + "/grants/reporting-periods", owner, null, 200).size());
        JsonNode reports = send("GET", "/api/projects/" + project + "/grants/obligations", owner, null, 200);
        assertEquals(2, reports.size());
        assertEquals("2027-07-31", reports.get(0).get("deadline").asText());
        assertEquals(14, reports.get(0).get("remindDaysBefore").asInt());
        assertEquals("REPORTING", reports.get(0).get("type").asText());

        Set<String> types = new HashSet<>();
        send("GET", "/api/projects/" + project + "/finance/funding", owner, null, 200).forEach(f -> types.add(f.get("type").asText()));
        assertEquals(Set.of("GRANT", "CO_FUNDING"), types);
        String finance = "/api/projects/" + project + "/finance";
        JsonNode budget = send("GET", finance + "/budgets", owner, null, 200).get(0);
        assertEquals("DRAFT", budget.get("status").asText());
        double planned = 0;
        for (JsonNode line : send("GET", finance + "/budgets/" + budget.get("id").asText() + "/lines", owner, null, 200)) {
            planned += line.get("plannedAmount").asDouble();
        }
        assertEquals(48000.10, planned, 0.0001);

        Map<String, Object> bad = new HashMap<>(Map.of("title", "Bando", "awardedAmount", "12.345"));
        send("POST", route, owner, bad, 400);
        bad.put("awardedAmount", "dodici");
        send("POST", route, owner, bad, 400);
        bad.put("awardedAmount", "12.30");
        bad.put("origin", Map.of("app", "associago", "type", "invoice", "id", "x"));
        send("POST", route, owner, bad, 400);
        bad.put("origin", Map.of("app", "associago", "type", "grant_call", "id", "x"));
        bad.put("reportingPeriods", List.of(Map.of("from", "2027-06-01", "to", "2027-01-01")));
        send("POST", route, owner, bad, 400);
        assertTrue(context.getBean(GrantCallRepository.class).findByOriginAppAndOriginTypeAndOriginId("associago", "grant_call", "x").isEmpty(),
                "nothing is written from a refused request");
        bad.remove("reportingPeriods");
        String minimal = send("POST", route, owner, bad, 200).get("projectId").asText();
        assertEquals(12.30, send("GET", "/api/projects/" + minimal + "/finance/funding", owner, null, 200).get(0)
                .get("totalAmount").asDouble(), 0.0001);
    }

    @Test
    void anObligationRemindsItsResponsibleOnceForEachDeadline() throws Exception {
        String owner = user("Titolare");
        String member = user("Referente");
        String project = project(owner, "Obblighi");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", member, "role", "EDITOR"), 200);
        String obligations = "/api/projects/" + project + "/grants/obligations";
        LocalDate today = LocalDate.now();
        String report = send("POST", obligations, owner, Map.of("title", "Relazione intermedia", "deadline", today.plusDays(3).toString(),
                "remindDaysBefore", 7, "responsibleUserId", member), 200).get("id").asText();
        send("POST", obligations, owner, Map.of("title", "Lontano", "deadline", today.plusDays(30).toString(), "remindDaysBefore", 7), 200);
        String ownerDue = send("POST", obligations, owner, Map.of("title", "Del titolare", "deadline", today.toString(),
                "remindDaysBefore", 0), 200).get("id").asText();

        JsonNode due = send("POST", "/api/users/" + member + "/reminders/due", member, null, 200);
        assertEquals(1, due.size());
        assertEquals(report, due.get(0).get("obligationId").asText());
        assertEquals(today.plusDays(3).toString(), due.get(0).get("deadline").asText());
        assertEquals(0, send("POST", "/api/users/" + member + "/reminders/due", member, null, 200).size(), "once");
        JsonNode ownerReminders = send("POST", "/api/users/" + owner + "/reminders/due", owner, null, 200);
        assertEquals(1, ownerReminders.size(), "nobody responsible: the owner is reminded");
        assertEquals(ownerDue, ownerReminders.get(0).get("obligationId").asText());

        send("PUT", obligations + "/" + report, owner, Map.of("deadline", today.plusDays(5).toString()), 200);
        assertEquals(1, send("POST", "/api/users/" + member + "/reminders/due", member, null, 200).size(), "a new deadline reminds again");
        send("PUT", obligations + "/" + report, owner, Map.of("deadline", today.plusDays(6).toString(), "status", "COMPLETED"), 200);
        assertEquals(0, send("POST", "/api/users/" + member + "/reminders/due", member, null, 200).size(), "completed");

        // The person responsible leaves the project: the owner is reminded in their place.
        String handover = send("POST", obligations, owner, Map.of("title", "Passaggio di consegne", "deadline", today.plusDays(2).toString(),
                "remindDaysBefore", 3, "responsibleUserId", member), 200).get("id").asText();
        send("DELETE", "/api/users/" + owner + "/projects/" + project + "/members/" + member, owner, null, 204);
        JsonNode inTheirPlace = send("POST", "/api/users/" + owner + "/reminders/due", owner, null, 200);
        assertEquals(1, inTheirPlace.size());
        assertEquals(handover, inTheirPlace.get(0).get("obligationId").asText());
    }

    @Test
    void sponsorsDonorsAndADeletedProjectLeaveNothingBehind() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Da eliminare");
        String keeper = project(owner, "Resta");
        String stake = "/api/projects/" + project + "/stakeholders";
        String grants = "/api/projects/" + project + "/grants";

        String sponsor = send("POST", stake + "/sponsors", owner, Map.of("name", "Acme"), 200).get("id").asText();
        send("POST", stake + "/commitments", owner, Map.of("sponsorId", sponsor, "committedAmount", 100), 200);
        send("DELETE", stake + "/sponsors/" + sponsor, owner, null, 204);
        assertTrue(send("GET", stake + "/commitments", owner, null, 200).isEmpty(), "a sponsor goes with its commitments");

        String donor = send("POST", stake + "/donors", owner, Map.of("name", "Ada"), 200).get("id").asText();
        send("POST", stake + "/donations", owner, Map.of("donorId", donor, "amount", 50), 200);
        send("DELETE", stake + "/donors/" + donor, owner, null, 204);
        assertTrue(send("GET", stake + "/donations", owner, null, 200).isEmpty(), "a donor goes with their donations");

        // A sponsor registered here and supporting another project too moves there when this project goes.
        String shared = send("POST", stake + "/sponsors", owner, Map.of("name", "Condiviso"), 200).get("id").asText();
        context.getBean(SponsorCommitmentRepository.class).save(commitment(shared, keeper));
        JsonNode listed = send("GET", stake + "/sponsors", owner, null, 200).get(0);
        assertTrue(listed.get("registeredHere").asBoolean());
        assertFalse(send("GET", "/api/projects/" + keeper + "/stakeholders/sponsors", owner, null, 200).get(0).get("registeredHere").asBoolean());
        send("DELETE", stake + "/sponsors/" + shared, owner, null, 409);

        String call = send("POST", grants + "/calls", owner, Map.of("title", "Bando"), 200).get("id").asText();
        send("POST", grants + "/calls/" + call + "/requirements", owner, Map.of("description", "Statuto"), 200);
        send("POST", grants + "/calls/" + call + "/submissions", owner, Map.of(), 200);
        String budget = send("POST", "/api/projects/" + project + "/finance/budgets", owner, Map.of("name", "B"), 200).get("id").asText();
        String line = send("POST", "/api/projects/" + project + "/finance/budgets/" + budget + "/lines", owner, Map.of("name", "L"), 200)
                .get("id").asText();
        send("POST", grants + "/obligations", owner, Map.of("title", "Rendiconto", "linkedBudgetLineId", line), 200);
        send("POST", grants + "/reporting-periods", owner, Map.of("name", "Q1", "periodStart", "2027-01-01", "periodEnd", "2027-03-31"), 200);
        send("POST", stake, owner, Map.of("name", "Comune"), 200);
        send("POST", stake + "/partners", owner, Map.of("name", "Partner"), 200);
        String stays = send("POST", stake + "/donors", owner, Map.of("name", "Resta"), 200).get("id").asText();
        send("POST", stake + "/donations", owner, Map.of("donorId", stays, "amount", 5), 200);

        send("DELETE", "/api/users/" + owner + "/projects/" + project, owner, null, 204);
        assertTrue(context.getBean(GrantCallRepository.class).findByProjectId(project).isEmpty());
        assertTrue(context.getBean(CallRequirementRepository.class).findByCallIdOrderBySortOrderAsc(call).isEmpty());
        assertTrue(context.getBean(SubmissionPackageRepository.class).findByCallIdOrderByCreatedAtDesc(call).isEmpty());
        assertTrue(context.getBean(ObligationRecordRepository.class).findByProjectIdOrderByDeadlineAsc(project).isEmpty());
        assertTrue(context.getBean(ReportingPeriodRepository.class).findByProjectIdOrderByDueDateAsc(project).isEmpty());
        assertTrue(context.getBean(StakeholderRepository.class).findByProjectIdOrderByNameAsc(project).isEmpty());
        assertTrue(context.getBean(PartnerOrganisationRepository.class).findByProjectIdOrderByNameAsc(project).isEmpty());
        assertTrue(context.getBean(DonorRepository.class).findByProjectId(project).isEmpty());
        assertTrue(context.getBean(DonationRepository.class).findByProjectIdOrderByDonationDateDesc(project).isEmpty());
        assertEquals(keeper, context.getBean(SponsorRepository.class).findById(shared).orElseThrow().getProjectId(),
                "the shared sponsor moved to the project it still supports");
        assertTrue(send("GET", "/api/projects/" + keeper + "/stakeholders/sponsors", owner, null, 200).get(0).get("registeredHere").asBoolean());
    }

    @Test
    void grantsAndStakeholdersTravelInTheWorkspaceExport() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Esportato");
        String grants = "/api/projects/" + project + "/grants";
        String stake = "/api/projects/" + project + "/stakeholders";
        String call = send("POST", grants + "/calls", owner, Map.of("title", "Bando europeo", "status", "AWARDED",
                "awardedAmount", 900), 200).get("id").asText();
        send("POST", grants + "/calls/" + call + "/requirements", owner, Map.of("description", "Partner esteri", "mandatory", false), 200);
        String sub = send("POST", grants + "/calls/" + call + "/submissions", owner, Map.of("notes", "Bozza"), 200).get("id").asText();
        send("PUT", grants + "/calls/" + call + "/submissions/" + sub, owner, Map.of("status", "SUBMITTED"), 200);
        send("POST", grants + "/obligations", owner, Map.of("title", "Logo sul sito", "deadline", "2027-05-01", "remindDaysBefore", 10), 200);
        send("POST", grants + "/reporting-periods", owner, Map.of("name", "Primo semestre", "periodStart", "2027-01-01", "periodEnd", "2027-06-30"), 200);
        send("POST", stake, owner, Map.of("name", "Comune", "influenceLevel", "HIGH"), 200);
        send("POST", stake + "/partners", owner, Map.of("name", "Università", "roleInProject", "COORDINATOR"), 200);
        String sponsor = send("POST", stake + "/sponsors", owner, Map.of("name", "Acme", "type", "FOUNDATION"), 200).get("id").asText();
        send("POST", stake + "/commitments", owner, Map.of("sponsorId", sponsor, "committedAmount", 300, "status", "AGREED"), 200);
        String donor = send("POST", stake + "/donors", owner, Map.of("name", "Ada"), 200).get("id").asText();
        send("POST", stake + "/donations", owner, Map.of("donorId", donor, "amount", 40, "isRestricted", true), 200);
        Map<String, Object> request = json.readValue(getClass().getResourceAsStream("/contracts/grant-project-request.json"),
                new TypeReference<>() { });
        request.put("origin", Map.of("app", "associago", "type", "grant_call", "id", "export-" + UUID.randomUUID()));
        String suiteProject = send("POST", "/api/users/" + owner + "/projects/from-grant", owner, request, 200).get("projectId").asText();

        // Funding in another currency is not added to the coverage.
        String finance = "/api/projects/" + project + "/finance";
        String budget = send("POST", finance + "/budgets", owner, Map.of("name", "B", "currency", "EUR"), 200).get("id").asText();
        send("POST", finance + "/budgets/" + budget + "/lines", owner, Map.of("name", "L", "plannedAmount", 1000), 200);
        send("POST", finance + "/funding", owner, Map.of("name", "Euro", "totalAmount", 500, "currency", "EUR"), 200);
        send("POST", finance + "/funding", owner, Map.of("name", "Dollari", "totalAmount", 500, "currency", "USD"), 200);
        JsonNode analytics = send("GET", finance + "/analytics", owner, null, 200);
        assertEquals(500.0, analytics.get("totalFunding").asDouble(), 0.001);
        assertEquals(50.0, analytics.get("fundingCoverage").asDouble(), 0.001);
        assertEquals(1, analytics.get("fundingInOtherCurrencies").asInt());

        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        String other = user("Altro");
        JsonNode summary = send("POST", "/api/users/" + other + "/workspace/import", other, json.convertValue(exported, Map.class), 200);
        assertTrue(summary.get("warnings").toString().contains("without its origin"), summary.toString());

        Map<String, String> imported = new HashMap<>();
        for (JsonNode p : send("GET", "/api/users/" + other + "/projects", other, null, 200)) imported.put(p.get("name").asText(), p.get("id").asText());
        String copy = imported.get("Esportato");
        String copyGrants = "/api/projects/" + copy + "/grants";
        JsonNode copiedCall = send("GET", copyGrants + "/calls", other, null, 200).get(0);
        assertEquals("AWARDED", copiedCall.get("status").asText());
        assertEquals(900.0, copiedCall.get("awardedAmount").asDouble(), 0.001);
        JsonNode requirement = send("GET", copyGrants + "/calls/" + copiedCall.get("id").asText() + "/requirements", other, null, 200).get(0);
        assertFalse(requirement.get("mandatory").asBoolean());
        JsonNode submission = send("GET", copyGrants + "/calls/" + copiedCall.get("id").asText() + "/submissions", other, null, 200).get(0);
        assertEquals("SUBMITTED", submission.get("status").asText());
        assertTrue(submission.get("submittedBy").isNull(), "people of another workspace are not carried");
        assertEquals(10, send("GET", copyGrants + "/obligations", other, null, 200).get(0).get("remindDaysBefore").asInt());
        assertEquals(1, send("GET", copyGrants + "/reporting-periods", other, null, 200).size());
        String copyStake = "/api/projects/" + copy + "/stakeholders";
        assertEquals("HIGH", send("GET", copyStake, other, null, 200).get(0).get("influenceLevel").asText());
        assertEquals("COORDINATOR", send("GET", copyStake + "/partners", other, null, 200).get(0).get("roleInProject").asText());
        assertEquals("AGREED", send("GET", copyStake + "/commitments", other, null, 200).get(0).get("status").asText());
        assertTrue(send("GET", copyStake + "/donations", other, null, 200).get(0).get("isRestricted").asBoolean());
        JsonNode suiteCopy = send("GET", "/api/projects/" + imported.get("Comunità che leggono 2027") + "/grants/calls", other, null, 200).get(0);
        assertTrue(suiteCopy.get("origin").isNull(), "the origin is already taken by the source workspace");
        assertNotNull(suiteProject);
    }

    // ---- helpers ----

    private static SponsorCommitment commitment(String sponsor, String project) {
        SponsorCommitment c = new SponsorCommitment();
        c.setSponsorId(sponsor);
        c.setProjectId(project);
        c.setStatus("ACTIVE");
        return c;
    }

    private JsonNode callOf(String actor, String grants, String call) throws Exception {
        for (JsonNode c : send("GET", grants + "/calls", actor, null, 200)) if (call.equals(c.get("id").asText())) return c;
        throw new AssertionError("Call not listed: " + call);
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "grants-" + UUID.randomUUID(),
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

package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.repository.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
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
 * Meetings of a project on a real SQLite database: series, agenda, participants, minutes, decisions in the decision
 * log and to Change Control, actions as tasks, permissions, the calendar and its feed, the PDF, project deletion and
 * the workspace export.
 */
class MeetingsE2ETest {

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
    void wrongValuesAreRefused() throws Exception {
        String owner = user("Titolare");
        String meetings = "/api/projects/" + project(owner, "Valori") + "/meetings";
        send("POST", meetings, owner, Map.of("startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T11:00"), 400);
        send("POST", meetings, owner, Map.of("title", "Riunione", "startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T09:00"), 400);
        send("POST", meetings, owner, Map.of("title", "Riunione", "startsAt", "domani", "endsAt", "2027-03-01T11:00"), 400);
        send("POST", meetings, owner, Map.of("title", "x".repeat(256), "startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T11:00"), 400);
        Map<String, Object> series = new HashMap<>(Map.of("title", "Serie", "startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T11:00"));
        series.put("recurrence", Map.of("frequency", "DAILY", "count", 3));
        send("POST", meetings, owner, series, 400);
        series.put("recurrence", Map.of("frequency", "WEEKLY", "count", 3, "until", "2027-04-01"));
        send("POST", meetings, owner, series, 400);
        series.put("recurrence", Map.of("frequency", "WEEKLY"));
        send("POST", meetings, owner, series, 400);
        series.put("recurrence", Map.of("frequency", "WEEKLY", "count", 1));
        send("POST", meetings, owner, series, 400);
        series.put("recurrence", Map.of("frequency", "WEEKLY", "count", 105));
        send("POST", meetings, owner, series, 400);
        series.put("recurrence", Map.of("frequency", "WEEKLY", "until", "2029-03-02"));
        send("POST", meetings, owner, series, 400);
        series.put("recurrence", Map.of("frequency", "WEEKLY", "until", "2029-03-01"));
        send("POST", meetings, owner, series, 400); // 105 weeks: more meetings than a series may hold
        series.put("recurrence", Map.of("frequency", "WEEKLY", "interval", 13, "count", 3));
        send("POST", meetings, owner, series, 400);
        assertEquals(0, send("GET", meetings, owner, null, 200).size(), "nothing refused was saved");

        String id = send("POST", meetings, owner, Map.of("title", "Riunione", "startsAt", "2027-03-01T10:00:30",
                "endsAt", "2027-03-01T11:00"), 200).get("id").asText();
        JsonNode meeting = send("GET", meetings + "/" + id, owner, null, 200);
        assertEquals("2027-03-01T10:00", meeting.get("startsAt").asText(), "seconds are dropped");
        assertEquals("PLANNED", meeting.get("status").asText());
        send("PUT", meetings + "/" + id, owner, Map.of("status", "POSTPONED"), 400);
        send("PUT", meetings + "/" + id, owner, Map.of("endsAt", "2027-03-01T09:00"), 400);
        send("PUT", meetings + "/" + id + "?scope=ALWAYS", owner, Map.of("title", "Altro"), 400);
        send("GET", meetings + "/sconosciuta", owner, null, 404);
        send("GET", "/api/projects/" + project(owner, "Altro") + "/meetings/" + id, owner, null, 404);
    }

    @Test
    void aSeriesRepeatsAndChangesReachThisOrTheFollowingMeetings() throws Exception {
        String owner = user("Titolare");
        String meetings = "/api/projects/" + project(owner, "Serie") + "/meetings";
        Map<String, Object> weekly = new HashMap<>(Map.of("title", "Punto settimanale", "startsAt", "2027-03-01T09:30",
                "endsAt", "2027-03-01T10:00", "location", "Sala 2"));
        weekly.put("recurrence", Map.of("frequency", "WEEKLY", "interval", 2, "count", 4));
        JsonNode first = send("POST", meetings, owner, weekly, 200);
        assertEquals("WEEKLY", first.get("series").get("frequency").asText());
        assertEquals(2, first.get("series").get("interval").asInt());
        List<String> starts = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (JsonNode m : send("GET", meetings, owner, null, 200)) {
            starts.add(m.get("startsAt").asText());
            ids.add(m.get("id").asText());
        }
        assertEquals(List.of("2027-03-01T09:30", "2027-03-15T09:30", "2027-03-29T09:30", "2027-04-12T09:30"), starts);

        Map<String, Object> monthly = new HashMap<>(Map.of("title", "Fine mese", "startsAt", "2027-01-31T17:00", "endsAt", "2027-01-31T18:00"));
        monthly.put("recurrence", Map.of("frequency", "MONTHLY", "until", "2027-04-30"));
        send("POST", meetings, owner, monthly, 200);
        List<String> monthEnds = new ArrayList<>();
        for (JsonNode m : send("GET", meetings, owner, null, 200)) {
            if (m.get("title").asText().equals("Fine mese")) monthEnds.add(m.get("startsAt").asText());
        }
        assertEquals(List.of("2027-01-31T17:00", "2027-02-28T17:00", "2027-03-31T17:00", "2027-04-30T17:00"), monthEnds,
                "a monthly series on the 31st comes back to the 31st where the month has one");

        // This meeting only: the others keep title and time.
        send("PUT", meetings + "/" + ids.get(1), owner, Map.of("title", "Punto spostato", "startsAt", "2027-03-16T09:30",
                "endsAt", "2027-03-16T10:00", "status", "HELD", "minutes", "Fatto"), 200);
        assertEquals("Punto settimanale", send("GET", meetings + "/" + ids.get(2), owner, null, 200).get("title").asText());

        // This and the following: a move by one hour and a longer meeting reach the later ones, state and minutes do not.
        JsonNode moved = send("PUT", meetings + "/" + ids.get(2) + "?scope=FOLLOWING", owner, Map.of("title", "Punto lungo",
                "startsAt", "2027-03-29T10:30", "endsAt", "2027-03-29T11:30", "status", "CANCELLED", "location", ""), 200);
        assertEquals("CANCELLED", moved.get("status").asText());
        assertTrue(moved.get("location").isNull());
        JsonNode last = send("GET", meetings + "/" + ids.get(3), owner, null, 200);
        assertEquals("Punto lungo", last.get("title").asText());
        assertEquals("2027-04-12T10:30", last.get("startsAt").asText());
        assertEquals("2027-04-12T11:30", last.get("endsAt").asText());
        assertEquals("PLANNED", last.get("status").asText());
        assertTrue(last.get("location").isNull());
        JsonNode earlier = send("GET", meetings + "/" + ids.get(0), owner, null, 200);
        assertEquals("Punto settimanale", earlier.get("title").asText());
        assertEquals("Sala 2", earlier.get("location").asText());
        assertEquals("Fatto", send("GET", meetings + "/" + ids.get(1), owner, null, 200).get("minutes").asText());

        // Deleting this and the following leaves the earlier ones; deleting the rest removes the series.
        send("DELETE", meetings + "/" + ids.get(2) + "?scope=FOLLOWING", owner, null, 204);
        send("GET", meetings + "/" + ids.get(3), owner, null, 404);
        send("GET", meetings + "/" + ids.get(0), owner, null, 200);
        MeetingSeriesRepository series = context.getBean(MeetingSeriesRepository.class);
        String seriesId = first.get("seriesId").asText();
        assertTrue(series.existsById(seriesId));
        send("DELETE", meetings + "/" + ids.get(1), owner, null, 204);
        send("DELETE", meetings + "/" + ids.get(0) + "?scope=FOLLOWING", owner, null, 204);
        assertFalse(series.existsById(seriesId), "a series without meetings goes");
    }

    @Test
    void agendaParticipantsDecisionsAndActions() throws Exception {
        String owner = user("Titolare");
        String colleague = user("Collega");
        String stranger = user("Estraneo");
        String project = project(owner, "Riunioni");
        String other = project(owner, "Altro progetto");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", colleague, "role", "EDITOR"), 200);
        String meetings = "/api/projects/" + project + "/meetings";
        String id = send("POST", meetings, owner, Map.of("title", "Avvio", "startsAt", "2027-03-01T10:00",
                "endsAt", "2027-03-01T11:30"), 200).get("id").asText();
        String meeting = meetings + "/" + id;
        String second = send("POST", meetings, owner, Map.of("title", "Seconda", "startsAt", "2027-03-08T10:00",
                "endsAt", "2027-03-08T11:00"), 200).get("id").asText();
        String otherTask = send("POST", "/api/users/" + owner + "/projects/" + other + "/tasks", owner, Map.of("title", "Fuori"), 201).get("id").asText();
        String task = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner, Map.of("title", "Piano"), 201).get("id").asText();

        // Agenda in sections, in order; moving an item renumbers both sections.
        JsonNode detail = send("POST", meeting + "/sections", owner, Map.of("title", "Apertura"), 200);
        String opening = detail.get("sections").get(0).get("id").asText();
        String closing = send("POST", meeting + "/sections", owner, Map.of("title", "Chiusura"), 200).get("sections").get(1).get("id").asText();
        send("POST", meeting + "/items", owner, Map.of("sectionId", opening, "title", "Benvenuto", "durationMinutes", 5), 200);
        send("POST", meeting + "/items", owner, Map.of("sectionId", opening, "title", "Obiettivi", "presenter", "Collega", "taskId", task), 200);
        detail = send("POST", meeting + "/items", owner, Map.of("sectionId", opening, "title", "Rischi"), 200);
        JsonNode openingItems = detail.get("sections").get(0).get("items");
        assertEquals(List.of("Benvenuto", "Obiettivi", "Rischi"), titles(openingItems));
        assertEquals("Piano", openingItems.get(1).get("taskTitle").asText());
        String goals = openingItems.get(1).get("id").asText();
        String risks = openingItems.get(2).get("id").asText();
        send("POST", meeting + "/items", owner, Map.of("sectionId", opening, "title", "Fuori", "taskId", otherTask), 404);
        send("POST", meeting + "/items", owner, Map.of("sectionId", opening, "title", "Lungo", "durationMinutes", 1441), 400);
        send("POST", meetings + "/" + second + "/items", owner, Map.of("sectionId", opening, "title", "Altrove"), 404);
        detail = send("PUT", meeting + "/items/" + risks, owner, Map.of("position", 0), 200);
        assertEquals(List.of("Rischi", "Benvenuto", "Obiettivi"), titles(detail.get("sections").get(0).get("items")));
        detail = send("PUT", meeting + "/items/" + goals, owner, Map.of("sectionId", closing, "minutes", "Obiettivi approvati"), 200);
        assertEquals(List.of("Rischi", "Benvenuto"), titles(detail.get("sections").get(0).get("items")));
        assertEquals(0, detail.get("sections").get(0).get("items").get(0).get("position").asInt());
        assertEquals(1, detail.get("sections").get(0).get("items").get(1).get("position").asInt());
        assertEquals("Obiettivi approvati", detail.get("sections").get(1).get("items").get(0).get("minutes").asText());
        detail = send("PUT", meeting + "/sections/" + closing, owner, Map.of("position", 0, "title", "Decisioni"), 200);
        assertEquals("Decisioni", detail.get("sections").get(0).get("title").asText());

        // Participants: people of the project once each, or guests by name.
        detail = send("POST", meeting + "/participants", owner, Map.of("userId", colleague), 200);
        assertEquals("Collega", detail.get("participants").get(0).get("name").asText());
        assertEquals("INVITED", detail.get("participants").get(0).get("attendance").asText());
        send("POST", meeting + "/participants", owner, Map.of("userId", colleague), 409);
        // The name stays with the row: a person later removed from the workspace is still listed by name.
        var participantRows = context.getBean(MeetingParticipantRepository.class);
        var stored = participantRows.findByMeetingId(id).get(0);
        assertEquals("Collega", stored.getName());
        stored.setUserId(UUID.randomUUID().toString());
        participantRows.save(stored);
        assertEquals("Collega", send("GET", meeting, owner, null, 200).get("participants").get(0).get("name").asText());
        stored.setUserId(colleague);
        participantRows.save(stored);
        send("POST", meeting + "/participants", owner, Map.of("userId", stranger), 404);
        send("POST", meeting + "/participants", owner, Map.of("name", "Ospite", "attendance", "FORSE"), 400);
        detail = send("POST", meeting + "/participants", owner, Map.of("name", "Ospite esterno", "attendance", "PRESENT"), 200);
        String guest = detail.get("participants").get(1).get("id").asText();
        detail = send("PUT", meeting + "/participants/" + guest, owner, Map.of("attendance", "EXCUSED"), 200);
        assertEquals("EXCUSED", detail.get("participants").get(1).get("attendance").asText());

        // Decisions go to the project's decision log; one may lead to a change request.
        send("POST", meeting + "/decisions", owner, Map.of("title", "Senza testo"), 400);
        send("POST", meeting + "/decisions", owner, Map.of("title", "Altrove", "decision", "x", "agendaItemId", "nessuno"), 404);
        detail = send("POST", meeting + "/decisions", owner, Map.of("title", "Budget fase 2", "decision", "Spostare 2.000 € sulla formazione",
                "rationale", "Più iscritti del previsto", "agendaItemId", goals), 200);
        JsonNode decision = detail.get("decisions").get(0);
        assertEquals(goals, decision.get("agendaItemId").asText());
        String decisionId = decision.get("id").asText();
        JsonNode log = send("GET", "/api/projects/" + project + "/changes/decisions", owner, null, 200);
        assertEquals(id, log.get(0).get("meetingId").asText());
        detail = send("POST", meeting + "/decisions/" + decisionId + "/change-request", owner, null, 200);
        JsonNode request = detail.get("decisions").get(0).get("changeRequest");
        assertEquals("Budget fase 2", request.get("title").asText());
        assertEquals("DRAFT", request.get("status").asText());
        send("POST", meeting + "/decisions/" + decisionId + "/change-request", owner, null, 409);
        JsonNode requests = send("GET", "/api/projects/" + project + "/changes/requests", owner, null, 200);
        assertEquals("Spostare 2.000 € sulla formazione", requests.get(0).get("description").asText());
        assertEquals("Più iscritti del previsto", requests.get(0).get("motivation").asText());

        // Actions are tasks of the project, for someone and by a day; removing the link keeps the task.
        send("POST", meeting + "/actions", owner, Map.of("title", "Per chi non c'è", "assigneeId", stranger), 404);
        send("POST", meeting + "/actions", owner, Map.of("title", "Data storta", "deadline", "presto"), 400);
        detail = send("POST", meeting + "/actions", owner, Map.of("title", "Preparare il calendario corsi", "assigneeId", colleague,
                "deadline", "2027-03-15", "agendaItemId", goals), 200);
        JsonNode action = detail.get("actions").get(0);
        assertEquals("Collega", action.get("assignee").asText());
        assertEquals("2027-03-15", action.get("deadline").asText());
        assertFalse(action.get("done").asBoolean());
        String actionTask = action.get("taskId").asText();
        JsonNode created = send("GET", "/api/users/" + owner + "/projects/" + project + "/tasks/" + actionTask, owner, null, 200);
        assertEquals("Preparare il calendario corsi", created.get("title").asText());
        detail = send("POST", meeting + "/actions", owner, Map.of("title", "Seconda azione"), 200);
        String secondTask = detail.get("actions").get(1).get("taskId").asText();
        send("DELETE", "/api/users/" + owner + "/projects/" + project + "/tasks/" + secondTask, owner, null, 204);
        assertEquals(1, send("GET", meeting, owner, null, 200).get("actions").size(), "a deleted task leaves the meeting");
        assertTrue(context.getBean(MeetingActionRepository.class).findByTaskId(secondTask).isEmpty(), "no link stays behind");
        detail = send("DELETE", meeting + "/actions/" + action.get("id").asText(), owner, null, 200);
        assertEquals(0, detail.get("actions").size());
        send("GET", "/api/users/" + owner + "/projects/" + project + "/tasks/" + actionTask, owner, null, 200);

        // Deleting an item keeps its decision, without the item; deleting the meeting keeps the decision in the log.
        send("DELETE", meeting + "/sections/" + closing, owner, null, 200);
        assertTrue(send("GET", meeting, owner, null, 200).get("decisions").get(0).get("agendaItemId").isNull());
        send("DELETE", meeting, owner, null, 204);
        JsonNode kept = send("GET", "/api/projects/" + project + "/changes/decisions", owner, null, 200).get(0);
        assertEquals("Budget fase 2", kept.get("title").asText());
        assertTrue(kept.get("meetingId").isNull());
        assertTrue(context.getBean(MeetingParticipantRepository.class).findByMeetingId(id).isEmpty());
        assertTrue(context.getBean(MeetingAgendaItemRepository.class).findByMeetingIdOrderByPositionAsc(id).isEmpty());
    }

    @Test
    void catalogRolesDecideWhoReadsAndChangesMeetings() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Ruoli di catalogo");
        String meetings = "/api/projects/" + project + "/meetings";
        String id = send("POST", meetings, owner, Map.of("title", "Riunione", "startsAt", "2027-03-01T10:00",
                "endsAt", "2027-03-01T11:00"), 200).get("id").asText();
        Map<String, String> people = new LinkedHashMap<>();
        for (String role : List.of("role-lead", "role-member", "role-planner", "role-admin", "role-finance-mgr", "role-grant-mgr",
                "role-sponsor-viewer", "role-auditor")) {
            String person = user(role);
            send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", person, "role", "EDITOR"), 200);
            send("PATCH", "/api/users/" + owner + "/projects/" + project + "/members/" + person + "/role", owner, Map.of("systemRoleId", role), 200);
            people.put(role, person);
        }
        for (String role : List.of("role-lead", "role-member", "role-planner", "role-admin")) {
            send("GET", meetings, people.get(role), null, 200);
            send("POST", meetings + "/" + id + "/sections", people.get(role), Map.of("title", role), 200);
            assertEquals(1, send("GET", "/api/users/" + people.get(role) + "/meetings?from=2027-03-01&to=2027-03-02", people.get(role), null, 200).size(), role);
        }
        for (String role : List.of("role-finance-mgr", "role-grant-mgr")) {
            send("GET", meetings + "/" + id, people.get(role), null, 200);
            send("POST", meetings + "/" + id + "/sections", people.get(role), Map.of("title", role), 403);
        }
        for (String role : List.of("role-sponsor-viewer", "role-auditor")) {
            send("GET", meetings, people.get(role), null, 403);
            assertEquals(0, send("GET", "/api/users/" + people.get(role) + "/meetings?from=2027-03-01&to=2027-03-02", people.get(role), null, 200).size(), role);
        }

        // Only people who read the project can be named: the list says so before the server would refuse.
        List<String> named = new ArrayList<>();
        send("GET", meetings + "/people", people.get("role-member"), null, 200).forEach(p -> named.add(p.get("id").asText()));
        assertTrue(named.containsAll(List.of(owner, people.get("role-lead"), people.get("role-finance-mgr"))), named.toString());
        assertFalse(named.contains(people.get("role-sponsor-viewer")) || named.contains(people.get("role-auditor")), named.toString());
        send("POST", meetings + "/" + id + "/participants", owner, Map.of("userId", people.get("role-sponsor-viewer")), 404);

        // A decision that opened a change request is changed only by who may change Change Control.
        String meeting = meetings + "/" + id;
        String plain = send("POST", meeting + "/decisions", owner, Map.of("title", "Semplice", "decision", "Sì"), 200).get("decisions").get(0).get("id").asText();
        String linked = send("POST", meeting + "/decisions", owner, Map.of("title", "Con richiesta", "decision", "Sì"), 200).get("decisions").get(1).get("id").asText();
        send("POST", meeting + "/decisions/" + linked + "/change-request", people.get("role-lead"), null, 200);
        send("POST", meeting + "/decisions/" + linked + "/change-request", people.get("role-member"), null, 403);
        send("PUT", meeting + "/decisions/" + linked, people.get("role-member"), Map.of("decision", "Riscritta"), 403);
        send("DELETE", meeting + "/decisions/" + linked, people.get("role-member"), null, 403);
        send("PUT", meeting + "/decisions/" + plain, people.get("role-member"), Map.of("decision", "Riscritta"), 200);
        send("PUT", meeting + "/decisions/" + linked, people.get("role-lead"), Map.of("rationale", "Approvata"), 200);
    }

    @Test
    void readersReadAndOnlyWritersChange() throws Exception {
        String owner = user("Titolare");
        String reader = user("Lettore");
        String stranger = user("Estraneo");
        String project = project(owner, "Permessi");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", reader, "role", "VIEWER"), 200);
        String meetings = "/api/projects/" + project + "/meetings";
        String id = send("POST", meetings, owner, Map.of("title", "Riunione", "startsAt", "2027-03-01T10:00",
                "endsAt", "2027-03-01T11:00"), 200).get("id").asText();
        String meeting = meetings + "/" + id;
        send("POST", meeting + "/sections", owner, Map.of("title", "Unica"), 200);
        String decision = send("POST", meeting + "/decisions", owner, Map.of("title", "D", "decision", "Sì"), 200)
                .get("decisions").get(0).get("id").asText();

        send("GET", meetings, reader, null, 200);
        send("GET", meeting, reader, null, 200);
        assertTrue(pdfText(meeting + "/pdf", reader).contains("Meeting notes"));
        send("POST", meetings, reader, Map.of("title", "No", "startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T11:00"), 403);
        send("PUT", meeting, reader, Map.of("minutes", "No"), 403);
        send("POST", meeting + "/sections", reader, Map.of("title", "No"), 403);
        send("POST", meeting + "/participants", reader, Map.of("name", "No"), 403);
        send("POST", meeting + "/decisions", reader, Map.of("title", "No", "decision", "No"), 403);
        send("POST", meeting + "/decisions/" + decision + "/change-request", reader, null, 403);
        send("POST", meeting + "/actions", reader, Map.of("title", "No"), 403);
        send("DELETE", meeting, reader, null, 403);
        send("GET", meetings, stranger, null, 403);
        send("GET", meeting, stranger, null, 403);
        send("GET", meetings, null, null, 400);
    }

    @Test
    void meetingsReachTheCalendarAndItsFeed() throws Exception {
        String owner = user("Titolare");
        String stranger = user("Estraneo");
        String project = project(owner, "Calendario");
        String meetings = "/api/projects/" + project + "/meetings";
        LocalDate day = LocalDate.now().plusDays(10);
        String id = send("POST", meetings, owner, Map.of("title", "Riunione; con, segni", "startsAt", day + "T14:00",
                "endsAt", day + "T15:00", "location", "Sala A"), 200).get("id").asText();
        String cancelled = send("POST", meetings, owner, Map.of("title", "Saltata", "startsAt", day.plusDays(1) + "T14:00",
                "endsAt", day.plusDays(1) + "T15:00"), 200).get("id").asText();
        send("PUT", meetings + "/" + cancelled, owner, Map.of("status", "CANCELLED"), 200);

        JsonNode mine = send("GET", "/api/users/" + owner + "/meetings?from=" + day + "&to=" + day.plusDays(1), owner, null, 200);
        assertEquals(2, mine.size());
        assertEquals(project, mine.get(0).get("projectId").asText());
        assertEquals(0, send("GET", "/api/users/" + owner + "/meetings?from=" + day.plusDays(2) + "&to=" + day.plusDays(3), owner, null, 200).size());
        assertEquals(0, send("GET", "/api/users/" + stranger + "/meetings?from=" + day + "&to=" + day.plusDays(1), stranger, null, 200).size());
        send("GET", "/api/users/" + owner + "/meetings?from=" + day + "&to=" + day.plusDays(1), stranger, null, 403);
        send("GET", "/api/users/" + owner + "/meetings?from=" + day + "&to=" + day.minusDays(1), owner, null, 400);
        send("GET", "/api/users/" + owner + "/meetings?from=" + day + "&to=" + day.plusYears(2), owner, null, 400);

        String feed = text("/api/calendar/feed/" + send("GET", "/api/users/" + owner + "/calendar/token", owner, null, 200).get("token").asText() + ".ics");
        String compact = day.toString().replace("-", "");
        assertTrue(feed.contains("UID:librepm-meeting-" + id + "@librepm.app"), feed);
        assertTrue(feed.contains("SUMMARY:Riunione\\; con\\, segni"), feed);
        assertTrue(feed.contains("DTSTART:" + compact + "T140000\r\n"), "local time, as typed in the app");
        assertTrue(feed.contains("LOCATION:Sala A"));
        assertTrue(feed.contains("UID:librepm-meeting-" + cancelled + "@librepm.app"));
        assertTrue(feed.contains("STATUS:CANCELLED"));
        String strangerFeed = text("/api/calendar/feed/" + send("GET", "/api/users/" + stranger + "/calendar/token", stranger, null, 200).get("token").asText() + ".ics");
        assertFalse(strangerFeed.contains("librepm-meeting-"));
    }

    @Test
    void thePdfPrintsTheNotesInTheLanguageOfTheInterface() throws Exception {
        String owner = user("Titolare");
        String project = project(owner, "Łódź 2027");
        String meeting = "/api/projects/" + project + "/meetings/" + send("POST", "/api/projects/" + project + "/meetings", owner,
                Map.of("title", "Spotkanie zespołu", "startsAt", "2027-03-01T10:00", "endsAt", "2027-03-01T11:00",
                        "location", "Sala żółta"), 200).get("id").asText();
        String section = send("POST", meeting + "/sections", owner, Map.of("title", "Budżet"), 200).get("sections").get(0).get("id").asText();
        send("POST", meeting + "/items", owner, Map.of("sectionId", section, "title", "Koszty", "minutes", "Zatwierdzono 2 000 €"), 200);
        send("POST", meeting + "/participants", owner, Map.of("name", "Zoë Façade", "attendance", "PRESENT"), 200);
        send("POST", meeting + "/decisions", owner, Map.of("title", "Decyzja", "decision", "Tak"), 200);
        send("POST", meeting + "/actions", owner, Map.of("title", "Wysłać raport", "deadline", "2027-03-10"), 200);

        String polish = pdfText(meeting + "/pdf?lang=pl", owner);
        for (String expected : List.of("Spotkanie zespołu", "Notatki ze spotkania", "Łódź 2027", "Sala żółta", "Uczestnicy",
                "Zoë Façade", "Obecny", "Budżet", "Zatwierdzono 2 000 €", "Decyzje", "Działania", "Wysłać raport")) {
            assertTrue(polish.contains(expected), expected + " missing in: " + polish);
        }
        String english = pdfText(meeting + "/pdf?lang=xx", owner);
        assertTrue(english.contains("Meeting notes") && english.contains("Participants"), english);
        assertFalse(english.toLowerCase(Locale.ROOT).contains("resolution"));

        // Control characters pasted from other programs are not valid in the document the PDF is made from: they go.
        send("PUT", meeting, owner, Map.of("title", "Riunione\u0007 con\u000B segni", "minutes", "Riga\u0001 uno"), 200);
        String pasted = pdfText(meeting + "/pdf?lang=it", owner);
        assertTrue(pasted.contains("Riunione con segni") && pasted.contains("Riga uno"), pasted);
    }

    @Test
    void meetingsGoWithTheirProjectAndTravelInTheWorkspaceExport() throws Exception {
        String owner = user("Titolare");
        String colleague = user("Collega");
        String project = project(owner, "Esportato con riunioni");
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", colleague, "role", "EDITOR"), 200);
        String meetings = "/api/projects/" + project + "/meetings";
        Map<String, Object> weekly = new HashMap<>(Map.of("title", "Settimanale", "startsAt", "2027-03-01T09:00", "endsAt", "2027-03-01T09:30"));
        weekly.put("recurrence", Map.of("frequency", "WEEKLY", "count", 2));
        String id = send("POST", meetings, owner, weekly, 200).get("id").asText();
        String meeting = meetings + "/" + id;
        String section = send("POST", meeting + "/sections", owner, Map.of("title", "Avanzamento"), 200).get("sections").get(0).get("id").asText();
        String item = send("POST", meeting + "/items", owner, Map.of("sectionId", section, "title", "Stato lavori", "durationMinutes", 15,
                "minutes", "In linea"), 200).get("sections").get(0).get("items").get(0).get("id").asText();
        send("POST", meeting + "/participants", owner, Map.of("userId", colleague, "attendance", "PRESENT"), 200);
        JsonNode decided = send("POST", meeting + "/decisions", owner, Map.of("title", "Procedere", "decision", "Si procede", "agendaItemId", item), 200)
                .get("decisions").get(0);
        send("POST", meeting + "/actions", owner, Map.of("title", "Aggiornare il piano", "agendaItemId", item), 200);
        send("PUT", meeting, owner, Map.of("status", "HELD", "minutes", "Riunione breve"), 200);

        String other = user("Altro spazio");
        JsonNode exported = send("GET", "/api/users/" + owner + "/workspace/export", owner, null, 200);
        send("POST", "/api/users/" + other + "/workspace/import", other, json.convertValue(exported, Map.class), 200);
        String copy = null;
        for (JsonNode p : send("GET", "/api/users/" + other + "/projects", other, null, 200)) {
            if (p.get("name").asText().equals("Esportato con riunioni")) copy = p.get("id").asText();
        }
        assertNotNull(copy);
        JsonNode list = send("GET", "/api/projects/" + copy + "/meetings", other, null, 200);
        assertEquals(2, list.size());
        assertEquals(list.get(0).get("seriesId").asText(), list.get(1).get("seriesId").asText(), "the series comes back");
        JsonNode imported = send("GET", "/api/projects/" + copy + "/meetings/" + list.get(0).get("id").asText(), other, null, 200);
        assertEquals("HELD", imported.get("status").asText());
        assertEquals("Riunione breve", imported.get("minutes").asText());
        assertEquals("WEEKLY", imported.get("series").get("frequency").asText());
        JsonNode importedItem = imported.get("sections").get(0).get("items").get(0);
        assertEquals("Stato lavori", importedItem.get("title").asText());
        assertEquals(15, importedItem.get("durationMinutes").asInt());
        JsonNode participant = imported.get("participants").get(0);
        assertEquals("Collega", participant.get("name").asText());
        assertTrue(participant.get("userId").isNull(), "a person of another workspace comes back as a guest");
        assertEquals("PRESENT", participant.get("attendance").asText());
        assertEquals(importedItem.get("id").asText(), imported.get("decisions").get(0).get("agendaItemId").asText());
        assertEquals(send("GET", meeting, owner, null, 200).get("decisions").get(0).get("decidedAt").asText(),
                imported.get("decisions").get(0).get("decidedAt").asText(), "a decision keeps its date");
        assertEquals("Aggiornare il piano", imported.get("actions").get(0).get("title").asText());
        assertEquals(importedItem.get("id").asText(), imported.get("actions").get(0).get("agendaItemId").asText());

        send("POST", meeting + "/decisions/" + decided.get("id").asText() + "/change-request", owner, null, 200);
        send("DELETE", "/api/users/" + owner + "/projects/" + project, owner, null, 204);
        assertTrue(context.getBean(DecisionLogRepository.class).findByProjectIdOrderByDecidedAtDesc(project).isEmpty());
        assertTrue(context.getBean(ChangeRequestRepository.class).findByProjectIdOrderByRequestedAtDesc(project).isEmpty());
        assertTrue(context.getBean(MeetingRepository.class).findByProjectIdOrderByStartsAtAsc(project).isEmpty());
        assertTrue(context.getBean(MeetingSeriesRepository.class).findByProjectId(project).isEmpty());
        assertTrue(context.getBean(MeetingAgendaSectionRepository.class).findByMeetingIdOrderByPositionAsc(id).isEmpty());
        assertTrue(context.getBean(MeetingActionRepository.class).findByMeetingIdOrderByCreatedAtAsc(id).isEmpty());
    }

    private static List<String> titles(JsonNode items) {
        List<String> out = new ArrayList<>();
        items.forEach(i -> out.add(i.get("title").asText()));
        return out;
    }

    private String pdfText(String path, String actor) throws Exception {
        HttpResponse<byte[]> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).header("X-User-Id", actor).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode());
        assertEquals("application/pdf", response.headers().firstValue("Content-Type").orElse(""));
        try (PDDocument document = PDDocument.load(response.body())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String text(String path) throws Exception {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path + ": " + response.body());
        return response.body();
    }

    private String user(String label) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", "meetings-" + UUID.randomUUID(),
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

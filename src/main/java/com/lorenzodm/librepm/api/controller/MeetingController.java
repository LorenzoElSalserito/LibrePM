package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.MeetingVocabulary.Scope;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.MeetingPdf;
import com.lorenzodm.librepm.service.MeetingService;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/**
 * Meetings of a project: the meeting with its series, agenda, participants, minutes, decisions and actions. Reading
 * needs MEETING_READ, every change MEETING_WRITE; an action also needs TASK_WRITE, a change request PROJECT_WRITE.
 */
@RestController
@Transactional
@ChecksOwnPermissions(reads = true)
public class MeetingController {

    private static final String READ = "MEETING_READ";
    private static final String WRITE = "MEETING_WRITE";

    private final MeetingService service;
    private final MeetingPdf pdf;
    private final ProjectAccess access;

    public MeetingController(MeetingService service, MeetingPdf pdf, ProjectAccess access) {
        this.service = service;
        this.pdf = pdf;
        this.access = access;
    }

    private static final String BASE = "/api/projects/{projectId}/meetings";

    @GetMapping(BASE)
    public List<Map<String, Object>> list(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        return service.list(projectId).stream().map(this::summary).toList();
    }

    /** The people a meeting can name as participant or assignee: those who read the project, as the server checks. */
    @GetMapping(BASE + "/people")
    public List<Map<String, Object>> people(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        return access.readers(projectId).stream().map(user -> {
            Map<String, Object> person = new LinkedHashMap<>();
            person.put("id", user.getId());
            person.put("displayName", user.getDisplayName());
            person.put("username", user.getUsername());
            return person;
        }).toList();
    }

    @PostMapping(BASE)
    public Map<String, Object> create(@CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        return detail(service.create(actor, projectId, body));
    }

    @GetMapping(BASE + "/{meetingId}")
    public Map<String, Object> get(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId) {
        access.require(actor, projectId, READ);
        return detail(service.meeting(projectId, meetingId));
    }

    @PutMapping(BASE + "/{meetingId}")
    public Map<String, Object> update(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                      @RequestParam(defaultValue = "THIS") String scope, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        return detail(service.update(projectId, meetingId, body, RequestValues.choice(Scope.class, scope)));
    }

    @DeleteMapping(BASE + "/{meetingId}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                       @RequestParam(defaultValue = "THIS") String scope) {
        access.require(actor, projectId, WRITE);
        service.delete(projectId, meetingId, RequestValues.choice(Scope.class, scope));
        return ResponseEntity.noContent().build();
    }

    /** The meeting notes as a PDF, with headings in the requested language of the interface. */
    @GetMapping(BASE + "/{meetingId}/pdf")
    public ResponseEntity<byte[]> pdf(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                      @RequestParam(defaultValue = "en") String lang) {
        access.require(actor, projectId, READ);
        Meeting meeting = service.meeting(projectId, meetingId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"meeting-" + meeting.getStartsAt().toLocalDate() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf.render(projectId, detail(meeting), lang));
    }

    // Agenda

    @PostMapping(BASE + "/{meetingId}/sections")
    public Map<String, Object> addSection(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                          @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.addSection(projectId, meetingId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @PutMapping(BASE + "/{meetingId}/sections/{sectionId}")
    public Map<String, Object> updateSection(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                             @PathVariable String sectionId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.updateSection(projectId, meetingId, sectionId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @DeleteMapping(BASE + "/{meetingId}/sections/{sectionId}")
    public Map<String, Object> deleteSection(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                             @PathVariable String sectionId) {
        access.require(actor, projectId, WRITE);
        service.deleteSection(projectId, meetingId, sectionId);
        return detail(service.meeting(projectId, meetingId));
    }

    @PostMapping(BASE + "/{meetingId}/items")
    public Map<String, Object> addItem(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                       @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.addItem(projectId, meetingId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @PutMapping(BASE + "/{meetingId}/items/{itemId}")
    public Map<String, Object> updateItem(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                          @PathVariable String itemId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.updateItem(projectId, meetingId, itemId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @DeleteMapping(BASE + "/{meetingId}/items/{itemId}")
    public Map<String, Object> deleteItem(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                          @PathVariable String itemId) {
        access.require(actor, projectId, WRITE);
        service.deleteItem(projectId, meetingId, itemId);
        return detail(service.meeting(projectId, meetingId));
    }

    // Participants

    @PostMapping(BASE + "/{meetingId}/participants")
    public Map<String, Object> addParticipant(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                              @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.addParticipant(projectId, meetingId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @PutMapping(BASE + "/{meetingId}/participants/{participantId}")
    public Map<String, Object> updateParticipant(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                                 @PathVariable String participantId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.updateParticipant(projectId, meetingId, participantId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @DeleteMapping(BASE + "/{meetingId}/participants/{participantId}")
    public Map<String, Object> deleteParticipant(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                                 @PathVariable String participantId) {
        access.require(actor, projectId, WRITE);
        service.deleteParticipant(projectId, meetingId, participantId);
        return detail(service.meeting(projectId, meetingId));
    }

    // Decisions

    @PostMapping(BASE + "/{meetingId}/decisions")
    public Map<String, Object> addDecision(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                           @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.addDecision(actor, projectId, meetingId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @PutMapping(BASE + "/{meetingId}/decisions/{decisionId}")
    public Map<String, Object> updateDecision(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                              @PathVariable String decisionId, @RequestBody Map<String, Object> body) {
        requireDecisionWrite(actor, projectId, meetingId, decisionId);
        service.updateDecision(projectId, meetingId, decisionId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @DeleteMapping(BASE + "/{meetingId}/decisions/{decisionId}")
    public Map<String, Object> deleteDecision(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                              @PathVariable String decisionId) {
        requireDecisionWrite(actor, projectId, meetingId, decisionId);
        service.deleteDecision(projectId, meetingId, decisionId);
        return detail(service.meeting(projectId, meetingId));
    }

    /** Once a decision has opened a change request, changing it also needs PROJECT_WRITE, as in Change Control. */
    private void requireDecisionWrite(String actor, String projectId, String meetingId, String decisionId) {
        access.require(actor, projectId, WRITE);
        if (service.opensChangeRequest(projectId, meetingId, decisionId)) access.require(actor, projectId, "PROJECT_WRITE");
    }

    /** A change request from a decision, in Change Control; the decision then points to it. */
    @PostMapping(BASE + "/{meetingId}/decisions/{decisionId}/change-request")
    public Map<String, Object> requestChange(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                             @PathVariable String decisionId) {
        access.require(actor, projectId, WRITE);
        access.require(actor, projectId, "PROJECT_WRITE");
        service.requestChange(actor, projectId, meetingId, decisionId);
        return detail(service.meeting(projectId, meetingId));
    }

    // Actions

    @PostMapping(BASE + "/{meetingId}/actions")
    public Map<String, Object> addAction(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                         @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        service.addAction(actor, projectId, meetingId, body);
        return detail(service.meeting(projectId, meetingId));
    }

    @DeleteMapping(BASE + "/{meetingId}/actions/{actionId}")
    public Map<String, Object> deleteAction(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String meetingId,
                                            @PathVariable String actionId) {
        access.require(actor, projectId, WRITE);
        service.deleteAction(projectId, meetingId, actionId);
        return detail(service.meeting(projectId, meetingId));
    }

    /** The meetings of every project a person reads, in a span of days, for their calendar. */
    @GetMapping("/api/users/{userId}/meetings")
    public List<Map<String, Object>> calendar(@CurrentUser String actor, @PathVariable String userId,
                                              @RequestParam String from, @RequestParam String to) {
        access.requireSelf(actor, userId);
        LocalDate start = RequestValues.date(from);
        LocalDate end = RequestValues.date(to);
        RequestValues.range(start, end);
        if (end.isAfter(start.plusYears(1))) throw new BadRequestException("Ask for one year at most");
        return service.calendarOf(userId, start, end).stream().map(this::summary).toList();
    }

    // Representation

    private Map<String, Object> summary(Meeting m) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", m.getId());
        out.put("projectId", m.getProjectId());
        out.put("seriesId", m.getSeriesId());
        out.put("title", m.getTitle());
        out.put("startsAt", m.getStartsAt().toString());
        out.put("endsAt", m.getEndsAt().toString());
        out.put("location", m.getLocation());
        out.put("status", m.getStatus());
        return out;
    }

    private Map<String, Object> detail(Meeting m) {
        Map<String, Object> out = summary(m);
        out.put("description", m.getDescription());
        out.put("minutes", m.getMinutes());
        MeetingSeries series = service.seriesOf(m);
        if (series != null) {
            Map<String, Object> rule = new LinkedHashMap<>();
            rule.put("frequency", series.getFrequency());
            rule.put("interval", series.getIntervalCount());
            rule.put("until", series.getUntilDate() == null ? null : series.getUntilDate().toString());
            rule.put("count", series.getOccurrenceCount());
            out.put("series", rule);
        }
        List<MeetingAgendaItem> items = service.items(m.getId());
        List<Map<String, Object>> sections = new ArrayList<>();
        for (MeetingAgendaSection section : service.sections(m.getId())) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("id", section.getId());
            s.put("title", section.getTitle());
            s.put("position", section.getPosition());
            s.put("items", items.stream().filter(i -> section.getId().equals(i.getSectionId()))
                    .sorted(Comparator.comparing(MeetingAgendaItem::getPosition)).map(this::item).toList());
            sections.add(s);
        }
        out.put("sections", sections);
        out.put("participants", service.participants(m.getId()).stream().map(p -> {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", p.getId());
            x.put("userId", p.getUserId());
            x.put("name", service.participantName(p));
            x.put("attendance", p.getAttendance());
            return x;
        }).toList());
        out.put("decisions", service.decisions(m.getId()).stream().map(d -> {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", d.getId());
            x.put("agendaItemId", d.getAgendaItemId());
            x.put("title", d.getTitle());
            x.put("decision", d.getDecision());
            x.put("rationale", d.getRationale());
            x.put("decidedAt", d.getDecidedAt() == null ? null : d.getDecidedAt().toString());
            x.put("changeRequest", service.changeRequest(d).map(r -> Map.of("id", r.getId(), "title", r.getTitle(), "status", r.getStatus())).orElse(null));
            return x;
        }).toList());
        List<Map<String, Object>> actions = new ArrayList<>();
        for (MeetingAction action : service.actions(m.getId())) {
            // A task deleted in the meantime leaves nothing to show.
            service.task(action.getTaskId()).ifPresent(task -> {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("id", action.getId());
                x.put("agendaItemId", action.getAgendaItemId());
                x.put("taskId", task.getId());
                x.put("title", task.getTitle());
                x.put("status", task.getStatus() == null ? null : task.getStatus().getName());
                x.put("done", task.getStatus() != null && task.getStatus().isCompleted());
                x.put("assignee", task.getAssignedTo() == null ? null : MeetingService.personName(task.getAssignedTo()));
                x.put("deadline", task.getDeadline() == null ? null : task.getDeadline().toString());
                actions.add(x);
            });
        }
        out.put("actions", actions);
        return out;
    }

    private Map<String, Object> item(MeetingAgendaItem i) {
        Map<String, Object> x = new LinkedHashMap<>();
        x.put("id", i.getId());
        x.put("title", i.getTitle());
        x.put("position", i.getPosition());
        x.put("durationMinutes", i.getDurationMinutes());
        x.put("presenter", i.getPresenter());
        x.put("notes", i.getNotes());
        x.put("minutes", i.getMinutes());
        Optional<Task> task = service.task(i.getTaskId());
        x.put("taskId", task.map(Task::getId).orElse(null));
        x.put("taskTitle", task.map(Task::getTitle).orElse(null));
        return x;
    }
}

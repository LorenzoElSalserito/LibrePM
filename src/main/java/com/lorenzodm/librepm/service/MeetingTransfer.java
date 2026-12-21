package com.lorenzodm.librepm.service;

import static com.lorenzodm.librepm.service.TransferValues.instant;
import static com.lorenzodm.librepm.service.TransferValues.date;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.MeetingVocabulary.*;
import com.lorenzodm.librepm.repository.*;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Meetings in the workspace export: series, agenda, participants by name, minutes, decisions and the tasks they gave
 * rise to (by the task's reference in the same export). People of another workspace are not carried over: a
 * participant comes back as a guest with the same name. Import is tolerant: what cannot be read is skipped with a warning.
 */
@Component
public class MeetingTransfer {

    private final MeetingRepository meetings;
    private final MeetingSeriesRepository series;
    private final MeetingAgendaSectionRepository sections;
    private final MeetingAgendaItemRepository items;
    private final MeetingParticipantRepository participants;
    private final MeetingActionRepository actions;
    private final DecisionLogRepository decisions;
    private final TaskRepository tasks;
    private final MeetingService service;

    public MeetingTransfer(MeetingRepository meetings, MeetingSeriesRepository series, MeetingAgendaSectionRepository sections,
                           MeetingAgendaItemRepository items, MeetingParticipantRepository participants,
                           MeetingActionRepository actions, DecisionLogRepository decisions, TaskRepository tasks,
                           MeetingService service) {
        this.meetings = meetings;
        this.series = series;
        this.sections = sections;
        this.items = items;
        this.participants = participants;
        this.actions = actions;
        this.decisions = decisions;
        this.tasks = tasks;
        this.service = service;
    }

    public List<Map<String, Object>> export(String projectId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (MeetingSeries s : series.findByProjectId(projectId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ref", s.getId());
            m.put("frequency", s.getFrequency());
            m.put("interval", s.getIntervalCount());
            m.put("until", s.getUntilDate() == null ? null : s.getUntilDate().toString());
            m.put("count", s.getOccurrenceCount());
            m.put("kind", "series");
            out.add(m);
        }
        for (Meeting meeting : meetings.findByProjectIdOrderByStartsAtAsc(projectId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kind", "meeting");
            m.put("seriesRef", meeting.getSeriesId());
            m.put("title", meeting.getTitle());
            m.put("startsAt", meeting.getStartsAt().toString());
            m.put("endsAt", meeting.getEndsAt().toString());
            m.put("location", meeting.getLocation());
            m.put("description", meeting.getDescription());
            m.put("status", meeting.getStatus());
            m.put("minutes", meeting.getMinutes());
            List<MeetingAgendaItem> agenda = items.findByMeetingIdOrderByPositionAsc(meeting.getId());
            m.put("sections", sections.findByMeetingIdOrderByPositionAsc(meeting.getId()).stream().map(section -> {
                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("title", section.getTitle());
                sm.put("items", agenda.stream().filter(i -> section.getId().equals(i.getSectionId()))
                        .sorted(Comparator.comparing(MeetingAgendaItem::getPosition)).map(i -> {
                            Map<String, Object> im = new LinkedHashMap<>();
                            im.put("ref", i.getId());
                            im.put("title", i.getTitle());
                            im.put("durationMinutes", i.getDurationMinutes());
                            im.put("presenter", i.getPresenter());
                            im.put("notes", i.getNotes());
                            im.put("minutes", i.getMinutes());
                            im.put("taskRef", i.getTaskId());
                            return im;
                        }).toList());
                return sm;
            }).toList());
            m.put("participants", participants.findByMeetingId(meeting.getId()).stream()
                    .map(p -> Map.of("name", Objects.requireNonNullElse(service.participantName(p), ""), "attendance", p.getAttendance())).toList());
            m.put("decisions", decisions.findByMeetingIdOrderByDecidedAtAsc(meeting.getId()).stream().map(d -> {
                Map<String, Object> dm = new LinkedHashMap<>();
                dm.put("itemRef", d.getAgendaItemId());
                dm.put("title", d.getTitle());
                dm.put("decision", d.getDecision());
                dm.put("rationale", d.getRationale());
                dm.put("decidedAt", d.getDecidedAt() == null ? null : d.getDecidedAt().toString());
                return dm;
            }).toList());
            m.put("actions", actions.findByMeetingIdOrderByCreatedAtAsc(meeting.getId()).stream()
                    .filter(a -> tasks.existsById(a.getTaskId())).map(a -> {
                        Map<String, Object> am = new LinkedHashMap<>();
                        am.put("taskRef", a.getTaskId());
                        am.put("itemRef", a.getAgendaItemId());
                        return am;
                    }).toList());
            out.add(m);
        }
        return out;
    }

    public void importInto(String projectId, String projectName, JsonNode list, Map<String, String> taskIds, List<String> warnings) {
        if (list == null || !list.isArray()) return;
        Map<String, String> seriesIds = new HashMap<>();
        for (JsonNode node : list) {
            if (!"series".equals(text(node, "kind"))) continue;
            String frequency = choice(Frequency.class, text(node, "frequency"));
            if (frequency == null) continue;
            MeetingSeries s = new MeetingSeries();
            s.setProjectId(projectId);
            s.setFrequency(frequency);
            int interval = node.path("interval").asInt(1);
            s.setIntervalCount(interval >= 1 && interval <= 12 ? interval : 1);
            s.setUntilDate(date(text(node, "until")));
            int count = node.path("count").asInt(0);
            s.setOccurrenceCount(count > 0 ? count : null);
            seriesIds.put(text(node, "ref"), series.save(s).getId());
        }
        for (JsonNode node : list) {
            if (!"meeting".equals(text(node, "kind"))) continue;
            String title = text(node, "title");
            LocalDateTime start = dateTime(text(node, "startsAt"));
            LocalDateTime end = dateTime(text(node, "endsAt"));
            if (title == null || start == null || end == null || !end.isAfter(start)) {
                warnings.add("A meeting without a title or valid times was skipped in project '" + projectName + "'");
                continue;
            }
            Meeting meeting = new Meeting();
            meeting.setProjectId(projectId);
            meeting.setSeriesId(seriesIds.get(text(node, "seriesRef")));
            meeting.setTitle(title);
            meeting.setStartsAt(start);
            meeting.setEndsAt(end);
            meeting.setLocation(text(node, "location"));
            meeting.setDescription(text(node, "description"));
            meeting.setStatus(Objects.requireNonNullElse(choice(MeetingStatus.class, text(node, "status")), MeetingStatus.PLANNED.name()));
            meeting.setMinutes(text(node, "minutes"));
            meeting = meetings.save(meeting);

            Map<String, String> itemIds = new HashMap<>();
            int sectionPosition = 0;
            for (JsonNode sn : iterable(node.get("sections"))) {
                MeetingAgendaSection section = new MeetingAgendaSection();
                section.setMeetingId(meeting.getId());
                section.setTitle(Objects.requireNonNullElse(text(sn, "title"), "—"));
                section.setPosition(sectionPosition++);
                section = sections.save(section);
                int itemPosition = 0;
                for (JsonNode in : iterable(sn.get("items"))) {
                    String itemTitle = text(in, "title");
                    if (itemTitle == null) continue;
                    MeetingAgendaItem item = new MeetingAgendaItem();
                    item.setMeetingId(meeting.getId());
                    item.setSectionId(section.getId());
                    item.setTitle(itemTitle);
                    item.setPosition(itemPosition++);
                    int minutes = in.path("durationMinutes").asInt(-1);
                    item.setDurationMinutes(minutes >= 0 && minutes <= 1440 ? minutes : null);
                    item.setPresenter(text(in, "presenter"));
                    item.setNotes(text(in, "notes"));
                    item.setMinutes(text(in, "minutes"));
                    item.setTaskId(taskIds.get(text(in, "taskRef")));
                    itemIds.put(text(in, "ref"), items.save(item).getId());
                }
            }
            for (JsonNode pn : iterable(node.get("participants"))) {
                String name = text(pn, "name");
                if (name == null) continue;
                MeetingParticipant participant = new MeetingParticipant();
                participant.setMeetingId(meeting.getId());
                participant.setName(name);
                participant.setAttendance(Objects.requireNonNullElse(choice(Attendance.class, text(pn, "attendance")), Attendance.INVITED.name()));
                participants.save(participant);
            }
            for (JsonNode dn : iterable(node.get("decisions"))) {
                String decisionTitle = text(dn, "title");
                String text = text(dn, "decision");
                if (decisionTitle == null || text == null) continue;
                DecisionLog decision = new DecisionLog();
                decision.setProjectId(projectId);
                decision.setMeetingId(meeting.getId());
                decision.setAgendaItemId(itemIds.get(text(dn, "itemRef")));
                decision.setTitle(decisionTitle);
                decision.setDecision(text);
                decision.setRationale(text(dn, "rationale"));
                decision.setDecidedAt(Objects.requireNonNullElse(instant(text(dn, "decidedAt")), decision.getDecidedAt()));
                decisions.save(decision);
            }
            for (JsonNode an : iterable(node.get("actions"))) {
                String taskId = taskIds.get(text(an, "taskRef"));
                if (taskId == null) continue;
                MeetingAction action = new MeetingAction();
                action.setMeetingId(meeting.getId());
                action.setAgendaItemId(itemIds.get(text(an, "itemRef")));
                action.setTaskId(taskId);
                actions.save(action);
            }
        }
    }

    private static Iterable<JsonNode> iterable(JsonNode node) {
        return node != null && node.isArray() ? node : List.of();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() || value.asText().isBlank() ? null : value.asText().trim();
    }

    private static <E extends Enum<E>> String choice(Class<E> type, String value) {
        if (value == null) return null;
        for (E constant : type.getEnumConstants()) if (constant.name().equalsIgnoreCase(value)) return constant.name();
        return null;
    }

    private static LocalDateTime dateTime(String value) {
        try {
            return value == null ? null : LocalDateTime.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}

package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.CreateTaskRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.MeetingVocabulary.*;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Meetings of a project: one-off or from a weekly or monthly series, with an agenda in sections, participants,
 * minutes, decisions (in the project's decision log) and actions (tasks of the project). These are work records of
 * the project, not the statutory register of an association.
 */
@Service
@Transactional
public class MeetingService {

    public static final int MAX_ACTION_TITLE = 255;
    /** The most meetings a series makes, and how far ahead it reaches. */
    static final int MAX_OCCURRENCES = 104;
    static final int MAX_YEARS_AHEAD = 2;

    private final MeetingRepository meetings;
    private final MeetingSeriesRepository series;
    private final MeetingAgendaSectionRepository sections;
    private final MeetingAgendaItemRepository items;
    private final MeetingParticipantRepository participants;
    private final MeetingActionRepository actions;
    private final DecisionLogRepository decisions;
    private final ChangeRequestRepository requests;
    private final TaskRepository taskRepository;
    private final TaskService tasks;
    private final UserRepository users;
    private final ProjectAccess access;
    private final MeetingCleanup cleanup;

    public MeetingService(MeetingRepository meetings, MeetingSeriesRepository series, MeetingAgendaSectionRepository sections,
                          MeetingAgendaItemRepository items, MeetingParticipantRepository participants,
                          MeetingActionRepository actions, DecisionLogRepository decisions, ChangeRequestRepository requests,
                          TaskRepository taskRepository, TaskService tasks, UserRepository users, ProjectAccess access,
                          MeetingCleanup cleanup) {
        this.meetings = meetings;
        this.series = series;
        this.sections = sections;
        this.items = items;
        this.participants = participants;
        this.actions = actions;
        this.decisions = decisions;
        this.requests = requests;
        this.taskRepository = taskRepository;
        this.tasks = tasks;
        this.users = users;
        this.access = access;
        this.cleanup = cleanup;
    }

    // =========== MEETINGS ===========

    public List<Meeting> list(String projectId) {
        return meetings.findByProjectIdOrderByStartsAtAsc(projectId);
    }

    public Meeting meeting(String projectId, String meetingId) {
        return access.owned(meetings.findById(meetingId), Meeting::getProjectId, projectId, "Meeting");
    }

    /** A meeting, or with {@code recurrence} the whole series: every occurrence is a meeting of its own. */
    public Meeting create(String actor, String projectId, Map<String, Object> body) {
        Meeting first = new Meeting();
        first.setProjectId(projectId);
        first.setCreatedBy(actor);
        first.setTitle(RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", 255));
        first.setStartsAt(RequestValues.dateTime(body.get("startsAt"), "startsAt"));
        first.setEndsAt(RequestValues.dateTime(body.get("endsAt"), "endsAt"));
        requireOrder(first);
        first.setLocation(RequestValues.limited(RequestValues.optionalText(body.get("location"), "location"), "location", 500));
        first.setDescription(RequestValues.limited(RequestValues.optionalText(body.get("description"), "description"), "description", 100_000));
        if (body.get("recurrence") == null) return meetings.save(first);

        if (!(body.get("recurrence") instanceof Map<?, ?> rule)) throw new BadRequestException("recurrence must be an object");
        MeetingSeries made = new MeetingSeries();
        made.setProjectId(projectId);
        made.setFrequency(RequestValues.choice(Frequency.class, rule.get("frequency")).name());
        int interval = rule.get("interval") == null ? 1 : RequestValues.integer(rule.get("interval"), "interval");
        if (interval < 1 || interval > 12) throw new BadRequestException("interval must be between 1 and 12");
        made.setIntervalCount(interval);
        LocalDate until = RequestValues.optionalDate(blankToNull(rule.get("until")));
        Integer count = rule.get("count") == null ? null : RequestValues.integer(rule.get("count"), "count");
        if ((until == null) == (count == null)) throw new BadRequestException("A series ends on a day (until) or after a number of meetings (count)");
        LocalDate firstDay = first.getStartsAt().toLocalDate();
        if (until != null && (until.isBefore(firstDay) || until.isAfter(firstDay.plusYears(MAX_YEARS_AHEAD)))) {
            throw new BadRequestException("A series ends on or after its first meeting and within " + MAX_YEARS_AHEAD + " years");
        }
        if (count != null && (count < 2 || count > MAX_OCCURRENCES)) {
            throw new BadRequestException("A series has between 2 and " + MAX_OCCURRENCES + " meetings");
        }
        boolean weekly = Frequency.WEEKLY.name().equals(made.getFrequency());
        List<LocalDateTime> starts = new ArrayList<>();
        for (int k = 0; count == null || k < count; k++) {
            // Always from the first meeting, so that a monthly series on the 31st comes back to the 31st.
            LocalDateTime start = weekly ? first.getStartsAt().plusWeeks((long) k * interval) : first.getStartsAt().plusMonths((long) k * interval);
            if (until != null && start.toLocalDate().isAfter(until)) break;
            if (starts.size() == MAX_OCCURRENCES) {
                throw new BadRequestException("A series has at most " + MAX_OCCURRENCES + " meetings: choose an earlier end");
            }
            starts.add(start);
        }
        made.setUntilDate(until);
        made.setOccurrenceCount(count);
        made = series.save(made);

        Duration length = Duration.between(first.getStartsAt(), first.getEndsAt());
        List<Meeting> occurrences = new ArrayList<>();
        for (int k = 0; k < starts.size(); k++) {
            Meeting occurrence = k == 0 ? first : copyOf(first);
            occurrence.setSeriesId(made.getId());
            occurrence.setStartsAt(starts.get(k));
            occurrence.setEndsAt(starts.get(k).plus(length));
            occurrences.add(occurrence);
        }
        meetings.saveAll(occurrences);
        return first;
    }

    /**
     * Changes a meeting. With {@link Scope#FOLLOWING}, title, place, description and a move in time also reach the later
     * meetings of its series; state and minutes always stay with this meeting.
     */
    public Meeting update(String projectId, String meetingId, Map<String, Object> body, Scope scope) {
        Meeting meeting = meeting(projectId, meetingId);
        List<Meeting> reached = scope == Scope.FOLLOWING && meeting.getSeriesId() != null ? following(meeting) : List.of(meeting);
        LocalDateTime oldStart = meeting.getStartsAt();
        LocalDateTime newStart = body.containsKey("startsAt") ? RequestValues.dateTime(body.get("startsAt"), "startsAt") : oldStart;
        LocalDateTime newEnd = body.containsKey("endsAt") ? RequestValues.dateTime(body.get("endsAt"), "endsAt") : meeting.getEndsAt();
        if (!newEnd.isAfter(newStart)) throw new BadRequestException("A meeting ends after it starts");
        Duration shift = Duration.between(oldStart, newStart);
        Duration length = Duration.between(newStart, newEnd);
        String title = body.containsKey("title") ? RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", 255) : null;
        String location = body.containsKey("location") ? RequestValues.limited(RequestValues.optionalText(body.get("location"), "location"), "location", 500) : null;
        String description = body.containsKey("description")
                ? RequestValues.limited(RequestValues.optionalText(body.get("description"), "description"), "description", 100_000) : null;
        String status = body.containsKey("status") ? RequestValues.choice(MeetingStatus.class, body.get("status")).name() : null;
        String minutes = body.containsKey("minutes") ? RequestValues.limited(RequestValues.optionalText(body.get("minutes"), "minutes"), "minutes", 1_000_000) : null;

        Instant now = Instant.now();
        for (Meeting m : reached) {
            if (title != null) m.setTitle(title);
            if (body.containsKey("location")) m.setLocation(location);
            if (body.containsKey("description")) m.setDescription(description);
            if (m == meeting) {
                m.setStartsAt(newStart);
                m.setEndsAt(newEnd);
                if (status != null) m.setStatus(status);
                if (body.containsKey("minutes")) m.setMinutes(minutes);
            } else if (!shift.isZero() || body.containsKey("endsAt")) {
                m.setStartsAt(m.getStartsAt().plus(shift));
                m.setEndsAt(m.getStartsAt().plus(length));
            }
            m.setUpdatedAt(now);
        }
        meetings.saveAll(reached);
        return meeting;
    }

    /** Deletes a meeting, or with {@link Scope#FOLLOWING} it and the later meetings of its series. */
    public void delete(String projectId, String meetingId, Scope scope) {
        Meeting meeting = meeting(projectId, meetingId);
        List<Meeting> reached = scope == Scope.FOLLOWING && meeting.getSeriesId() != null ? following(meeting) : List.of(meeting);
        reached.forEach(cleanup::remove);
        cleanup.removeSeriesIfEmpty(meeting.getSeriesId());
    }

    public MeetingSeries seriesOf(Meeting meeting) {
        return meeting.getSeriesId() == null ? null : series.findById(meeting.getSeriesId()).orElse(null);
    }

    private List<Meeting> following(Meeting meeting) {
        return meetings.findBySeriesIdOrderByStartsAtAsc(meeting.getSeriesId()).stream()
                .filter(m -> !m.getStartsAt().isBefore(meeting.getStartsAt())).toList();
    }

    private static Meeting copyOf(Meeting first) {
        Meeting copy = new Meeting();
        copy.setProjectId(first.getProjectId());
        copy.setCreatedBy(first.getCreatedBy());
        copy.setTitle(first.getTitle());
        copy.setLocation(first.getLocation());
        copy.setDescription(first.getDescription());
        return copy;
    }

    private static void requireOrder(Meeting meeting) {
        if (!meeting.getEndsAt().isAfter(meeting.getStartsAt())) throw new BadRequestException("A meeting ends after it starts");
    }

    // =========== AGENDA ===========

    public List<MeetingAgendaSection> sections(String meetingId) {
        return sections.findByMeetingIdOrderByPositionAsc(meetingId);
    }

    public List<MeetingAgendaItem> items(String meetingId) {
        return items.findByMeetingIdOrderByPositionAsc(meetingId);
    }

    public MeetingAgendaSection addSection(String projectId, String meetingId, Map<String, Object> body) {
        Meeting meeting = meeting(projectId, meetingId);
        MeetingAgendaSection section = new MeetingAgendaSection();
        section.setMeetingId(meeting.getId());
        section.setTitle(RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", 255));
        section.setPosition(sections(meeting.getId()).size());
        return sections.save(section);
    }

    public MeetingAgendaSection updateSection(String projectId, String meetingId, String sectionId, Map<String, Object> body) {
        MeetingAgendaSection section = section(projectId, meetingId, sectionId);
        if (body.containsKey("title")) section.setTitle(RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", 255));
        if (body.containsKey("position")) {
            List<MeetingAgendaSection> order = new ArrayList<>(sections(section.getMeetingId()));
            move(order, section, RequestValues.integer(body.get("position"), "position"));
            for (int i = 0; i < order.size(); i++) order.get(i).setPosition(i);
            sections.saveAll(order);
        }
        return sections.save(section);
    }

    /** A section goes with its items; decisions and actions of those items stay, without the item. */
    public void deleteSection(String projectId, String meetingId, String sectionId) {
        MeetingAgendaSection section = section(projectId, meetingId, sectionId);
        for (MeetingAgendaItem item : items.findBySectionIdOrderByPositionAsc(section.getId())) unlinkItem(item);
        items.deleteAll(items.findBySectionIdOrderByPositionAsc(section.getId()));
        sections.delete(section);
        List<MeetingAgendaSection> rest = sections(meetingId);
        for (int i = 0; i < rest.size(); i++) rest.get(i).setPosition(i);
    }

    public MeetingAgendaItem addItem(String projectId, String meetingId, Map<String, Object> body) {
        Meeting meeting = meeting(projectId, meetingId);
        MeetingAgendaSection section = section(projectId, meeting.getId(), RequestValues.text(body.get("sectionId"), "sectionId"));
        MeetingAgendaItem item = new MeetingAgendaItem();
        item.setMeetingId(meeting.getId());
        item.setSectionId(section.getId());
        item.setTitle(RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", 255));
        item.setPosition(items.findBySectionIdOrderByPositionAsc(section.getId()).size());
        applyItem(item, projectId, body);
        return items.save(item);
    }

    public MeetingAgendaItem updateItem(String projectId, String meetingId, String itemId, Map<String, Object> body) {
        MeetingAgendaItem item = item(projectId, meetingId, itemId);
        if (body.containsKey("title")) item.setTitle(RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", 255));
        applyItem(item, projectId, body);
        if (body.containsKey("sectionId") || body.containsKey("position")) {
            String from = item.getSectionId();
            String to = body.containsKey("sectionId")
                    ? section(projectId, meetingId, RequestValues.text(body.get("sectionId"), "sectionId")).getId() : from;
            List<MeetingAgendaItem> order = new ArrayList<>(items.findBySectionIdOrderByPositionAsc(to));
            order.removeIf(i -> i.getId().equals(item.getId()));
            int position = body.containsKey("position") ? RequestValues.integer(body.get("position"), "position") : order.size();
            order.add(Math.max(0, Math.min(position, order.size())), item);
            item.setSectionId(to);
            for (int i = 0; i < order.size(); i++) order.get(i).setPosition(i);
            items.saveAll(order);
            if (!from.equals(to)) {
                List<MeetingAgendaItem> left = items.findBySectionIdOrderByPositionAsc(from).stream()
                        .filter(i -> !i.getId().equals(item.getId())).toList();
                for (int i = 0; i < left.size(); i++) left.get(i).setPosition(i);
                items.saveAll(left);
            }
        }
        return items.save(item);
    }

    public void deleteItem(String projectId, String meetingId, String itemId) {
        MeetingAgendaItem item = item(projectId, meetingId, itemId);
        unlinkItem(item);
        items.delete(item);
        List<MeetingAgendaItem> rest = items.findBySectionIdOrderByPositionAsc(item.getSectionId());
        for (int i = 0; i < rest.size(); i++) rest.get(i).setPosition(i);
    }

    private void applyItem(MeetingAgendaItem item, String projectId, Map<String, Object> body) {
        if (body.containsKey("durationMinutes")) {
            Integer minutes = body.get("durationMinutes") == null || "".equals(body.get("durationMinutes"))
                    ? null : RequestValues.integer(body.get("durationMinutes"), "durationMinutes");
            if (minutes != null && (minutes < 0 || minutes > 1440)) throw new BadRequestException("durationMinutes must be between 0 and 1440");
            item.setDurationMinutes(minutes);
        }
        if (body.containsKey("presenter")) item.setPresenter(RequestValues.limited(RequestValues.optionalText(body.get("presenter"), "presenter"), "presenter", 255));
        if (body.containsKey("notes")) item.setNotes(RequestValues.limited(RequestValues.optionalText(body.get("notes"), "notes"), "notes", 100_000));
        if (body.containsKey("minutes")) item.setMinutes(RequestValues.limited(RequestValues.optionalText(body.get("minutes"), "minutes"), "minutes", 1_000_000));
        if (body.containsKey("taskId")) item.setTaskId(taskId(body.get("taskId"), projectId));
    }

    private void unlinkItem(MeetingAgendaItem item) {
        for (DecisionLog decision : decisions.findByMeetingIdOrderByDecidedAtAsc(item.getMeetingId())) {
            if (item.getId().equals(decision.getAgendaItemId())) decision.setAgendaItemId(null);
        }
        for (MeetingAction action : actions.findByMeetingIdOrderByCreatedAtAsc(item.getMeetingId())) {
            if (item.getId().equals(action.getAgendaItemId())) action.setAgendaItemId(null);
        }
    }

    private MeetingAgendaSection section(String projectId, String meetingId, String sectionId) {
        meeting(projectId, meetingId);
        return sections.findById(sectionId).filter(s -> meetingId.equals(s.getMeetingId()))
                .orElseThrow(() -> new ResourceNotFoundException("Agenda section not found in meeting"));
    }

    private MeetingAgendaItem item(String projectId, String meetingId, String itemId) {
        meeting(projectId, meetingId);
        return items.findById(itemId).filter(i -> meetingId.equals(i.getMeetingId()))
                .orElseThrow(() -> new ResourceNotFoundException("Agenda item not found in meeting"));
    }

    /** An agenda item of the meeting, or none for an empty value. */
    private String itemId(Object value, String projectId, String meetingId) {
        if (value == null || value instanceof String text && text.isBlank()) return null;
        return item(projectId, meetingId, RequestValues.text(value, "agendaItemId")).getId();
    }

    private String taskId(Object value, String projectId) {
        if (value == null || value instanceof String text && text.isBlank()) return null;
        return taskRepository.findByIdAndProjectId(RequestValues.text(value, "taskId"), projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found in project")).getId();
    }

    private static <T> void move(List<T> order, T element, int position) {
        order.remove(element);
        order.add(Math.max(0, Math.min(position, order.size())), element);
    }

    // =========== PARTICIPANTS ===========

    public List<MeetingParticipant> participants(String meetingId) {
        return participants.findByMeetingId(meetingId);
    }

    /** A person of the project, once per meeting, or a guest by name. Nobody is sent an invitation. */
    public MeetingParticipant addParticipant(String projectId, String meetingId, Map<String, Object> body) {
        Meeting meeting = meeting(projectId, meetingId);
        MeetingParticipant participant = new MeetingParticipant();
        participant.setMeetingId(meeting.getId());
        String userId = access.memberId(body.get("userId"), projectId);
        if (userId != null) {
            if (participants(meeting.getId()).stream().anyMatch(p -> userId.equals(p.getUserId()))) {
                throw new ConflictException("This person is already a participant");
            }
            participant.setUserId(userId);
            // Kept with the row, so the participant keeps a name if the person is later removed.
            participant.setName(users.findById(userId).map(MeetingService::personName).orElse(null));
        } else {
            participant.setName(RequestValues.limited(RequestValues.text(body.get("name"), "name"), "name", 255));
        }
        if (body.containsKey("attendance")) participant.setAttendance(RequestValues.choice(Attendance.class, body.get("attendance")).name());
        return participants.save(participant);
    }

    public MeetingParticipant updateParticipant(String projectId, String meetingId, String participantId, Map<String, Object> body) {
        MeetingParticipant participant = participant(projectId, meetingId, participantId);
        if (body.containsKey("attendance")) participant.setAttendance(RequestValues.choice(Attendance.class, body.get("attendance")).name());
        if (body.containsKey("name") && participant.getUserId() == null) {
            participant.setName(RequestValues.limited(RequestValues.text(body.get("name"), "name"), "name", 255));
        }
        return participants.save(participant);
    }

    public void deleteParticipant(String projectId, String meetingId, String participantId) {
        participants.delete(participant(projectId, meetingId, participantId));
    }

    /** How a participant is shown: the person's name, or the guest's. */
    public String participantName(MeetingParticipant participant) {
        if (participant.getUserId() == null) return participant.getName();
        return users.findById(participant.getUserId()).map(MeetingService::personName).orElse(participant.getName());
    }

    private MeetingParticipant participant(String projectId, String meetingId, String participantId) {
        meeting(projectId, meetingId);
        return participants.findById(participantId).filter(p -> meetingId.equals(p.getMeetingId()))
                .orElseThrow(() -> new ResourceNotFoundException("Participant not found in meeting"));
    }

    // =========== DECISIONS ===========

    public List<DecisionLog> decisions(String meetingId) {
        return decisions.findByMeetingIdOrderByDecidedAtAsc(meetingId);
    }

    /** A decision of the meeting, in the project's decision log. */
    public DecisionLog addDecision(String actor, String projectId, String meetingId, Map<String, Object> body) {
        Meeting meeting = meeting(projectId, meetingId);
        DecisionLog decision = new DecisionLog();
        decision.setProjectId(projectId);
        decision.setMeetingId(meeting.getId());
        decision.setDecidedBy(actor);
        applyDecision(decision, projectId, meetingId, body, true);
        return decisions.save(decision);
    }

    public DecisionLog updateDecision(String projectId, String meetingId, String decisionId, Map<String, Object> body) {
        DecisionLog decision = decision(projectId, meetingId, decisionId);
        applyDecision(decision, projectId, meetingId, body, false);
        return decisions.save(decision);
    }

    public void deleteDecision(String projectId, String meetingId, String decisionId) {
        decisions.delete(decision(projectId, meetingId, decisionId));
    }

    /** A decision that opened a change request belongs to Change Control too: changing it needs what Change Control needs. */
    public boolean opensChangeRequest(String projectId, String meetingId, String decisionId) {
        return decision(projectId, meetingId, decisionId).getChangeRequestId() != null;
    }

    /** The change request a decision calls for, linked to it; a decision has one at most. */
    public ChangeRequest requestChange(String actor, String projectId, String meetingId, String decisionId) {
        DecisionLog decision = decision(projectId, meetingId, decisionId);
        if (decision.getChangeRequestId() != null) throw new ConflictException("This decision already has a change request");
        ChangeRequest request = new ChangeRequest();
        request.setProjectId(projectId);
        request.setTitle(decision.getTitle());
        request.setDescription(decision.getDecision());
        request.setMotivation(decision.getRationale());
        request.setRequestedBy(actor);
        request = requests.save(request);
        decision.setChangeRequestId(request.getId());
        decisions.save(decision);
        return request;
    }

    public Optional<ChangeRequest> changeRequest(DecisionLog decision) {
        return decision.getChangeRequestId() == null ? Optional.empty() : requests.findById(decision.getChangeRequestId());
    }

    private void applyDecision(DecisionLog decision, String projectId, String meetingId, Map<String, Object> body, boolean creating) {
        if (creating || body.containsKey("title")) decision.setTitle(RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", 255));
        if (creating || body.containsKey("decision")) {
            decision.setDecision(RequestValues.limited(RequestValues.text(body.get("decision"), "decision"), "decision", 100_000));
        }
        if (body.containsKey("rationale")) decision.setRationale(RequestValues.limited(RequestValues.optionalText(body.get("rationale"), "rationale"), "rationale", 100_000));
        if (body.containsKey("agendaItemId")) decision.setAgendaItemId(itemId(body.get("agendaItemId"), projectId, meetingId));
    }

    private DecisionLog decision(String projectId, String meetingId, String decisionId) {
        meeting(projectId, meetingId);
        return decisions.findById(decisionId).filter(d -> meetingId.equals(d.getMeetingId()))
                .orElseThrow(() -> new ResourceNotFoundException("Decision not found in meeting"));
    }

    // =========== ACTIONS ===========

    public List<MeetingAction> actions(String meetingId) {
        return actions.findByMeetingIdOrderByCreatedAtAsc(meetingId);
    }

    /** A new task of the project from the meeting, with whom it is for and by when. */
    public MeetingAction addAction(String actor, String projectId, String meetingId, Map<String, Object> body) {
        Meeting meeting = meeting(projectId, meetingId);
        String agendaItemId = itemId(body.get("agendaItemId"), projectId, meetingId);
        String title = RequestValues.limited(RequestValues.text(body.get("title"), "title"), "title", MAX_ACTION_TITLE);
        String assignee = access.memberId(body.get("assigneeId"), projectId);
        LocalDate deadline = RequestValues.optionalDate(blankToNull(body.get("deadline")));
        Task task = tasks.create(actor, projectId, new CreateTaskRequest(title, null, null, null, deadline, null, null, null, null,
                assignee, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null));
        MeetingAction action = new MeetingAction();
        action.setMeetingId(meeting.getId());
        action.setAgendaItemId(agendaItemId);
        action.setTaskId(task.getId());
        return actions.save(action);
    }

    /** The link goes; the task stays in the project. */
    public void deleteAction(String projectId, String meetingId, String actionId) {
        meeting(projectId, meetingId);
        MeetingAction action = actions.findById(actionId).filter(a -> meetingId.equals(a.getMeetingId()))
                .orElseThrow(() -> new ResourceNotFoundException("Action not found in meeting"));
        actions.delete(action);
    }

    public Optional<Task> task(String taskId) {
        return taskId == null ? Optional.empty() : taskRepository.findById(taskId);
    }

    // =========== CALENDAR ===========

    /** The meetings someone may read in a span of days, across their projects. */
    public List<Meeting> calendarOf(String userId, LocalDate from, LocalDate to) {
        Set<String> projects = new HashSet<>();
        for (String projectId : access.readableProjects(userId)) {
            if (access.has(userId, projectId, "MEETING_READ")) projects.add(projectId);
        }
        if (projects.isEmpty()) return List.of();
        return meetings.findByProjectIdInAndStartsAtBetweenOrderByStartsAtAsc(projects, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    // =========== VALUES ===========

    public static String personName(User user) {
        return user.getDisplayName() != null && !user.getDisplayName().isBlank() ? user.getDisplayName() : user.getUsername();
    }

    private static Object blankToNull(Object value) {
        return value instanceof String text && text.isBlank() ? null : value;
    }
}

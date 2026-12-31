package com.lorenzodm.librepm.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.api.dto.response.LocalApiViews.*;
import com.lorenzodm.librepm.api.dto.response.SprintResponse;
import com.lorenzodm.librepm.api.dto.response.VersionResponse;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.Meeting;
import com.lorenzodm.librepm.core.entity.MeetingAction;
import com.lorenzodm.librepm.core.entity.MeetingAgendaItem;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.core.entity.WikiPage;
import com.lorenzodm.librepm.security.LocalApiFilter;
import com.lorenzodm.librepm.security.RequiresScope;
import com.lorenzodm.librepm.service.MeetingService;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.SprintService;
import com.lorenzodm.librepm.service.TimeEntryService;
import com.lorenzodm.librepm.service.VersionService;
import com.lorenzodm.librepm.service.WikiService;
import com.lorenzodm.librepm.service.localapi.LocalApiOpenApi;
import com.lorenzodm.librepm.service.localapi.LocalApiTokens.Caller;
import org.springframework.core.env.Environment;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.lang.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.lorenzodm.librepm.service.localapi.LocalApiScope.*;

/**
 * The local API for the areas of a project besides its tasks: meetings, wiki, documents, iterations and versions,
 * logged time and grant deadlines. Same rules as {@link LocalApiController}: every route acts for the profile of the
 * token, with that profile's permissions, and each area has its own scopes.
 */
@RestController
@Transactional
@RequestMapping("/api/local/v1")
public class LocalApiAreasController {

    private static final Set<String> ACTION_FIELDS = Set.of("title", "deadline", "agendaItemId");
    private static final Set<String> WIKI_FIELDS = Set.of("title", "content", "baseRevision");

    private final MeetingService meetings;
    private final WikiService wiki;
    private final KnowledgeController knowledge;
    private final SprintService iterations;
    private final VersionService versions;
    private final TimeEntryService time;
    private final GrantsController grants;
    private final ProjectAccess access;
    private final LocalApiOpenApi openApi;
    private final Environment environment;

    public LocalApiAreasController(MeetingService meetings, WikiService wiki, KnowledgeController knowledge,
                                   SprintService iterations, VersionService versions, TimeEntryService time,
                                   GrantsController grants, ProjectAccess access, LocalApiOpenApi openApi, Environment environment) {
        this.meetings = meetings;
        this.wiki = wiki;
        this.knowledge = knowledge;
        this.iterations = iterations;
        this.versions = versions;
        this.time = time;
        this.grants = grants;
        this.access = access;
        this.openApi = openApi;
        this.environment = environment;
    }

    /** The OpenAPI document of these routes; {@code /openapi.json} describes those of projects, tasks and reports. */
    @GetMapping("/openapi-areas.json")
    @RequiresScope({})
    public JsonNode areasOpenApi() {
        return openApi.areas(LocalApiSettingsController.baseUrl(environment));
    }

    // Meetings

    @GetMapping("/projects/{projectId}/meetings")
    @RequiresScope(MEETINGS_READ)
    public List<MeetingView> meetings(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        access.require(caller.userId(), projectId, "MEETING_READ");
        return meetings.list(projectId).stream()
                .filter(m -> within(m.getStartsAt().toLocalDate(), from, to))
                .map(m -> new MeetingView(m.getId(), m.getTitle(), m.getStartsAt(), m.getEndsAt(), m.getLocation(), m.getStatus()))
                .toList();
    }

    @GetMapping("/projects/{projectId}/meetings/{meetingId}")
    @RequiresScope(MEETINGS_READ)
    public MeetingDetailView meeting(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                     @PathVariable String meetingId) {
        access.require(caller.userId(), projectId, "MEETING_READ");
        Meeting m = meetings.meeting(projectId, meetingId);
        List<MeetingAgendaItem> items = meetings.items(meetingId).stream()
                .sorted(Comparator.comparing(MeetingAgendaItem::getPosition)).toList();
        return new MeetingDetailView(m.getId(), m.getTitle(), m.getStartsAt(), m.getEndsAt(), m.getLocation(), m.getStatus(),
                m.getDescription(), m.getMinutes(), meetings.participants(meetingId).size(),
                meetings.sections(meetingId).stream().map(s -> new AgendaSectionView(s.getId(), s.getTitle(),
                        items.stream().filter(i -> s.getId().equals(i.getSectionId())).map(this::agendaItem).toList())).toList(),
                meetings.decisions(meetingId).stream().map(d -> new DecisionView(d.getId(), d.getTitle(), d.getDecision(),
                        d.getRationale(), d.getDecidedAt())).toList(),
                // A task deleted in the meantime leaves nothing to show.
                meetings.actions(meetingId).stream().flatMap(a -> action(a).stream()).toList());
    }

    /** An action: a new task of the project, linked to the meeting. */
    @PostMapping("/projects/{projectId}/meetings/{meetingId}/actions")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresScope(MEETINGS_WRITE)
    public MeetingActionView addMeetingAction(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                              @PathVariable String meetingId, @RequestBody Map<String, Object> body) {
        access.require(caller.userId(), projectId, "MEETING_WRITE");
        LocalApiController.requireKnown(body, ACTION_FIELDS);
        return action(meetings.addAction(caller.userId(), projectId, meetingId, body)).orElseThrow();
    }

    // Wiki and documents

    @GetMapping("/projects/{projectId}/wiki")
    @RequiresScope(WIKI_READ)
    public List<WikiPageSummaryView> wikiPages(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId) {
        access.require(caller.userId(), projectId, "KNOWLEDGE_READ");
        return wiki.list(projectId).stream()
                .map(p -> new WikiPageSummaryView(p.getId(), p.getParentId(), p.getTitle(), p.getRevision(), p.getUpdatedAt())).toList();
    }

    @GetMapping("/projects/{projectId}/wiki/{pageId}")
    @RequiresScope(WIKI_READ)
    public WikiPageView wikiPage(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                 @PathVariable String pageId) {
        access.require(caller.userId(), projectId, "KNOWLEDGE_READ");
        return wikiView(wiki.page(projectId, pageId));
    }

    /** A new version of a page: the earlier ones stay, and whoever follows the page hears of it as from the app. */
    @PatchMapping("/projects/{projectId}/wiki/{pageId}")
    @RequiresScope(WIKI_WRITE)
    public WikiPageView updateWikiPage(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                       @PathVariable String pageId, @RequestBody Map<String, Object> body) {
        LocalApiController.requireKnown(body, WIKI_FIELDS);
        if (!body.containsKey("title") && !body.containsKey("content")) throw new BadRequestException("title or content is required");
        knowledge.updatePage(caller.userId(), projectId, pageId, body);
        return wikiView(wiki.page(projectId, pageId));
    }

    @GetMapping("/projects/{projectId}/documents")
    @RequiresScope(DOCUMENTS_READ)
    public List<DocumentView> documents(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId) {
        return knowledge.documents(caller.userId(), projectId).stream().map(d -> new DocumentView((String) d.get("id"),
                (String) d.get("title"), (String) d.get("docType"), (String) d.get("status"), (String) d.get("versionLabel"),
                parsed(d.get("dueDate"), LocalDate::parse), (String) d.get("description"), (String) d.get("fileName"),
                (String) d.get("requirement"), (Boolean) d.get("requirementMet"), parsed(d.get("updatedAt"), Instant::parse))).toList();
    }

    // Iterations and versions

    @GetMapping("/projects/{projectId}/iterations")
    @RequiresScope(ITERATIONS_READ)
    public List<IterationView> iterations(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId) {
        return iterations.list(caller.userId(), projectId).stream().map(LocalApiAreasController::iteration).toList();
    }

    @GetMapping("/projects/{projectId}/versions")
    @RequiresScope(ITERATIONS_READ)
    public List<VersionResponse> versions(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId) {
        return versions.list(caller.userId(), projectId);
    }

    // Time

    @GetMapping("/projects/{projectId}/time")
    @RequiresScope(TIME_READ)
    public LoggedTimeView loggedTime(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        access.require(caller.userId(), projectId, "PROJECT_READ");
        List<TimeEntry> entries = time.findByProjectId(projectId).stream().filter(e -> within(e.getEntryDate(), from, to)).toList();
        Map<Task, Integer> byTask = entries.stream()
                .collect(Collectors.groupingBy(TimeEntry::getTask, LinkedHashMap::new, Collectors.summingInt(TimeEntry::getDurationMinutes)));
        List<TimeEntryView> mine = entries.stream()
                .filter(e -> e.getUser() != null && caller.userId().equals(e.getUser().getId()))
                .map(e -> new TimeEntryView(e.getId(), e.getTask().getId(), e.getEntryDate(), e.getDurationMinutes(),
                        e.getActivity() == null ? null : e.getActivity().name(), e.getDescription())).toList();
        return new LoggedTimeView(byTask.values().stream().mapToInt(Integer::intValue).sum(), mine.stream().mapToInt(TimeEntryView::minutes).sum(),
                byTask.entrySet().stream().map(e -> new TaskTimeView(e.getKey().getId(), e.getKey().getTitle(), e.getValue()))
                        .sorted(Comparator.comparing(TaskTimeView::minutes).reversed().thenComparing(TaskTimeView::title)).toList(), mine);
    }

    // Grants

    @GetMapping("/projects/{projectId}/grant-deadlines")
    @RequiresScope(GRANTS_READ)
    public List<GrantDeadlineView> grantDeadlines(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId) {
        String actor = caller.userId();
        return Stream.of(
                        deadlines(GrantDeadlineKind.CALL, grants.listCalls(actor, projectId).getBody(), "title", "deadline"),
                        deadlines(GrantDeadlineKind.OBLIGATION, grants.listObligations(actor, projectId).getBody(), "title", "deadline"),
                        deadlines(GrantDeadlineKind.REPORT, grants.listReportingPeriods(actor, projectId).getBody(), "name", "dueDate"))
                .flatMap(Function.identity())
                .sorted(Comparator.comparing(GrantDeadlineView::date).thenComparing(GrantDeadlineView::title)).toList();
    }

    private static Stream<GrantDeadlineView> deadlines(GrantDeadlineKind kind, List<Map<String, Object>> rows, String title, String date) {
        return rows.stream().filter(row -> row.get(date) != null)
                .map(row -> new GrantDeadlineView(kind, (String) row.get("id"), (String) row.get(title), (LocalDate) row.get(date),
                        Objects.toString(row.get("status"), null)));
    }

    /** A closed iteration has the figures frozen at its close: its unfinished tasks went back to the backlog. */
    private static IterationView iteration(SprintResponse i) {
        Map<String, Object> closed = i.summary();
        return new IterationView(i.id(), i.name(), i.goal(), i.startDate(), i.endDate(), i.status(), i.capacityHours(),
                figure(closed, "committed", i.taskCount()), figure(closed, "completed", i.doneCount()),
                figure(closed, "committedMinutes", i.estimatedMinutes()), figure(closed, "completedMinutes", i.doneMinutes()), i.retrospective());
    }

    private static int figure(@Nullable Map<String, Object> closed, String name, int current) {
        return closed != null && closed.get(name) instanceof Integer frozen ? frozen : current;
    }

    private AgendaItemView agendaItem(MeetingAgendaItem i) {
        return new AgendaItemView(i.getId(), i.getTitle(), i.getDurationMinutes(), i.getNotes(), i.getMinutes(),
                meetings.task(i.getTaskId()).map(Task::getId).orElse(null));
    }

    private Optional<MeetingActionView> action(MeetingAction action) {
        return meetings.task(action.getTaskId()).map(task -> new MeetingActionView(action.getId(), action.getAgendaItemId(), task.getId(),
                task.getTitle(), task.getStatus() == null ? null : task.getStatus().getName(),
                task.getStatus() != null && task.getStatus().isCompleted(), task.getDeadline()));
    }

    private static WikiPageView wikiView(WikiPage p) {
        return new WikiPageView(p.getId(), p.getParentId(), p.getTitle(), p.getRevision(), p.getUpdatedAt(), p.getContent());
    }

    private static <T> T parsed(Object value, Function<String, T> parse) {
        return value == null ? null : parse.apply((String) value);
    }

    private static boolean within(LocalDate day, LocalDate from, LocalDate to) {
        return (from == null || !day.isBefore(from)) && (to == null || !day.isAfter(to));
    }
}

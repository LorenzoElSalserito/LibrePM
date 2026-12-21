package com.lorenzodm.librepm.service.suite;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Deliverable;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.reference.ReferenceNumberListener;
import com.lorenzodm.librepm.repository.DeliverableRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;

/**
 * What the other app of the suite reads of LibrePM: references (type, id, register code, visible name, state, link)
 * to the projects, tasks, milestones and deliverables the profile that paired can read. Nothing else travels: no
 * description, no person, no amount.
 */
@Service
@Transactional(readOnly = true)
public class SuiteRefs {

    public static final String APP = "librepm";
    public static final List<String> TYPES = List.of("project", "task", "milestone", "deliverable");
    static final int EXPORT_LIMIT = 200;
    static final int SEARCH_LIMIT = 20;
    static final int AGENDA_DAYS = 400;
    private static final Pattern TYPE = Pattern.compile("^[a-z0-9_.]{1,64}$");

    /** One reference, with the instant it last changed (used by the export order). */
    public record Ref(String type, String id, String code, String label, String state, Instant updatedAt) {
        public Map<String, Object> asRef() {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("schema", 1);
            out.put("app", APP);
            out.put("type", type);
            out.put("id", id);
            out.put("code", code);
            out.put("label", label);
            out.put("state", state);
            out.put("url", "librepm://open/" + type + "/" + id);
            return out;
        }

        Map<String, Object> asExportItem() {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("type", type);
            out.put("id", id);
            out.put("code", code);
            out.put("label", label);
            out.put("state", state);
            out.put("updated_at", updatedAt.toString());
            return out;
        }
    }

    private static final Comparator<Ref> ORDER = Comparator.comparing(Ref::updatedAt)
            .thenComparing(Ref::type).thenComparing(Ref::id);

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final DeliverableRepository deliverables;
    private final ProjectAccess access;

    public SuiteRefs(ProjectRepository projects, TaskRepository tasks, DeliverableRepository deliverables, ProjectAccess access) {
        this.projects = projects;
        this.tasks = tasks;
        this.deliverables = deliverables;
        this.access = access;
    }

    public Map<String, Object> ref(String owner, String type, String id) {
        return all(owner, List.of(type)).stream().filter(r -> r.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No such reference")).asRef();
    }

    /** The project's reference by id, if the project exists. */
    public Optional<Ref> projectRef(String projectId) {
        return projects.findById(projectId).map(this::projectRef);
    }

    public Ref projectRef(Project project) {
        return new Ref("project", project.getId(), ReferenceNumberListener.projectCode(project.getReferenceYear(), project.getReferenceNumber()),
                project.getName(), project.isArchived() ? "archived" : "active", stamp(project.getUpdatedAt()));
    }

    /** The deliverable's reference by id, if it exists. */
    public Optional<Ref> deliverableRef(String deliverableId) {
        return deliverables.findById(deliverableId).map(this::deliverableRef);
    }

    /** The task's reference by id, if it exists. */
    public Optional<Ref> taskRef(String taskId) {
        return tasks.findById(taskId).map(task -> taskRef(task.getProject(), task));
    }

    public Ref deliverableRef(Deliverable deliverable) {
        return new Ref("deliverable", deliverable.getId(), null, deliverable.getName(),
                deliverable.getCompletedAt() != null ? "completed" : "open", stamp(deliverable.getUpdatedAt()));
    }

    public List<Map<String, Object>> search(String owner, String q, String types) {
        String needle = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) throw new BadRequestException("q is required");
        return all(owner, types(types)).stream()
                .filter(r -> contains(r.label(), needle) || contains(r.code(), needle))
                .sorted(Comparator.comparing(Ref::label, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .limit(SEARCH_LIMIT).map(Ref::asRef).toList();
    }

    /** One page of references ordered by (updated_at, type, id), after the opaque cursor of the previous page. */
    public Map<String, Object> export(String owner, String types, Integer limit, String cursor, String updatedSince) {
        int size = limit == null ? EXPORT_LIMIT : limit;
        if (size < 1 || size > EXPORT_LIMIT) throw new BadRequestException("limit is between 1 and " + EXPORT_LIMIT);
        Instant since = updatedSince == null || updatedSince.isBlank() ? null : instant(updatedSince);
        Ref after = cursor == null || cursor.isBlank() ? null : decode(cursor);
        List<Ref> page = all(owner, types(types)).stream()
                .filter(r -> since == null || !r.updatedAt().isBefore(since))
                .filter(r -> after == null || ORDER.compare(r, after) > 0)
                .sorted(ORDER).limit(size + 1L).toList();
        boolean more = page.size() > size;
        List<Ref> items = more ? page.subList(0, size) : page;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("items", items.stream().map(Ref::asExportItem).toList());
        out.put("next_cursor", more ? encode(items.get(items.size() - 1)) : null);
        return out;
    }

    /** Milestones, task deadlines and deliverable due dates between two days (at most 400 days apart). */
    public Map<String, Object> agenda(String owner, String from, String to) {
        LocalDate start = date(from), end = date(to);
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) > AGENDA_DAYS) {
            throw new BadRequestException("from is before to, at most " + AGENDA_DAYS + " days apart");
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (Project project : readable(owner)) {
            for (Task task : tasks.findByProjectId(project.getId())) {
                if (task.isArchived()) continue;
                boolean milestone = task.getType() == Task.Type.MILESTONE;
                LocalDate day = task.getDeadline() != null ? task.getDeadline()
                        : milestone && task.getPlannedFinish() != null ? task.getPlannedFinish().toLocalDate() : null;
                if (day == null || day.isBefore(start) || day.isAfter(end)) continue;
                items.add(agendaItem(taskRef(project, task).asRef(), day, milestone ? "milestone" : "deadline"));
            }
            for (Deliverable deliverable : deliverables.findByProjectId(project.getId())) {
                LocalDate day = deliverable.getDueDate();
                if (day == null || day.isBefore(start) || day.isAfter(end)) continue;
                items.add(agendaItem(deliverableRef(deliverable).asRef(), day, "deliverable"));
            }
        }
        items.sort(Comparator.comparing(i -> (String) i.get("date")));
        return Map.of("items", items);
    }

    private static Map<String, Object> agendaItem(Map<String, Object> ref, LocalDate day, String kind) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("ref", ref);
        item.put("date", day.toString());
        item.put("kind", kind);
        return item;
    }

    private List<Ref> all(String owner, List<String> types) {
        List<Ref> out = new ArrayList<>();
        for (Project project : readable(owner)) {
            if (types.contains("project")) out.add(projectRef(project));
            if (types.contains("task") || types.contains("milestone")) {
                for (Task task : tasks.findByProjectId(project.getId())) {
                    Ref ref = taskRef(project, task);
                    if (types.contains(ref.type())) out.add(ref);
                }
            }
            if (types.contains("deliverable")) {
                for (Deliverable deliverable : deliverables.findByProjectId(project.getId())) out.add(deliverableRef(deliverable));
            }
        }
        return out;
    }

    private Ref taskRef(Project project, Task task) {
        String code = ReferenceNumberListener.taskCode(project, task);
        String state = task.isArchived() ? "archived" : task.getStatus() != null && task.getStatus().isCompleted() ? "done" : "open";
        return new Ref(task.getType() == Task.Type.MILESTONE ? "milestone" : "task", task.getId(), code, task.getTitle(), state,
                stamp(task.getUpdatedAt()));
    }

    private List<Project> readable(String owner) {
        return projects.findAllById(access.readableProjects(owner)).stream()
                .sorted(Comparator.comparing(Project::getId)).toList();
    }

    /** The requested types, or all of them; a malformed name is refused, an unknown one simply matches nothing. */
    static List<String> types(String types) {
        if (types == null || types.isBlank()) return TYPES;
        List<String> out = new ArrayList<>();
        for (String type : types.split(",")) {
            String t = type.strip();
            if (!TYPE.matcher(t).matches()) throw new BadRequestException("Unsupported type name");
            out.add(t);
        }
        return out;
    }

    static String encode(Ref ref) {
        String raw = ref.updatedAt() + "|" + ref.type() + "|" + ref.id();
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    static Ref decode(String cursor) {
        try {
            String[] parts = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8).split("\\|", 3);
            if (parts.length != 3) throw new BadRequestException("Unreadable cursor");
            return new Ref(parts[1], parts[2], null, null, null, Instant.parse(parts[0]));
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new BadRequestException("Unreadable cursor");
        }
    }

    private static Instant instant(String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("updated_since is an ISO-8601 instant");
        }
    }

    private static LocalDate date(String value) {
        try {
            return LocalDate.parse(value == null ? "" : value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("from and to are ISO dates");
        }
    }

    private static Instant stamp(Instant updatedAt) {
        return updatedAt == null ? Instant.EPOCH : updatedAt.truncatedTo(ChronoUnit.MILLIS);
    }

    private static boolean contains(String text, String needle) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(needle);
    }
}

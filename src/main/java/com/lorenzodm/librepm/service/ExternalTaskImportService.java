package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.dto.request.CreateTaskRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.ImportExportJob;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.metamodel.generated.TaskSchema;
import com.lorenzodm.librepm.repository.ImportExportJobRepository;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TaskPriorityRepository;
import com.lorenzodm.librepm.repository.TaskStatusRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Work packages exported from OpenProject and issues exported from Jira (CSV or XLSX), turned into tasks of a project.
 * {@link #preview} is the dry run: it maps every row and reports what would be created, skipped or adjusted, writing
 * nothing. {@link #importFile} creates the tasks through the task service (reference numbers, permissions, history),
 * parents before children, all or none. Types, statuses and priorities are matched by name with a fallback; an
 * assignee is kept only when the name is a member of the project; nothing is truncated without a warning.
 */
@Service
public class ExternalTaskImportService {

    public enum Source { OPENPROJECT, JIRA }

    static final int MAX_ROWS = 5000;

    /** A row as it will become a task; {@code warnings} explain every adjustment, {@code skipped} a row left out. */
    public record Item(int row, String sourceId, String title, String type, String status, String priority, String parent,
                       LocalDate start, LocalDate finish, Double estimateHours, String assignee, String assigneeId,
                       String description, List<String> warnings, boolean skipped, String taskId) { }

    public record Report(String source, List<Item> rows, int create, int skip, int warnings, int imported, String jobId) { }

    private static final Map<String, String> STATUS = new HashMap<>();
    private static final Map<String, String> PRIORITY = new HashMap<>();
    private static final Map<String, String> TYPE = new HashMap<>();

    static {
        names(STATUS, "TODO", "new", "open", "to do", "todo", "backlog", "selected for development", "scheduled", "nuovo", "aperto", "da fare", "pianificato");
        names(STATUS, "IN_PROGRESS", "in progress", "in corso", "in lavorazione", "in development", "in sviluppo", "confirmed", "confermato");
        names(STATUS, "REVIEW", "in review", "review", "in testing", "testing", "to be tested", "tested", "in revisione", "in verifica", "da verificare");
        names(STATUS, "DONE", "done", "closed", "resolved", "fatto", "chiuso", "completato", "risolto", "completed");
        names(STATUS, "BLOCKED", "on hold", "blocked", "bloccato", "in attesa", "sospeso");
        names(STATUS, "CANCELLED", "rejected", "cancelled", "canceled", "won't do", "won't fix", "respinto", "annullato", "rifiutato");
        names(PRIORITY, "LOW", "low", "lowest", "minor", "trivial", "bassa", "minore");
        names(PRIORITY, "MEDIUM", "normal", "medium", "normale", "media");
        names(PRIORITY, "HIGH", "high", "major", "alta", "importante");
        names(PRIORITY, "CRITICAL", "immediate", "urgent", "highest", "critical", "blocker", "urgente", "immediata", "critica");
        names(TYPE, "TASK", "task", "sub-task", "subtask", "attività", "compito", "sotto-attività");
        names(TYPE, "MILESTONE", "milestone", "traguardo", "pietra miliare");
        names(TYPE, "SUMMARY_TASK", "phase", "summary task", "epic", "fase", "epica");
        names(TYPE, "BUG", "bug", "defect", "difetto", "errore");
        names(TYPE, "FEATURE", "feature", "user story", "story", "new feature", "improvement", "funzionalità", "storia utente", "miglioramento");
    }

    private static void names(Map<String, String> map, String value, String... names) {
        for (String name : names) map.put(name, value);
    }

    /** The columns each export uses, English first, then the Italian of an interface in Italian. */
    private static final Map<Source, Map<String, List<String>>> COLUMNS = Map.of(
            Source.OPENPROJECT, columns(
                    "id", List.of("id"),
                    "title", List.of("subject", "oggetto", "titolo"),
                    "type", List.of("type", "tipo"),
                    "status", List.of("status", "stato"),
                    "priority", List.of("priority", "priorità"),
                    "parent", List.of("parent", "genitore", "padre"),
                    "start", List.of("start date", "data di inizio", "data inizio"),
                    "finish", List.of("finish date", "due date", "data di fine", "data fine", "scadenza"),
                    "estimate", List.of("work", "estimated time", "tempo stimato", "lavoro"),
                    "assignee", List.of("assignee", "assegnatario", "assegnato a"),
                    "description", List.of("description", "descrizione")),
            Source.JIRA, columns(
                    "id", List.of("issue key", "chiave del ticket", "chiave"),
                    "internalId", List.of("issue id", "id del ticket"),
                    "title", List.of("summary", "riepilogo"),
                    "type", List.of("issue type", "tipo di ticket"),
                    "status", List.of("status", "stato"),
                    "priority", List.of("priority", "priorità"),
                    "parent", List.of("parent", "parent id", "parent key", "genitore"),
                    "start", List.of("start date", "data di inizio"),
                    "finish", List.of("due date", "due", "data di scadenza", "scadenza"),
                    "estimate", List.of("original estimate", "stima originale"),
                    "assignee", List.of("assignee", "assegnatario"),
                    "description", List.of("description", "descrizione")));

    @SuppressWarnings("unchecked")
    private static Map<String, List<String>> columns(Object... pairs) {
        Map<String, List<String>> out = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put((String) pairs[i], (List<String>) pairs[i + 1]);
        return Map.copyOf(out);
    }

    private static final Pattern PARENT_ID = Pattern.compile("#\\s*(\\d+)|^\\s*([A-Z][A-Z0-9_]*-\\d+|\\d+)\\s*$");
    private static final Pattern DURATION = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*([wdhm]?)", Pattern.CASE_INSENSITIVE);
    private static final List<DateTimeFormatter> DATES = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/uuuu"),
            DateTimeFormatter.ofPattern("d.M.uuuu"),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d/MMM/uu").toFormatter(Locale.ENGLISH));

    static final int MIN_YEAR = 1900;
    static final int MAX_YEAR = 2200;

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final TaskStatusRepository statuses;
    private final TaskPriorityRepository priorities;
    private final TaskService tasks;
    private final ImportExportJobRepository jobs;
    private final IdempotentOperationService idempotency;
    private final PermissionChecker permissions;
    private final AuditService audit;
    private final ObjectMapper json;
    private final PlanningEngine planning;

    public ExternalTaskImportService(ProjectRepository projects, ProjectMemberRepository members, TaskStatusRepository statuses,
                                     TaskPriorityRepository priorities, TaskService tasks, ImportExportJobRepository jobs,
                                     IdempotentOperationService idempotency, PermissionChecker permissions, AuditService audit,
                                     ObjectMapper json, PlanningEngine planning) {
        this.planning = planning;
        this.projects = projects;
        this.members = members;
        this.statuses = statuses;
        this.priorities = priorities;
        this.tasks = tasks;
        this.jobs = jobs;
        this.idempotency = idempotency;
        this.permissions = permissions;
        this.audit = audit;
        this.json = json;
    }

    /** The dry run: what the file would become, row by row; nothing is written. */
    @Transactional(readOnly = true)
    public Report preview(String actorId, String projectId, String fileName, byte[] data) {
        permissions.requirePermission(actorId, projectId, "TASK_WRITE");
        Mapping mapping = map(projectId, fileName, data);
        return report(mapping.source(), mapping.items(), 0, null);
    }

    /** Creates the tasks of the file, all or none; the same key returns the first result instead of importing twice. */
    @Transactional
    public Report importFile(String actorId, String projectId, String fileName, byte[] data, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new BadRequestException("Idempotency-Key obbligatoria");
        permissions.requirePermission(actorId, projectId, "TASK_WRITE");
        ImportExportJob job = idempotency.execute(actorId, "EXTERNAL_TASK_IMPORT", projectId, idempotencyKey,
                IdempotentOperationService.digest(data), () -> create(actorId, projectId, fileName, data),
                id -> jobs.findById(id).orElseThrow(), ImportExportJob::getId);
        try {
            return json.readValue(job.getResultPayload(), Report.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private ImportExportJob create(String actorId, String projectId, String fileName, byte[] data) {
        Mapping mapping = map(projectId, fileName, data);
        Map<String, String> created = new HashMap<>();
        List<Item> done = new ArrayList<>();
        Map<String, String> statusIds = new HashMap<>();
        statuses.findAll().forEach(st -> statusIds.putIfAbsent(st.getName().toLowerCase(Locale.ROOT), st.getId()));
        Map<String, String> priorityIds = new HashMap<>();
        priorities.findAll().forEach(pr -> priorityIds.putIfAbsent(pr.getName().toLowerCase(Locale.ROOT), pr.getId()));
        // One plan for the whole file, not one per task: a large export otherwise grows with the square of its rows.
        planning.recalculatingOnceAfter(projectId, () -> {
            for (Item item : parentsFirst(mapping.items())) {
                if (item.skipped()) {
                    done.add(item);
                    continue;
                }
                String parentId = item.parent() == null ? null : created.get(item.parent());
                // The dry run promised this parent: a task never lands elsewhere without saying so.
                if (item.parent() != null && parentId == null) {
                    throw new IllegalStateException("Parent " + item.parent() + " of row " + item.row() + " was not created first");
                }
                String statusId = statusIds.get(item.status().toLowerCase(Locale.ROOT));
                String priorityId = item.priority() == null ? null : priorityIds.get(item.priority().toLowerCase(Locale.ROOT));
                boolean planned = item.start() != null;
                String taskId = tasks.create(actorId, projectId, new CreateTaskRequest(
                        item.title(), item.description(), statusId, priorityId, item.finish(), null, null, null, null, item.assigneeId(),
                        null, null, null, null, null, null, null, null, null,
                        item.type(), planned ? item.start().atStartOfDay() : null, planned ? item.finish().atStartOfDay() : null,
                        parentId, null, null, null, null, null, null, null, null,
                        item.estimateHours(), null, planned ? "MANUAL" : null, null, null, null)).getId();
                if (item.sourceId() != null) created.put(item.sourceId(), taskId);
                done.add(withTask(item, taskId));
            }
            return null;
        });
        done.sort(Comparator.comparingInt(Item::row));
        ImportExportJob job = new ImportExportJob();
        job.setUserId(actorId);
        job.setProjectId(projectId);
        job.setJobType(ImportExportJob.JobType.IMPORT_EXTERNAL_TASKS);
        job.setStatus(ImportExportJob.JobStatus.COMPLETED);
        int imported = (int) done.stream().filter(i -> i.taskId() != null).count();
        job.setRecordCount(imported);
        job.setCompletedAt(Instant.now());
        job = jobs.save(job);
        try {
            job.setResultPayload(json.writeValueAsString(report(mapping.source(), done, imported, job.getId())));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        audit.log("Project", projectId, AuditEvent.Action.IMPORTED, actorId,
                "{\"source\":\"" + mapping.source() + "\",\"tasks\":" + imported + ",\"job\":\"" + job.getId() + "\"}");
        return jobs.save(job);
    }

    private record Mapping(Source source, List<Item> items) { }

    private Mapping map(String projectId, String fileName, byte[] data) {
        Project project = projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Progetto non trovato"));
        List<TableReader.Sheet> sheets = TableReader.read(fileName, data);
        if (sheets.isEmpty() || sheets.get(0).rows().isEmpty()) throw new BadRequestException("EXTERNAL_IMPORT_UNKNOWN");
        List<List<String>> table = sheets.get(0).rows();
        List<String> header = table.get(0).stream().map(h -> h.strip().toLowerCase(Locale.ROOT)).toList();
        Source source = header.contains("summary") || header.contains("issue key") || header.contains("riepilogo") ? Source.JIRA
                : header.contains("subject") || header.contains("oggetto") ? Source.OPENPROJECT : null;
        if (source == null) throw new BadRequestException("EXTERNAL_IMPORT_UNKNOWN");
        if (table.size() - 1 > MAX_ROWS) throw new BadRequestException("EXTERNAL_IMPORT_TOO_MANY");
        Map<String, Integer> at = new HashMap<>();
        COLUMNS.get(source).forEach((field, names) -> names.stream().map(header::indexOf).filter(i -> i >= 0).findFirst()
                .ifPresent(i -> at.put(field, i)));
        // Who may be assigned and which types the project allows are checked here, as task creation will check them:
        // what the dry run promises is what the import does.
        Map<String, String> people = new HashMap<>();
        Set<String> unreadable = new HashSet<>();
        people(project, people, unreadable);
        List<String> enabledTypes = WorkflowService.enabledTypes(project);

        // Jira children may name their parent by its internal number: the key is what the rows are known by.
        Map<String, String> keyOf = new HashMap<>();
        for (List<String> cells : table.subList(1, table.size())) {
            String key = cell(cells, at.get("id"));
            String internal = cell(cells, at.get("internalId"));
            if (!key.isEmpty() && !internal.isEmpty()) keyOf.put(internal, key);
        }
        List<Item> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int r = 1; r < table.size(); r++) {
            List<String> cells = table.get(r);
            if (cells.stream().allMatch(String::isBlank)) continue;
            List<String> warnings = new ArrayList<>();
            String id = cell(cells, at.get("id"));
            String title = cell(cells, at.get("title"));
            boolean skipped = false;
            // A title of control characters only is as blank as an empty one for the task's own rule (@NotBlank).
            if (title.trim().isEmpty()) {
                warnings.add("TITLE_REQUIRED");
                skipped = true;
            } else if (!id.isEmpty() && !seen.add(id)) {
                warnings.add("DUPLICATE_ID");
                skipped = true;
            }
            if (title.length() > TaskSchema.TITLE_MAX_LENGTH) {
                title = cut(title, TaskSchema.TITLE_MAX_LENGTH);
                warnings.add("TITLE_TRUNCATED");
            }
            String description = cell(cells, at.get("description"));
            if (description.length() > TaskSchema.DESCRIPTION_MAX_LENGTH) {
                description = cut(description, TaskSchema.DESCRIPTION_MAX_LENGTH);
                warnings.add("DESCRIPTION_TRUNCATED");
            }
            String type = lookup(TYPE, cell(cells, at.get("type")), "TASK", "TYPE_UNKNOWN", warnings);
            if (!List.of("TASK", "SUMMARY_TASK").contains(type) && !enabledTypes.isEmpty() && !enabledTypes.contains(type)) {
                warnings.add("TYPE_DISABLED");
                type = "TASK";
            }
            String status = lookup(STATUS, cell(cells, at.get("status")), "TODO", "STATUS_UNKNOWN", warnings);
            String priority = lookup(PRIORITY, cell(cells, at.get("priority")), null, "PRIORITY_UNKNOWN", warnings);
            String parent = parentId(cell(cells, at.get("parent")));
            if (parent != null) parent = keyOf.getOrDefault(parent, parent);
            LocalDate start = date(cell(cells, at.get("start")), warnings);
            LocalDate finish = date(cell(cells, at.get("finish")), warnings);
            // A task is planned only from a start and a finish in order; otherwise the finish alone is its deadline and
            // the start is left out here too, so the preview shows what is saved.
            if (start != null && finish == null) {
                warnings.add("START_WITHOUT_FINISH");
                start = null;
            } else if (start != null && finish.isBefore(start)) {
                warnings.add("DATES_REVERSED");
                start = null;
            }
            Double hours = hours(cell(cells, at.get("estimate")), source, warnings);
            String assignee = cell(cells, at.get("assignee"));
            String assigneeId = assignee.isEmpty() ? null : people.get(assignee.toLowerCase(Locale.ROOT));
            if (!assignee.isEmpty() && assigneeId == null) {
                warnings.add(unreadable.contains(assignee.toLowerCase(Locale.ROOT)) ? "ASSIGNEE_NO_ACCESS" : "ASSIGNEE_UNKNOWN");
            }
            items.add(new Item(r + 1, id.isEmpty() ? null : id, title, type, status, priority, parent, start, finish, hours,
                    assignee.isEmpty() ? null : assignee, assigneeId, description.isEmpty() ? null : description, warnings, skipped, null));
        }
        // A parent that is not in the file, or not imported, leaves its children at the top level.
        Set<String> importable = new HashSet<>();
        items.stream().filter(i -> !i.skipped() && i.sourceId() != null).forEach(i -> importable.add(i.sourceId()));
        List<Item> checked = new ArrayList<>();
        for (Item item : items) {
            if (item.parent() != null && (!importable.contains(item.parent()) || item.parent().equals(item.sourceId()))) {
                List<String> warnings = new ArrayList<>(item.warnings());
                warnings.add("PARENT_MISSING");
                item = new Item(item.row(), item.sourceId(), item.title(), item.type(), item.status(), item.priority(), null,
                        item.start(), item.finish(), item.estimateHours(), item.assignee(), item.assigneeId(), item.description(),
                        warnings, item.skipped(), null);
            }
            checked.add(item);
        }
        return new Mapping(source, breakCycles(checked));
    }

    /**
     * Members who may be given tasks (they read the project), by username and by display name; the names of members
     * who may not go to {@code unreadable}.
     */
    private void people(Project project, Map<String, String> people, Set<String> unreadable) {
        for (ProjectMember member : members.findByProjectId(project.getId())) {
            User user = member.getUser();
            boolean reads = permissions.hasPermission(user.getId(), project.getId(), "PROJECT_READ");
            String username = user.getUsername().toLowerCase(Locale.ROOT);
            String displayName = user.getDisplayName() == null ? null : user.getDisplayName().strip().toLowerCase(Locale.ROOT);
            if (reads) {
                // A username always names its own profile; a display name names the first member who has it.
                if (displayName != null) people.putIfAbsent(displayName, user.getId());
                people.put(username, user.getId());
            } else {
                unreadable.add(username);
                if (displayName != null) unreadable.add(displayName);
            }
        }
    }

    /**
     * The rows that will be created, by their id in the file. A row left out (a duplicate id, no title) is never the
     * parent of anything: the first row with an id is.
     */
    private static Map<String, Item> importable(List<Item> items) {
        Map<String, Item> byId = new HashMap<>();
        items.forEach(i -> { if (!i.skipped() && i.sourceId() != null) byId.putIfAbsent(i.sourceId(), i); });
        return byId;
    }

    /** Parents before their children, in file order otherwise. */
    private static List<Item> parentsFirst(List<Item> items) {
        Map<String, Item> byId = importable(items);
        List<Item> ordered = new ArrayList<>();
        Set<Item> placed = new HashSet<>();
        for (Item item : items) place(item, byId, placed, ordered);
        return ordered;
    }

    private static void place(Item item, Map<String, Item> byId, Set<Item> placed, List<Item> ordered) {
        if (placed.contains(item)) return;
        placed.add(item);
        if (item.parent() != null && byId.containsKey(item.parent())) place(byId.get(item.parent()), byId, placed, ordered);
        ordered.add(item);
    }

    /**
     * A chain of parents that comes back to a row is cut at that row, the first of the loop in the file, so the
     * others of the loop keep their parent; a row that only leads into a loop keeps its parent too.
     */
    private static List<Item> breakCycles(List<Item> items) {
        Map<String, Item> byId = importable(items);
        List<Item> out = new ArrayList<>();
        for (Item item : items) {
            // A row left out is never created: it neither closes a loop nor stands for the row with its id.
            if (item.skipped()) {
                out.add(item);
                continue;
            }
            Set<String> chain = new HashSet<>();
            String at = item.parent();
            boolean cycle = false;
            while (at != null && byId.containsKey(at)) {
                if (at.equals(item.sourceId())) {
                    cycle = true;
                    break;
                }
                if (!chain.add(at)) break;
                at = byId.get(at).parent();
            }
            if (cycle) {
                List<String> warnings = new ArrayList<>(item.warnings());
                warnings.add("PARENT_CYCLE");
                item = new Item(item.row(), item.sourceId(), item.title(), item.type(), item.status(), item.priority(), null,
                        item.start(), item.finish(), item.estimateHours(), item.assignee(), item.assigneeId(), item.description(),
                        warnings, item.skipped(), null);
                byId.put(item.sourceId(), item);
            }
            out.add(item);
        }
        return out;
    }

    private static Item withTask(Item i, String taskId) {
        return new Item(i.row(), i.sourceId(), i.title(), i.type(), i.status(), i.priority(), i.parent(), i.start(), i.finish(),
                i.estimateHours(), i.assignee(), i.assigneeId(), i.description(), i.warnings(), false, taskId);
    }

    private static Report report(Source source, List<Item> items, int imported, String jobId) {
        int skip = (int) items.stream().filter(Item::skipped).count();
        int warnings = (int) items.stream().filter(i -> !i.warnings().isEmpty()).count();
        return new Report(source.name(), items, items.size() - skip, skip, warnings, imported, jobId);
    }

    private static String lookup(Map<String, String> names, String value, String fallback, String warning, List<String> warnings) {
        if (value.isEmpty()) return fallback;
        String found = names.get(value.toLowerCase(Locale.ROOT));
        if (found != null) return found;
        warnings.add(warning);
        return fallback;
    }

    private static String parentId(String value) {
        if (value.isEmpty()) return null;
        Matcher m = PARENT_ID.matcher(value);
        if (!m.find()) return null;
        return m.group(1) != null ? m.group(1) : m.group(2);
    }

    /** The first {@code max} characters, never ending on half of a character written as a surrogate pair. */
    private static String cut(String text, int max) {
        int end = Character.isHighSurrogate(text.charAt(max - 1)) ? max - 1 : max;
        return text.substring(0, end);
    }

    /** ISO, day/month/year, day.month.year, or Jira's «16/Dec/26 9:00 AM»; the time of day is not kept. */
    private static LocalDate date(String value, List<String> warnings) {
        if (value.isEmpty()) return null;
        String day = value.strip().split("[ T]", 2)[0];
        for (DateTimeFormatter format : DATES) {
            try {
                LocalDate parsed = LocalDate.parse(day, format);
                // A year no plan uses (and no database column holds) is a mistake in the file, not a date.
                if (parsed.getYear() >= MIN_YEAR && parsed.getYear() <= MAX_YEAR) return parsed;
                break;
            } catch (DateTimeParseException ignored) {
                // next format
            }
        }
        if (!warnings.contains("DATE_INVALID")) warnings.add("DATE_INVALID"); // one warning when both dates are wrong
        return null;
    }

    /** OpenProject: hours («8», «8.5 h», «1d 4h», ISO «PT8H»); Jira: seconds. A working day is 8 hours, a week 5 days. */
    private static Double hours(String value, Source source, List<String> warnings) {
        if (value.isEmpty()) return null;
        String text = value.strip().toUpperCase(Locale.ROOT);
        try {
            if (source == Source.JIRA && text.matches("\\d+")) return round(Long.parseLong(text) / 3600.0);
            if (text.startsWith("P")) return round(java.time.Duration.parse(text).toMinutes() / 60.0);
            double total = 0;
            Matcher m = DURATION.matcher(text);
            int matched = 0;
            while (m.find()) {
                double n = Double.parseDouble(m.group(1).replace(',', '.'));
                total += switch (m.group(2).toLowerCase(Locale.ROOT)) {
                    case "w" -> n * 40;
                    case "d" -> n * 8;
                    case "m" -> n / 60;
                    default -> n;
                };
                matched++;
            }
            if (matched > 0 && text.replaceAll("[\\d.,\\sWDHM]", "").isEmpty()) return round(total);
        } catch (RuntimeException ignored) {
            // reported below
        }
        warnings.add("ESTIMATE_INVALID");
        return null;
    }

    private static double round(double hours) {
        return Math.round(hours * 100) / 100.0;
    }

    private static String cell(List<String> cells, Integer index) {
        return index == null || index >= cells.size() ? "" : cells.get(index).strip();
    }
}

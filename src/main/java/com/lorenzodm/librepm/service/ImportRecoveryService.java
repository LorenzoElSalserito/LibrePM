package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.api.dto.request.CreateTagRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.ImportRecoveryCase;
import com.lorenzodm.librepm.core.entity.ImportRecoveryCase.Status;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.Tag;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.metamodel.generated.TaskSchema;
import com.lorenzodm.librepm.repository.ImportRecoveryCaseRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TagRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Guided recovery after a workspace import, only as a fallback: what was saved is read back and compared with the file,
 * and every difference (a text shortened, a tag that could not be applied) becomes an open case kept with the value of
 * the file. The person corrects one case at a time; the correction is applied only if the saved value is still the one
 * shown, then checked again: the case is RESOLVED only when the check passes. Leaving a case for later keeps it open.
 */
@Service
@Transactional
public class ImportRecoveryService {

    /** The fields compared, with the longest value each accepts. */
    private static final Map<String, Integer> LIMITS = Map.of(
            "PROJECT.name", 200, "PROJECT.description", 5000,
            "TASK.title", TaskSchema.TITLE_MAX_LENGTH, "TASK.description", TaskSchema.DESCRIPTION_MAX_LENGTH,
            "TASK.notes", TaskSchema.NOTES_MAX_LENGTH, "TASK.tag", 50);
    private static final Set<String> REQUIRED = Set.of("PROJECT.name", "TASK.title", "TASK.tag");

    public record CaseView(String id, String batchId, String projectId, String projectName, String entityType, String entityId,
                           String entityName, String field, String expected, String actual, int limit, String status,
                           String resolution, Instant createdAt) { }

    private final ImportRecoveryCaseRepository cases;
    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final TagRepository tags;
    private final TagService tagService;
    private final PermissionChecker permissions;
    private final TaskActivityService activity;
    private final AuditService audit;

    public ImportRecoveryService(ImportRecoveryCaseRepository cases, ProjectRepository projects, TaskRepository tasks,
                                 TagRepository tags, TagService tagService, PermissionChecker permissions,
                                 TaskActivityService activity, AuditService audit) {
        this.activity = activity;
        this.audit = audit;
        this.cases = cases;
        this.projects = projects;
        this.tasks = tasks;
        this.tags = tags;
        this.tagService = tagService;
        this.permissions = permissions;
    }

    /** Compares what an import placed with the file and opens a case for each difference; returns how many. */
    public int verify(String userId, String batchId, List<WorkspaceTransferService.Placed> placed) {
        int opened = 0;
        for (WorkspaceTransferService.Placed item : placed) {
            JsonNode source = item.source();
            if ("PROJECT".equals(item.kind())) {
                Project project = projects.findById(item.id()).orElse(null);
                if (project == null) continue;
                opened += compare(userId, batchId, project.getId(), "PROJECT", project.getId(), "name", text(source, "name"), project.getName());
                opened += compare(userId, batchId, project.getId(), "PROJECT", project.getId(), "description", text(source, "description"), project.getDescription());
            } else if ("TASK".equals(item.kind())) {
                Task task = tasks.findById(item.id()).orElse(null);
                if (task == null) continue;
                String projectId = task.getProject().getId();
                opened += compare(userId, batchId, projectId, "TASK", task.getId(), "title", text(source, "title"), task.getTitle());
                opened += compare(userId, batchId, projectId, "TASK", task.getId(), "description", text(source, "description"), task.getDescription());
                opened += compare(userId, batchId, projectId, "TASK", task.getId(), "notes", text(source, "notes"), task.getNotes());
                Set<String> applied = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
                task.getTags().forEach(tag -> applied.add(tag.getName()));
                Set<String> wanted = new LinkedHashSet<>();
                source.path("tags").forEach(tag -> { if (!tag.asText("").isBlank()) wanted.add(tag.asText().strip()); });
                for (String tag : wanted) {
                    if (!applied.contains(tag)) {
                        record(userId, batchId, projectId, "TASK", task.getId(), "tag", tag, null);
                        opened++;
                    }
                }
            }
        }
        return opened;
    }

    /**
     * The open cases of a person, oldest first, each with the value saved now: a value changed elsewhere since the
     * import is shown as it is, and one that already matches the file closes the case. A case whose project or task
     * is gone is closed as obsolete.
     */
    public List<CaseView> open(String userId) {
        List<CaseView> out = new ArrayList<>();
        for (ImportRecoveryCase c : cases.findByUserIdAndStatusOrderByCreatedAtAsc(userId, Status.OPEN)) {
            // Values of a project the person no longer reads stay hidden; the case waits in case access comes back.
            if (!permissions.hasPermission(userId, c.getProjectId(), "PROJECT_READ")) continue;
            Optional<String> name = entityName(c);
            if (name.isEmpty()) {
                c.setStatus(Status.OBSOLETE);
                continue;
            }
            String live = savedValue(c, c.getExpected());
            c.setActual(live);
            if (Objects.equals(normalise(live), normalise(c.getExpected()))) {
                c.setStatus(Status.RESOLVED);
                c.setResolution(live);
                c.setResolvedAt(Instant.now());
                continue;
            }
            out.add(view(c, name.get()));
        }
        return out;
    }

    /**
     * Applies the corrected value of a case if the saved value is still {@code seen}, then checks it again. A case
     * already resolved with the same value is returned as it is, so a repeated request changes nothing.
     */
    public CaseView resolve(String userId, String caseId, String value, String seen) {
        ImportRecoveryCase c = cases.findById(caseId).filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("RECOVERY_NOT_FOUND"));
        String clean = value == null ? "" : value.strip();
        if (c.getStatus() == Status.RESOLVED) {
            // A replay answers with current names only to someone who still reads the project.
            permissions.requirePermission(userId, c.getProjectId(), "PROJECT_READ");
            if (clean.equals(c.getResolution())) return view(c, entityName(c).orElse(""));
            throw new ConflictException("RECOVERY_ALREADY_RESOLVED");
        }
        if (c.getStatus() == Status.OBSOLETE) throw new ConflictException("RECOVERY_OBSOLETE");
        String key = c.getEntityType() + "." + c.getField();
        if (REQUIRED.contains(key) && clean.isEmpty()) throw new BadRequestException("RECOVERY_VALUE_REQUIRED");
        if (clean.length() > LIMITS.get(key)) throw new BadRequestException("RECOVERY_VALUE_TOO_LONG");

        if ("PROJECT".equals(c.getEntityType())) {
            permissions.requirePermission(userId, c.getProjectId(), "PROJECT_WRITE");
            Project project = projects.findById(c.getEntityId()).orElseThrow(() -> new ConflictException("RECOVERY_OBSOLETE"));
            String current = "name".equals(c.getField()) ? project.getName() : project.getDescription();
            changed(current, seen);
            if ("name".equals(c.getField())) project.setName(clean);
            else project.setDescription(clean.isEmpty() ? null : clean);
            projects.saveAndFlush(project);
            audit.log("Project", project.getId(), AuditEvent.Action.UPDATED, userId,
                    "{\"field\":\"" + c.getField() + "\",\"recoveryCase\":\"" + c.getId() + "\"}");
        } else {
            permissions.requirePermission(userId, c.getProjectId(), "TASK_WRITE");
            Task task = tasks.findById(c.getEntityId()).orElseThrow(() -> new ConflictException("RECOVERY_OBSOLETE"));
            Map<String, String> before = TaskActivityService.snapshot(task);
            if ("tag".equals(c.getField())) {
                applyTag(userId, task, clean);
            } else {
                changed(switch (c.getField()) {
                    case "title" -> task.getTitle();
                    case "description" -> task.getDescription();
                    default -> task.getNotes();
                }, seen);
                switch (c.getField()) {
                    case "title" -> task.setTitle(clean);
                    case "description" -> task.setDescription(clean.isEmpty() ? null : clean);
                    default -> task.setNotes(clean.isEmpty() ? null : clean);
                }
            }
            tasks.saveAndFlush(task);
            // Title and description are tracked fields; a note or a tag is recorded as a change of the task.
            if ("notes".equals(c.getField()) || "tag".equals(c.getField())) {
                activity.record(task.getId(), userId, AuditEvent.Action.UPDATED, Map.of("field", c.getField(), "recoveryCase", c.getId()));
            } else {
                activity.recordChanges(task.getId(), userId, before, TaskActivityService.snapshot(task));
            }
        }

        // The new check: read back what is saved now.
        String saved = savedValue(c, clean);
        if (!Objects.equals(normalise(saved), normalise(clean.isEmpty() ? null : clean))) {
            throw new ConflictException("RECOVERY_CHECK_FAILED");
        }
        c.setActual(saved);
        c.setStatus(Status.RESOLVED);
        c.setResolution(clean);
        c.setResolvedAt(Instant.now());
        c.setResolvedBy(userId);
        return view(c, entityName(c).orElse(""));
    }

    private int compare(String userId, String batchId, String projectId, String type, String id, String field, String expected, String actual) {
        if (expected == null || expected.isBlank()) return 0;
        if (Objects.equals(normalise(expected), normalise(actual))) return 0;
        record(userId, batchId, projectId, type, id, field, expected, actual);
        return 1;
    }

    private void record(String userId, String batchId, String projectId, String type, String id, String field, String expected, String actual) {
        ImportRecoveryCase c = new ImportRecoveryCase();
        c.setUserId(userId);
        c.setBatchId(batchId);
        c.setProjectId(projectId);
        c.setEntityType(type);
        c.setEntityId(id);
        c.setField(field);
        c.setExpected(expected);
        c.setActual(actual);
        cases.save(c);
    }

    /** A tag of the person with that name, created if needed; a name another profile uses cannot be taken. */
    private void applyTag(String userId, Task task, String name) {
        Optional<Tag> existing = tags.findByNameIgnoreCase(name);
        if (existing.isPresent() && (existing.get().getOwner() == null || !existing.get().getOwner().getId().equals(userId))) throw new ConflictException("RECOVERY_TAG_TAKEN");
        Tag tag = existing.orElseGet(() -> tagService.create(userId, new CreateTagRequest(name, null)));
        if (task.getTags().stream().noneMatch(t -> t.getId().equals(tag.getId()))) task.getTags().add(tag);
    }

    private String savedValue(ImportRecoveryCase c, String value) {
        if ("PROJECT".equals(c.getEntityType())) {
            Project p = projects.findById(c.getEntityId()).orElseThrow();
            return "name".equals(c.getField()) ? p.getName() : p.getDescription();
        }
        Task t = tasks.findById(c.getEntityId()).orElseThrow();
        return switch (c.getField()) {
            case "title" -> t.getTitle();
            case "description" -> t.getDescription();
            case "notes" -> t.getNotes();
            default -> t.getTags().stream().map(Tag::getName).filter(n -> n.equalsIgnoreCase(value)).findFirst().orElse(null);
        };
    }

    /** Someone changed the value since it was shown: nothing is applied, the person looks again. */
    private static void changed(String current, String seen) {
        if (!Objects.equals(normalise(current), normalise(seen))) throw new ConflictException("RECOVERY_CHANGED");
    }

    private Optional<String> entityName(ImportRecoveryCase c) {
        if ("PROJECT".equals(c.getEntityType())) return projects.findById(c.getEntityId()).map(Project::getName);
        return tasks.findById(c.getEntityId()).map(Task::getTitle);
    }

    private CaseView view(ImportRecoveryCase c, String entityName) {
        String projectName = c.getProjectId() == null ? null : projects.findById(c.getProjectId()).map(Project::getName).orElse(null);
        return new CaseView(c.getId(), c.getBatchId(), c.getProjectId(), projectName, c.getEntityType(), c.getEntityId(), entityName,
                c.getField(), c.getExpected(), c.getActual(), LIMITS.get(c.getEntityType() + "." + c.getField()), c.getStatus().name(),
                c.getResolution(), c.getCreatedAt());
    }

    /** Line ends and surrounding blanks do not count as a difference; an empty value is no value. */
    private static String normalise(String value) {
        if (value == null) return null;
        String text = value.replace("\r\n", "\n").strip();
        return text.isEmpty() ? null : text;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }
}

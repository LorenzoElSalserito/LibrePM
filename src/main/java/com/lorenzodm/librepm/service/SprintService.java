package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.dto.request.SprintRequest;
import com.lorenzodm.librepm.api.dto.response.SprintResponse;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Sprint;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.repository.SprintRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sprints of a project (PRD-06). A sprint goes PLANNED → ACTIVE → CLOSED, one active at a time per project.
 * Closing it freezes its totals and returns its unfinished tasks to the backlog. Reading needs access to the project,
 * every change TASK_WRITE.
 */
@Service
@Transactional
public class SprintService {

    private static final TypeReference<Map<String, Object>> SUMMARY = new TypeReference<>() {};

    private final SprintRepository sprints;
    private final TaskRepository tasks;
    private final ProjectAccess access;
    private final ObjectMapper json;

    public SprintService(SprintRepository sprints, TaskRepository tasks, ProjectAccess access, ObjectMapper json) {
        this.sprints = sprints;
        this.tasks = tasks;
        this.access = access;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<SprintResponse> list(String userId, String projectId) {
        access.require(userId, projectId, "PROJECT_READ");
        return sprints.findByProjectIdOrderByCreatedAtAsc(projectId).stream().map(this::response).toList();
    }

    public SprintResponse create(String userId, String projectId, SprintRequest req) {
        access.require(userId, projectId, "TASK_WRITE");
        if (req.name() == null || req.name().isBlank()) throw new BadRequestException("Il nome dell'iterazione è obbligatorio");
        Sprint sprint = new Sprint();
        sprint.setProjectId(projectId);
        apply(sprint, req);
        return response(sprints.save(sprint));
    }

    /** A closed sprint only takes its retrospective notes. */
    public SprintResponse update(String userId, String projectId, String sprintId, SprintRequest req) {
        access.require(userId, projectId, "TASK_WRITE");
        Sprint sprint = get(projectId, sprintId);
        if (sprint.getStatus() == Sprint.Status.CLOSED) {
            boolean onlyRetrospective = req.name() == null && req.goal() == null && req.startDate() == null
                    && req.endDate() == null && req.capacityHours() == null;
            if (!onlyRetrospective) throw new ConflictException("L'iterazione è chiusa: si modificano solo le note di retrospettiva");
        }
        if (req.name() != null && req.name().isBlank()) throw new BadRequestException("Il nome dell'iterazione è obbligatorio");
        apply(sprint, req);
        return response(sprints.save(sprint));
    }

    /** Its tasks go back to the backlog. A closed sprint stays as a record. */
    public void delete(String userId, String projectId, String sprintId) {
        access.require(userId, projectId, "TASK_WRITE");
        Sprint sprint = get(projectId, sprintId);
        if (sprint.getStatus() == Sprint.Status.CLOSED) throw new ConflictException("Un'iterazione chiusa non si elimina");
        for (Task task : tasks.findByProjectIdAndSprintId(projectId, sprintId)) task.setSprintId(null);
        sprints.delete(sprint);
    }

    public SprintResponse start(String userId, String projectId, String sprintId) {
        access.require(userId, projectId, "TASK_WRITE");
        Sprint sprint = get(projectId, sprintId);
        if (sprint.getStatus() != Sprint.Status.PLANNED) throw new ConflictException("L'iterazione non è pianificata");
        if (sprints.existsByProjectIdAndStatus(projectId, Sprint.Status.ACTIVE)) {
            throw new ConflictException("Il progetto ha già un'iterazione attiva");
        }
        if (sprint.getStartDate() == null) sprint.setStartDate(LocalDate.now());
        sprint.setStatus(Sprint.Status.ACTIVE);
        return response(sprints.save(sprint));
    }

    /** Freezes the totals, then sends the unfinished tasks back to the backlog. Archived tasks count nowhere. */
    public SprintResponse close(String userId, String projectId, String sprintId) {
        access.require(userId, projectId, "TASK_WRITE");
        Sprint sprint = get(projectId, sprintId);
        if (sprint.getStatus() != Sprint.Status.ACTIVE) throw new ConflictException("L'iterazione non è attiva");
        Totals totals = totals(projectId, sprintId);
        int carriedOver = 0;
        for (Task task : tasks.findByProjectIdAndSprintId(projectId, sprintId)) {
            if (!task.isArchived() && !done(task)) {
                task.setSprintId(null);
                carriedOver++;
            }
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("committed", totals.count);
        summary.put("completed", totals.done);
        summary.put("carriedOver", carriedOver);
        summary.put("committedMinutes", totals.minutes);
        summary.put("completedMinutes", totals.doneMinutes);
        summary.put("capacityHours", sprint.getCapacityHours());
        summary.put("startDate", sprint.getStartDate() != null ? sprint.getStartDate().toString() : null);
        summary.put("endDate", sprint.getEndDate() != null ? sprint.getEndDate().toString() : null);
        summary.put("closedOn", LocalDate.now().toString());
        try {
            sprint.setSummaryJson(json.writeValueAsString(summary));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        sprint.setStatus(Sprint.Status.CLOSED);
        sprint.setClosedAt(Instant.now());
        return response(sprints.save(sprint));
    }

    private Sprint get(String projectId, String sprintId) {
        return sprints.findByIdAndProjectId(sprintId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Iterazione non trovata"));
    }

    private static void apply(Sprint sprint, SprintRequest req) {
        if (req.name() != null) sprint.setName(req.name().trim());
        if (req.goal() != null) sprint.setGoal(req.goal().isBlank() ? null : req.goal());
        if (req.startDate() != null) sprint.setStartDate(req.startDate());
        if (req.endDate() != null) sprint.setEndDate(req.endDate());
        if (req.capacityHours() != null) sprint.setCapacityHours(req.capacityHours());
        if (req.retrospective() != null) sprint.setRetrospective(req.retrospective().isBlank() ? null : req.retrospective());
        if (sprint.getStartDate() != null && sprint.getEndDate() != null && sprint.getEndDate().isBefore(sprint.getStartDate())) {
            throw new BadRequestException("La fine dell'iterazione precede l'inizio");
        }
    }

    private record Totals(int count, int done, int minutes, int doneMinutes) {}

    private Totals totals(String projectId, String sprintId) {
        int count = 0, done = 0, minutes = 0, doneMinutes = 0;
        for (Task task : tasks.findByProjectIdAndSprintId(projectId, sprintId)) {
            if (task.isArchived()) continue;
            int effort = task.getEstimatedEffort() != null ? task.getEstimatedEffort() : 0;
            count++;
            minutes += effort;
            if (done(task)) {
                done++;
                doneMinutes += effort;
            }
        }
        return new Totals(count, done, minutes, doneMinutes);
    }

    private static boolean done(Task task) {
        return task.getStatus() != null && task.getStatus().isCompleted();
    }

    private SprintResponse response(Sprint sprint) {
        Totals totals = totals(sprint.getProjectId(), sprint.getId());
        Map<String, Object> summary = null;
        if (sprint.getSummaryJson() != null) {
            try {
                summary = json.readValue(sprint.getSummaryJson(), SUMMARY);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException(e);
            }
        }
        return new SprintResponse(sprint.getId(), sprint.getName(), sprint.getGoal(), sprint.getStartDate(),
                sprint.getEndDate(), sprint.getCapacityHours(), sprint.getStatus().name(), sprint.getRetrospective(),
                sprint.getClosedAt(), totals.count, totals.done, totals.minutes, totals.doneMinutes, summary);
    }
}

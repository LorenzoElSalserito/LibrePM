package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.api.dto.request.CreateTaskRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTaskRequest;
import com.lorenzodm.librepm.api.dto.request.ChangeTaskStatusRequest;
import com.lorenzodm.librepm.api.dto.response.GanttTaskResponse;
import com.lorenzodm.librepm.api.dto.response.TaskResponse;
import com.lorenzodm.librepm.api.mapper.TaskMapper;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TaskStatusHistory;
import com.lorenzodm.librepm.repository.TaskStatusHistoryRepository;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.service.CapacityEngine;
import com.lorenzodm.librepm.service.NotificationService;
import com.lorenzodm.librepm.service.PlanningEngine;
import com.lorenzodm.librepm.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.function.Predicate;
import java.util.List;
import java.util.Map;

@RestController
@ChecksOwnPermissions
@RequestMapping("/api/users/{userId}/projects/{projectId}/tasks")
public class TaskController {

    private final TaskService taskService;
    private final TaskMapper taskMapper;
    private final PlanningEngine planningEngine;
    private final TaskStatusHistoryRepository taskStatusHistoryRepository;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final ProjectAccess access;
    private final CapacityEngine capacityEngine;

    /** Longest range the non-working days route answers: about three years of chart. */
    private static final int MAX_CHART_DAYS = 1100;

    public TaskController(TaskService taskService, TaskMapper taskMapper, PlanningEngine planningEngine,
                          TaskStatusHistoryRepository taskStatusHistoryRepository,
                          NotificationService notificationService, UserRepository userRepository, ProjectAccess access,
                          CapacityEngine capacityEngine) {
        this.taskService = taskService;
        this.taskMapper = taskMapper;
        this.planningEngine = planningEngine;
        this.taskStatusHistoryRepository = taskStatusHistoryRepository;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.access = access;
        this.capacityEngine = capacityEngine;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> create(
            @PathVariable String userId,
            @PathVariable String projectId,
            @Valid @RequestBody CreateTaskRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        Task created = taskService.create(userId, projectId, req, idempotencyKey);
        return ResponseEntity.created(URI.create("/api/users/" + userId + "/projects/" + projectId + "/tasks/" + created.getId()))
                .body(taskMapper.toResponse(created));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> get(@PathVariable String userId, @PathVariable String projectId, @PathVariable String taskId) {
        return ResponseEntity.ok(taskMapper.toResponse(taskService.getOwned(userId, projectId, taskId)));
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> list(
            @PathVariable String userId,
            @PathVariable String projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean includeArchived
    ) {
        List<TaskResponse> out = taskService.listOwned(userId, projectId, status, priority, search, includeArchived)
                .stream().map(taskMapper::toResponse).toList();
        return ResponseEntity.ok(out);
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> update(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId,
            @Valid @RequestBody UpdateTaskRequest req,
            @RequestHeader(value = "X-LibrePM-Clear-Fields", required = false) String clearFields
    ) {
        return ResponseEntity.ok(taskMapper.toResponse(taskService.update(userId, projectId, taskId, req, clearFields)));
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<TaskResponse> updateStatus(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId,
            @Valid @RequestBody ChangeTaskStatusRequest req
    ) {
        return ResponseEntity.ok(taskMapper.toResponse(taskService.updateStatus(userId, projectId, taskId, req)));
    }

    @PatchMapping("/{taskId}/archived")
    public ResponseEntity<TaskResponse> setArchived(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId,
            @RequestParam boolean archived
    ) {
        return ResponseEntity.ok(taskMapper.toResponse(taskService.setArchived(userId, projectId, taskId, archived)));
    }

    @PutMapping("/reorder")
    public ResponseEntity<Void> reorder(
            @PathVariable String userId,
            @PathVariable String projectId,
            @RequestBody List<String> orderedTaskIds
    ) {
        taskService.reorder(userId, projectId, orderedTaskIds);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{taskId}/blockers")
    public ResponseEntity<Void> addBlocker(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId,
            @RequestBody Map<String, String> payload
    ) {
        String blockerTaskId = payload.get("blockerTaskId");
        taskService.addBlocker(userId, projectId, taskId, blockerTaskId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{taskId}/blockers/{blockerTaskId}")
    public ResponseEntity<Void> removeBlocker(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId,
            @PathVariable String blockerTaskId
    ) {
        taskService.removeBlocker(userId, projectId, taskId, blockerTaskId);
        return ResponseEntity.ok().build();
    }

    // --- Gantt / Timeline View (PRD-10) ---

    @GetMapping("/gantt")
    public ResponseEntity<List<GanttTaskResponse>> gantt(
            @PathVariable String userId,
            @PathVariable String projectId
    ) {
        return ResponseEntity.ok(planningEngine.buildGanttData(projectId));
    }

    /** Days off of the working calendar between two dates, both included, so the chart can shade them. */
    @GetMapping("/gantt/non-working-days")
    public ResponseEntity<List<LocalDate>> nonWorkingDays(
            @PathVariable String userId,
            @PathVariable String projectId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to
    ) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_CHART_DAYS) {
            throw new BadRequestException("Intervallo non valido: al massimo " + MAX_CHART_DAYS + " giorni.");
        }
        Predicate<LocalDate> working = capacityEngine.workingDays();
        return ResponseEntity.ok(from.datesUntil(to.plusDays(1)).filter(working.negate()).toList());
    }

    /**
     * Returns status change history for a task (PRD-01-FR-008).
     */
    @GetMapping("/{taskId}/history")
    public ResponseEntity<List<TaskStatusHistory>> getHistory(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId) {
        // Verify access
        taskService.getOwned(userId, projectId, taskId);
        return ResponseEntity.ok(taskStatusHistoryRepository.findByTaskIdOrderByChangedAtDesc(taskId));
    }

    @PostMapping("/{taskId}/request-review")
    public ResponseEntity<Void> requestReview(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId,
            @RequestBody Map<String, String> body) {
        String reviewerId = body.get("reviewerId");
        access.require(userId, projectId, "TASK_WRITE");
        Task task = taskService.getOwned(userId, projectId, taskId);
        User sender = userRepository.findById(userId).orElse(null);
        User reviewer = userRepository.findById(reviewerId).orElse(null);
        // The reviewer receives the task's title: only someone who reads the project.
        if (sender == null || reviewer == null || !access.reads(reviewerId, projectId)) {
            return ResponseEntity.badRequest().build();
        }

        String message = String.format("Review requested for task \"%s\" by @%s", task.getTitle(), sender.getUsername());
        notificationService.create(reviewer, sender, Notification.NotificationType.REVIEW_REQUESTED, message, "TASK", taskId,
                projectId, task.getTitle());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> delete(
            @PathVariable String userId,
            @PathVariable String projectId,
            @PathVariable String taskId
    ) {
        taskService.delete(userId, projectId, taskId);
        return ResponseEntity.noContent().build();
    }
}

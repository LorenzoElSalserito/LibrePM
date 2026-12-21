package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.CreateTaskRelationRequest;
import com.lorenzodm.librepm.api.dto.response.TaskRelationResponse;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TaskRelation;
import com.lorenzodm.librepm.repository.TaskRelationRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * "Relates to" and "duplicates" links between tasks (PRD-03). The target may sit in another project
 * the user can read; relations to tasks the user cannot read are not listed.
 */
@Service
@Transactional
public class TaskRelationService {

    private final TaskService taskService;
    private final TaskRepository taskRepository;
    private final TaskRelationRepository relationRepository;
    private final UserRepository userRepository;
    private final PermissionChecker permissions;
    private final TaskActivityService activity;

    public TaskRelationService(TaskService taskService, TaskRepository taskRepository,
                               TaskRelationRepository relationRepository, UserRepository userRepository,
                               PermissionChecker permissions, TaskActivityService activity) {
        this.taskService = taskService;
        this.taskRepository = taskRepository;
        this.relationRepository = relationRepository;
        this.userRepository = userRepository;
        this.permissions = permissions;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<TaskRelationResponse> list(String userId, String projectId, String taskId) {
        Task task = taskService.getOwned(userId, projectId, taskId);
        return relationRepository.findInvolving(task.getId()).stream()
                .filter(relation -> permissions.hasPermission(userId, other(relation, task).getProject().getId(), "PROJECT_READ"))
                .map(relation -> toResponse(relation, task))
                .toList();
    }

    public TaskRelationResponse create(String userId, String projectId, String taskId, CreateTaskRelationRequest request) {
        permissions.requirePermission(userId, projectId, "TASK_WRITE");
        TaskRelation.Type type = parse(request.type());
        Task source = taskService.getOwned(userId, projectId, taskId);
        Task target = taskRepository.findById(request.targetTaskId())
                .orElseThrow(() -> new ResourceNotFoundException("Task collegato non trovato"));
        permissions.requirePermission(userId, target.getProject().getId(), "PROJECT_READ");
        if (source.getId().equals(target.getId())) {
            throw new BadRequestException("Un task non può essere collegato a se stesso");
        }
        boolean exists = relationRepository.existsBySource_IdAndTarget_IdAndType(source.getId(), target.getId(), type)
                || (type == TaskRelation.Type.RELATES
                    && relationRepository.existsBySource_IdAndTarget_IdAndType(target.getId(), source.getId(), type));
        if (exists) throw new ConflictException("Relazione già presente");

        TaskRelation relation = relationRepository.save(new TaskRelation(source, target, type,
                userRepository.getReferenceById(userId)));
        record(userId, relation, AuditEvent.Action.RELATION_ADDED);
        return toResponse(relation, source);
    }

    public void delete(String userId, String projectId, String taskId, String relationId) {
        permissions.requirePermission(userId, projectId, "TASK_WRITE");
        Task task = taskService.getOwned(userId, projectId, taskId);
        TaskRelation relation = relationRepository.findById(relationId)
                .filter(found -> found.getSource().getId().equals(task.getId()) || found.getTarget().getId().equals(task.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Relazione non trovata"));
        record(userId, relation, AuditEvent.Action.RELATION_REMOVED);
        relationRepository.delete(relation);
    }

    /** Both tasks show the change, each from its own side. */
    private void record(String userId, TaskRelation relation, AuditEvent.Action action) {
        Task source = relation.getSource();
        Task target = relation.getTarget();
        boolean duplicate = relation.getType() == TaskRelation.Type.DUPLICATES;
        activity.record(source.getId(), userId, action, Map.of("relation", duplicate ? "DUPLICATES" : "RELATES",
                "taskId", target.getId(), "taskTitle", target.getTitle()));
        activity.record(target.getId(), userId, action, Map.of("relation", duplicate ? "DUPLICATED_BY" : "RELATES",
                "taskId", source.getId(), "taskTitle", source.getTitle()));
    }

    private static TaskRelationResponse toResponse(TaskRelation relation, Task from) {
        Task other = other(relation, from);
        String direction = relation.getSource().getId().equals(from.getId()) ? "OUTGOING" : "INCOMING";
        return new TaskRelationResponse(relation.getId(), relation.getType().name(), direction, other.getId(),
                other.getTitle(), other.getType().name(), other.getProject().getId(), relation.getCreatedAt());
    }

    private static Task other(TaskRelation relation, Task from) {
        return relation.getSource().getId().equals(from.getId()) ? relation.getTarget() : relation.getSource();
    }

    private static TaskRelation.Type parse(String raw) {
        try {
            return TaskRelation.Type.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Tipo di relazione non valido: " + raw);
        }
    }
}

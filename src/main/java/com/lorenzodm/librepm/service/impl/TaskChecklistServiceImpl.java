package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.dto.request.CreateTaskChecklistItemRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTaskChecklistItemRequest;
import com.lorenzodm.librepm.api.dto.response.TaskChecklistItemResponse;
import com.lorenzodm.librepm.service.IdempotentOperationService;
import com.lorenzodm.librepm.service.PermissionChecker;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TaskChecklistItem;
import com.lorenzodm.librepm.repository.TaskChecklistItemRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.service.TaskChecklistService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class TaskChecklistServiceImpl implements TaskChecklistService {

    private final TaskChecklistItemRepository checklistRepository;
    private final TaskRepository taskRepository;
    private final IdempotentOperationService idempotency;
    private final PermissionChecker permissionChecker;

    public TaskChecklistServiceImpl(TaskChecklistItemRepository checklistRepository, TaskRepository taskRepository, IdempotentOperationService idempotency, PermissionChecker permissionChecker) {
        this.checklistRepository = checklistRepository;
        this.taskRepository = taskRepository;
        this.idempotency = idempotency;
        this.permissionChecker = permissionChecker;
    }

    @Override
    public List<TaskChecklistItemResponse> listItems(String userId, String projectId, String taskId) {
        Task task = getTaskOwned(userId, projectId, taskId, "PROJECT_READ");
        return checklistRepository.findByTaskIdOrderBySortOrderAsc(task.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public TaskChecklistItemResponse createItem(String userId, String projectId, String taskId, CreateTaskChecklistItemRequest request) {
        return createItem(userId, projectId, taskId, request, null);
    }

    @Override
    public TaskChecklistItemResponse createItem(String userId, String projectId, String taskId, CreateTaskChecklistItemRequest request, String idempotencyKey) {
        Task task = getTaskOwned(userId, projectId, taskId, "TASK_WRITE");
        return idempotency.execute(userId, "CHECKLIST_CREATE", projectId + "/" + taskId,
                idempotencyKey, idempotency.hash(request), () -> {
                    TaskChecklistItem item = new TaskChecklistItem();
                    item.setText(request.text());
                    item.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 0);
                    item.setTask(task);
                    return toResponse(checklistRepository.saveAndFlush(item));
                }, id -> {
                    TaskChecklistItem item = checklistRepository.findById(id)
                            .orElseThrow(() -> new ResourceNotFoundException("Checklist item non trovato: " + id));
                    if (!item.getTask().getId().equals(taskId)) throw new ResourceNotFoundException("Item non appartiene al task specificato");
                    return toResponse(item);
                }, TaskChecklistItemResponse::id);
    }

    @Override
    public TaskChecklistItemResponse updateItem(String userId, String projectId, String taskId, String itemId, UpdateTaskChecklistItemRequest request) {
        getTaskOwned(userId, projectId, taskId, "TASK_WRITE");

        TaskChecklistItem item = checklistRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist item non trovato: " + itemId));

        if (!item.getTask().getId().equals(taskId)) {
            throw new ResourceNotFoundException("Item non appartiene al task specificato");
        }

        if (request.text() != null) item.setText(request.text());
        if (request.done() != null) item.setDone(request.done());
        if (request.sortOrder() != null) item.setSortOrder(request.sortOrder());

        return toResponse(checklistRepository.save(item));
    }

    @Override
    public void deleteItem(String userId, String projectId, String taskId, String itemId) {
        getTaskOwned(userId, projectId, taskId, "TASK_WRITE");

        TaskChecklistItem item = checklistRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist item non trovato: " + itemId));

        if (!item.getTask().getId().equals(taskId)) {
            throw new ResourceNotFoundException("Item non appartiene al task specificato");
        }

        checklistRepository.delete(item);
    }

    @Override
    public void reorderItems(String userId, String projectId, String taskId, List<String> orderedItemIds) {
        getTaskOwned(userId, projectId, taskId, "TASK_WRITE");

        for (int i = 0; i < orderedItemIds.size(); i++) {
            String itemId = orderedItemIds.get(i);
            TaskChecklistItem item = checklistRepository.findById(itemId)
                    .orElseThrow(() -> new ResourceNotFoundException("Checklist item non trovato: " + itemId));
            
            if (!item.getTask().getId().equals(taskId)) {
                throw new ResourceNotFoundException("Item non appartiene al task specificato: " + itemId);
            }

            item.setSortOrder(i);
            checklistRepository.save(item);
        }
    }

    private Task getTaskOwned(String userId, String projectId, String taskId, String permission) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task non trovato: " + taskId));

        if (task.getProject() == null || !task.getProject().getId().equals(projectId)) {
            throw new ResourceNotFoundException("Task non appartiene al progetto specificato");
        }

        permissionChecker.requirePermission(userId, projectId, permission);

        return task;
    }

    private TaskChecklistItemResponse toResponse(TaskChecklistItem item) {
        return new TaskChecklistItemResponse(
                item.getId(),
                item.getText(),
                item.isDone(),
                item.getSortOrder(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}

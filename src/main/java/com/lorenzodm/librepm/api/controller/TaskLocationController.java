package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * The project of a task known only by its id, for links that carry nothing else (suite deep links): one request
 * instead of one per project. A task of a project the person cannot read is reported as missing, like one that does
 * not exist, so its existence does not leak.
 */
@RestController
@RequestMapping("/api/users/{userId}/tasks")
public class TaskLocationController {

    private final TaskRepository tasks;
    private final ProjectAccess access;

    public TaskLocationController(TaskRepository tasks, ProjectAccess access) {
        this.tasks = tasks;
        this.access = access;
    }

    @GetMapping("/{taskId}/project")
    @Transactional(readOnly = true)
    public Map<String, String> project(@PathVariable String userId, @PathVariable String taskId,
                                       @RequestHeader(value = "X-User-Id", required = false) String header) {
        String projectId = tasks.findById(taskId).map(task -> task.getProject().getId())
                .filter(id -> access.reads(userId, id) && (header == null || header.isBlank() || access.reads(header.trim(), id)))
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        return Map.of("projectId", projectId);
    }
}

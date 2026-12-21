package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.api.dto.request.CreateTaskRelationRequest;
import com.lorenzodm.librepm.api.dto.response.TaskActivityResponse;
import com.lorenzodm.librepm.api.dto.response.TaskRelationResponse;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.TaskActivityService;
import com.lorenzodm.librepm.service.TaskRelationService;
import com.lorenzodm.librepm.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Relations and activity log of a task (PRD-03). */
@RestController
@ChecksOwnPermissions
@RequestMapping("/api/users/{userId}/projects/{projectId}/tasks/{taskId}")
public class TaskRelationController {

    private final TaskRelationService relations;
    private final TaskActivityService activity;
    private final TaskService tasks;
    private final ProjectAccess access;

    public TaskRelationController(TaskRelationService relations, TaskActivityService activity, TaskService tasks,
                                  ProjectAccess access) {
        this.access = access;
        this.relations = relations;
        this.activity = activity;
        this.tasks = tasks;
    }

    @GetMapping("/relations")
    public List<TaskRelationResponse> list(@PathVariable String userId, @PathVariable String projectId,
                                           @PathVariable String taskId) {
        return relations.list(userId, projectId, taskId);
    }

    @PostMapping("/relations")
    public ResponseEntity<TaskRelationResponse> create(@PathVariable String userId, @PathVariable String projectId,
                                                       @PathVariable String taskId,
                                                       @Valid @RequestBody CreateTaskRelationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(relations.create(userId, projectId, taskId, request));
    }

    @DeleteMapping("/relations/{relationId}")
    public ResponseEntity<Void> delete(@PathVariable String userId, @PathVariable String projectId,
                                       @PathVariable String taskId, @PathVariable String relationId) {
        relations.delete(userId, projectId, taskId, relationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/activity")
    public List<TaskActivityResponse> activity(@PathVariable String userId, @PathVariable String projectId,
                                               @PathVariable String taskId) {
        tasks.getOwned(userId, projectId, taskId);
        return activity.list(taskId, access.opensTask(userId));
    }
}

package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.api.dto.request.CreateAssignmentRequest;
import com.lorenzodm.librepm.api.dto.response.AssignmentResponse;
import com.lorenzodm.librepm.api.mapper.AssignmentMapper;
import com.lorenzodm.librepm.core.entity.Assignment;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.AssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.function.Predicate;

/**
 * Assignments change who works on a task: adding or removing one needs TASK_WRITE on the task's project, reading needs
 * PROJECT_READ, and a person's own list is shown only to that person.
 */
@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private static final String READ = "PROJECT_READ";
    private static final String WRITE = "TASK_WRITE";

    private final AssignmentService service;
    private final AssignmentMapper mapper;
    private final ProjectAccess access;

    public AssignmentController(AssignmentService service, AssignmentMapper mapper, ProjectAccess access) {
        this.service = service;
        this.mapper = mapper;
        this.access = access;
    }

    private Assignment assignment(String actor, String id, String permission) {
        Assignment assignment = service.getById(id);
        access.require(actor, assignment.getTask().getProject().getId(), permission);
        return assignment;
    }

    @PostMapping
    public ResponseEntity<AssignmentResponse> create(
            @CurrentUser String userId,
            @Valid @RequestBody CreateAssignmentRequest request) {
        access.requireOnTask(userId, request.taskId(), WRITE);
        Assignment assignment = service.create(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(assignment));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AssignmentResponse> getById(@CurrentUser String actor, @PathVariable String id) {
        return ResponseEntity.ok(mapper.toResponse(assignment(actor, id, READ)));
    }

    @GetMapping("/task/{taskId}")
    public ResponseEntity<List<AssignmentResponse>> findByTaskId(@CurrentUser String actor, @PathVariable String taskId) {
        access.requireOnTask(actor, taskId, READ);
        List<AssignmentResponse> response = service.findByTaskId(taskId).stream()
                .map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<AssignmentResponse>> findByUserId(@CurrentUser String actor, @PathVariable String userId) {
        access.requireSelf(actor, userId);
        Predicate<Task> readable = access.readableTasks(userId);
        List<AssignmentResponse> response = service.findByUserId(userId).stream()
                .filter(record -> readable.test(record.getTask())).map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<AssignmentResponse>> findByProjectId(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        List<AssignmentResponse> response = service.findByProjectId(projectId).stream()
                .map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String id) {
        assignment(actor, id, WRITE);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}

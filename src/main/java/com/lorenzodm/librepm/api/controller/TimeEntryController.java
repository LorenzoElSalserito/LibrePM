package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.api.dto.request.CreateTimeEntryRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTimeEntryRequest;
import com.lorenzodm.librepm.api.dto.response.EffortDeviationResponse;
import com.lorenzodm.librepm.api.dto.response.TimeEntryResponse;
import com.lorenzodm.librepm.api.mapper.TimeEntryMapper;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.TimeEntryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.function.Predicate;

/**
 * Time entries change the actual effort of a task: writing needs TIME_ENTRY_WRITE on the task's project, reading needs
 * PROJECT_READ, and a person's own list is shown only to that person.
 */
@RestController
@RequestMapping("/api/time-entries")
public class TimeEntryController {

    private static final String READ = "PROJECT_READ";
    private static final String WRITE = "TIME_ENTRY_WRITE";

    private final TimeEntryService service;
    private final TimeEntryMapper mapper;
    private final ProjectAccess access;

    public TimeEntryController(TimeEntryService service, TimeEntryMapper mapper, ProjectAccess access) {
        this.service = service;
        this.mapper = mapper;
        this.access = access;
    }

    private TimeEntry entry(String actor, String id, String permission) {
        TimeEntry entry = service.getById(id);
        access.require(actor, entry.getTask().getProject().getId(), permission);
        return entry;
    }

    /** Changing an entry: its author, or who manages the project. */
    private void requireChange(String actor, String id) {
        TimeEntry entry = service.getById(id);
        access.requireAuthorOrManager(actor, entry.getTask().getProject().getId(), WRITE,
                entry.getUser() == null ? null : entry.getUser().getId());
    }

    @PostMapping
    public ResponseEntity<TimeEntryResponse> create(
            @CurrentUser String userId,
            @Valid @RequestBody CreateTimeEntryRequest request) {
        access.requireOnTask(userId, request.taskId(), WRITE);
        TimeEntry entry = service.create(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(entry));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TimeEntryResponse> getById(@CurrentUser String actor, @PathVariable String id) {
        return ResponseEntity.ok(mapper.toResponse(entry(actor, id, READ)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TimeEntryResponse> update(
            @CurrentUser String actor,
            @PathVariable String id,
            @Valid @RequestBody UpdateTimeEntryRequest request) {
        requireChange(actor, id);
        return ResponseEntity.ok(mapper.toResponse(service.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String id) {
        requireChange(actor, id);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/task/{taskId}")
    public ResponseEntity<List<TimeEntryResponse>> findByTaskId(@CurrentUser String actor, @PathVariable String taskId) {
        access.requireOnTask(actor, taskId, READ);
        List<TimeEntryResponse> response = service.findByTaskId(taskId).stream()
                .map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<TimeEntryResponse>> findByUserId(@CurrentUser String actor, @PathVariable String userId) {
        access.requireSelf(actor, userId);
        Predicate<Task> readable = access.readableTasks(userId);
        List<TimeEntryResponse> response = service.findByUserId(userId).stream()
                .filter(record -> readable.test(record.getTask())).map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<TimeEntryResponse>> findByProjectId(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        List<TimeEntryResponse> response = service.findByProjectId(projectId).stream()
                .map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/task/{taskId}/total")
    public ResponseEntity<Integer> getTotalMinutesByTask(@CurrentUser String actor, @PathVariable String taskId) {
        access.requireOnTask(actor, taskId, READ);
        return ResponseEntity.ok(service.getTotalMinutesByTaskId(taskId));
    }

    @GetMapping("/task/{taskId}/deviation")
    public ResponseEntity<EffortDeviationResponse> calculateDeviation(@CurrentUser String actor, @PathVariable String taskId) {
        access.requireOnTask(actor, taskId, READ);
        return ResponseEntity.ok(service.calculateDeviation(taskId));
    }

    @GetMapping("/project/{projectId}/variance")
    public ResponseEntity<List<EffortDeviationResponse>> calculateProjectVariance(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        return ResponseEntity.ok(service.calculateProjectVariance(projectId));
    }
}

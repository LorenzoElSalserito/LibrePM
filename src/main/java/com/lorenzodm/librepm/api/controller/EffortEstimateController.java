package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.request.CreateEffortEstimateRequest;
import com.lorenzodm.librepm.api.dto.response.EffortEstimateResponse;
import com.lorenzodm.librepm.api.mapper.EffortEstimateMapper;
import com.lorenzodm.librepm.core.entity.EffortEstimate;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.EffortEstimateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * An estimate sets the estimated effort of its task: adding or removing one needs TASK_WRITE on the task's project,
 * reading needs PROJECT_READ.
 */
@RestController
@RequestMapping("/api/effort-estimates")
public class EffortEstimateController {

    private static final String READ = "PROJECT_READ";
    private static final String WRITE = "TASK_WRITE";

    private final EffortEstimateService service;
    private final EffortEstimateMapper mapper;
    private final ProjectAccess access;

    public EffortEstimateController(EffortEstimateService service, EffortEstimateMapper mapper, ProjectAccess access) {
        this.service = service;
        this.mapper = mapper;
        this.access = access;
    }

    private EffortEstimate estimate(String actor, String id, String permission) {
        EffortEstimate estimate = service.getById(id);
        access.require(actor, estimate.getTask().getProject().getId(), permission);
        return estimate;
    }

    @PostMapping
    public ResponseEntity<EffortEstimateResponse> create(
            @CurrentUser String userId,
            @Valid @RequestBody CreateEffortEstimateRequest request) {
        access.requireOnTask(userId, request.taskId(), WRITE);
        EffortEstimate estimate = service.create(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(estimate));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EffortEstimateResponse> getById(@CurrentUser String actor, @PathVariable String id) {
        return ResponseEntity.ok(mapper.toResponse(estimate(actor, id, READ)));
    }

    @GetMapping("/task/{taskId}")
    public ResponseEntity<List<EffortEstimateResponse>> findByTaskId(@CurrentUser String actor, @PathVariable String taskId) {
        access.requireOnTask(actor, taskId, READ);
        List<EffortEstimateResponse> response = service.findByTaskId(taskId).stream()
                .map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/task/{taskId}/latest")
    public ResponseEntity<EffortEstimateResponse> findLatestByTaskId(@CurrentUser String actor, @PathVariable String taskId) {
        access.requireOnTask(actor, taskId, READ);
        return ResponseEntity.ok(mapper.toResponse(service.findLatestByTaskId(taskId)));
    }

    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<EffortEstimateResponse>> findByProjectId(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        List<EffortEstimateResponse> response = service.findByProjectId(projectId).stream()
                .map(mapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String id) {
        estimate(actor, id, WRITE);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}

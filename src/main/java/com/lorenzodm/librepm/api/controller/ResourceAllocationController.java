package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.ResourceAllocation;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.api.dto.request.CreateResourceAllocationRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateResourceAllocationRequest;
import com.lorenzodm.librepm.api.dto.response.ResourceAllocationItemResponse;
import com.lorenzodm.librepm.api.dto.response.WorkloadSliceResponse;
import com.lorenzodm.librepm.api.mapper.ResourceAllocationMapper;
import com.lorenzodm.librepm.service.ResourceAllocationService;
import com.lorenzodm.librepm.service.WorkloadService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
public class ResourceAllocationController {

    private final ResourceAllocationService resourceAllocationService;
    private final WorkloadService workloadService;
    private final ResourceAllocationMapper resourceAllocationMapper;

    private static final String READ = "PROJECT_READ";
    private static final String WRITE = "PROJECT_WRITE";
    private final ProjectAccess access;

    public ResourceAllocationController(ResourceAllocationService resourceAllocationService,
                                        WorkloadService workloadService,
                                        ResourceAllocationMapper resourceAllocationMapper,
                                        ProjectAccess access) {
        this.resourceAllocationService = resourceAllocationService;
        this.workloadService = workloadService;
        this.resourceAllocationMapper = resourceAllocationMapper;
        this.access = access;
    }

    /** An allocation in a project follows the project's permissions; one without a project belongs to its person. */
    private ResourceAllocation allocation(String actor, String allocationId, String permission) {
        ResourceAllocation allocation = resourceAllocationService.getById(allocationId);
        if (allocation.getProject() != null) access.require(actor, allocation.getProject().getId(), permission);
        else access.requireSelf(actor, allocation.getUser().getId());
        return allocation;
    }

    // --- Resource Allocations CRUD ---

    @PostMapping("/api/resource-allocations")
    public ResponseEntity<ResourceAllocationItemResponse> create(
            @CurrentUser String actor, @Valid @RequestBody CreateResourceAllocationRequest req
    ) {
        if (req.projectId() != null) access.require(actor, req.projectId(), WRITE);
        else access.requireSelf(actor, req.userId());
        var created = resourceAllocationService.create(req);
        return ResponseEntity.created(URI.create("/api/resource-allocations/" + created.getId()))
                .body(resourceAllocationMapper.toResponse(created));
    }

    @GetMapping("/api/resource-allocations/{allocationId}")
    public ResponseEntity<ResourceAllocationItemResponse> get(@CurrentUser String actor, @PathVariable String allocationId) {
        return ResponseEntity.ok(resourceAllocationMapper.toResponse(allocation(actor, allocationId, READ)));
    }

    @GetMapping("/api/users/{userId}/resource-allocations")
    public ResponseEntity<List<ResourceAllocationItemResponse>> listByUser(@CurrentUser String actor, @PathVariable String userId) {
        access.requireSelf(actor, userId);
        // Own allocations, but only on projects still read: the response names the project.
        Set<String> readable = access.readableProjects(userId);
        return ResponseEntity.ok(resourceAllocationService.listByUser(userId).stream()
                .filter(a -> a.getProject() == null || readable.contains(a.getProject().getId()))
                .map(resourceAllocationMapper::toResponse).toList());
    }

    @GetMapping("/api/users/{userId}/projects/{projectId}/resource-allocations")
    public ResponseEntity<List<ResourceAllocationItemResponse>> listByProject(
            @PathVariable String userId, @PathVariable String projectId
    ) {
        return ResponseEntity.ok(resourceAllocationService.listByProject(projectId)
                .stream().map(resourceAllocationMapper::toResponse).toList());
    }

    @PutMapping("/api/resource-allocations/{allocationId}")
    public ResponseEntity<ResourceAllocationItemResponse> update(
            @CurrentUser String actor, @PathVariable String allocationId,
            @Valid @RequestBody UpdateResourceAllocationRequest req
    ) {
        allocation(actor, allocationId, WRITE);
        return ResponseEntity.ok(resourceAllocationMapper.toResponse(
                resourceAllocationService.update(allocationId, req)));
    }

    @DeleteMapping("/api/resource-allocations/{allocationId}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String allocationId) {
        allocation(actor, allocationId, WRITE);
        resourceAllocationService.delete(allocationId);
        return ResponseEntity.noContent().build();
    }

    // --- Workload Views (PRD-12) ---

    @GetMapping("/api/users/{userId}/projects/{projectId}/workload")
    public ResponseEntity<List<WorkloadSliceResponse>> getProjectWorkload(
            @CurrentUser String actor, @PathVariable String userId, @PathVariable String projectId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        // Each member's load and overbooking: only for who manages the team (PRD-08).
        access.requireManager(actor, projectId);
        return ResponseEntity.ok(workloadService.getProjectWorkload(userId, projectId, from, to));
    }

    @GetMapping("/api/users/{userId}/workload")
    public ResponseEntity<WorkloadSliceResponse> getUserWorkload(
            @CurrentUser String actor, @PathVariable String userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        access.requireSelf(actor, userId);
        return ResponseEntity.ok(workloadService.getUserWorkload(userId, from, to));
    }
}

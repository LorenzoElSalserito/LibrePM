package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.response.ResourceAllocationResponse;
import com.lorenzodm.librepm.service.ResourceService;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/projects/{projectId}/resources")
public class ResourceController {

    private static final String PROJECT_READ = "PROJECT_READ";

    private final ResourceService resourceService;
    private final ProjectAccess access;

    public ResourceController(ResourceService resourceService, ProjectAccess access) {
        this.access = access;
        this.resourceService = resourceService;
    }

    @GetMapping
    public ResponseEntity<ResourceAllocationResponse> getResourceAllocation(
            @CurrentUser String actor, @PathVariable String projectId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        access.require(actor, projectId, PROJECT_READ);
        RequestValues.range(startDate, endDate);
        return ResponseEntity.ok(resourceService.getResourceAllocation(projectId, startDate, endDate));
    }
}

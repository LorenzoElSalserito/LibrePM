package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.request.SprintRequest;
import com.lorenzodm.librepm.api.dto.response.SprintResponse;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.service.SprintService;
import com.lorenzodm.librepm.service.WipLimitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Sprints and board settings of a project (PRD-06). Changes check TASK_WRITE in the services. */
@RestController
@ChecksOwnPermissions
@RequestMapping("/api/users/{userId}/projects/{projectId}")
public class AgileController {

    private final SprintService sprints;
    private final WipLimitService wipLimits;

    public AgileController(SprintService sprints, WipLimitService wipLimits) {
        this.sprints = sprints;
        this.wipLimits = wipLimits;
    }

    @GetMapping("/sprints")
    public List<SprintResponse> list(@PathVariable String userId, @PathVariable String projectId) {
        return sprints.list(userId, projectId);
    }

    @PostMapping("/sprints")
    public ResponseEntity<SprintResponse> create(@PathVariable String userId, @PathVariable String projectId,
                                                 @Valid @RequestBody SprintRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sprints.create(userId, projectId, request));
    }

    @PutMapping("/sprints/{sprintId}")
    public SprintResponse update(@PathVariable String userId, @PathVariable String projectId,
                                 @PathVariable String sprintId, @Valid @RequestBody SprintRequest request) {
        return sprints.update(userId, projectId, sprintId, request);
    }

    @DeleteMapping("/sprints/{sprintId}")
    public ResponseEntity<Void> delete(@PathVariable String userId, @PathVariable String projectId,
                                       @PathVariable String sprintId) {
        sprints.delete(userId, projectId, sprintId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sprints/{sprintId}/start")
    public SprintResponse start(@PathVariable String userId, @PathVariable String projectId,
                                @PathVariable String sprintId) {
        return sprints.start(userId, projectId, sprintId);
    }

    @PostMapping("/sprints/{sprintId}/close")
    public SprintResponse close(@PathVariable String userId, @PathVariable String projectId,
                                @PathVariable String sprintId) {
        return sprints.close(userId, projectId, sprintId);
    }

    @GetMapping("/board/wip-limits")
    public Map<String, Integer> wipLimits(@PathVariable String userId, @PathVariable String projectId) {
        return wipLimits.get(userId, projectId);
    }

    @PutMapping("/board/wip-limits")
    public Map<String, Integer> replaceWipLimits(@PathVariable String userId, @PathVariable String projectId,
                                                 @RequestBody Map<String, Integer> limits) {
        return wipLimits.replace(userId, projectId, limits);
    }
}

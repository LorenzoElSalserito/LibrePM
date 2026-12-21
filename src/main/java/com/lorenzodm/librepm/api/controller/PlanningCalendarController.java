package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.request.VersionRequest;
import com.lorenzodm.librepm.api.dto.response.ReminderResponse;
import com.lorenzodm.librepm.api.dto.response.RoadmapItemResponse;
import com.lorenzodm.librepm.api.dto.response.VersionResponse;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ReminderService;
import com.lorenzodm.librepm.service.RoadmapService;
import com.lorenzodm.librepm.service.VersionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Versions of a project, the roadmap and the due reminders. Changes check TASK_WRITE in the services. */
@RestController
@ChecksOwnPermissions
public class PlanningCalendarController {

    private static final String BASE = "/api/users/{userId}/projects/{projectId}/versions";

    private final VersionService versions;
    private final RoadmapService roadmap;
    private final ReminderService reminders;

    public PlanningCalendarController(VersionService versions, RoadmapService roadmap, ReminderService reminders) {
        this.versions = versions;
        this.roadmap = roadmap;
        this.reminders = reminders;
    }

    @GetMapping(BASE)
    public List<VersionResponse> list(@PathVariable String userId, @PathVariable String projectId) {
        return versions.list(userId, projectId);
    }

    @PostMapping(BASE)
    public ResponseEntity<VersionResponse> create(@PathVariable String userId, @PathVariable String projectId,
                                                  @Valid @RequestBody VersionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(versions.create(userId, projectId, request));
    }

    @PutMapping(BASE + "/{versionId}")
    public VersionResponse update(@PathVariable String userId, @PathVariable String projectId,
                                  @PathVariable String versionId, @Valid @RequestBody VersionRequest request) {
        return versions.update(userId, projectId, versionId, request);
    }

    @DeleteMapping(BASE + "/{versionId}")
    public ResponseEntity<Void> delete(@PathVariable String userId, @PathVariable String projectId,
                                       @PathVariable String versionId) {
        versions.delete(userId, projectId, versionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(BASE + "/{versionId}/release")
    public VersionResponse release(@PathVariable String userId, @PathVariable String projectId,
                                   @PathVariable String versionId) {
        return versions.release(userId, projectId, versionId);
    }

    @PostMapping(BASE + "/{versionId}/archive")
    public VersionResponse archive(@PathVariable String userId, @PathVariable String projectId,
                                   @PathVariable String versionId) {
        return versions.archive(userId, projectId, versionId);
    }

    @GetMapping("/api/users/{userId}/roadmap")
    public List<RoadmapItemResponse> roadmap(@CurrentUser String actor, @PathVariable String userId,
                                             @RequestParam(required = false) String projectId) {
        return roadmap.items(actor, userId, projectId);
    }

    /** Hands out the reminders that have come due, once each. */
    @PostMapping("/api/users/{userId}/reminders/due")
    public List<ReminderResponse> dueReminders(@CurrentUser String actor, @PathVariable String userId) {
        return reminders.fireDue(actor, userId);
    }
}

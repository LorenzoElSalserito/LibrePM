package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.response.AnalyticsResponse;
import com.lorenzodm.librepm.api.dto.response.FocusHeatmapResponse;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.AnalyticsService;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** A person's analytics, over the projects they read. */
@RestController
@RequestMapping("/api/users/{userId}/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final ProjectAccess access;

    public AnalyticsController(AnalyticsService analyticsService, ProjectAccess access) {
        this.analyticsService = analyticsService;
        this.access = access;
    }

    /**
     * Estimates against spent time over the projects {@code userId} reads. Kept on the path identity alone (the
     * identity check of signed-in sessions covers {userId}): desktop clients without the header call it.
     */
    @GetMapping("/estimates")
    public ResponseEntity<AnalyticsResponse> getEstimatesAnalytics(
            @PathVariable String userId,
            @RequestParam(required = false) String projectId
    ) {
        return ResponseEntity.ok(analyticsService.getEstimatesAnalytics(userId, projectId));
    }

    /** Minutes recorded per day, from the person's time entries. */
    @GetMapping("/focus-heatmap")
    public ResponseEntity<FocusHeatmapResponse> getFocusHeatmap(
            @CurrentUser String actor,
            @PathVariable String userId,
            @RequestParam(required = false) String projectId,
            @RequestParam(defaultValue = "365") int range
    ) {
        access.requireSelf(actor, userId);
        return ResponseEntity.ok(analyticsService.getFocusHeatmap(userId, projectId, Math.max(1, Math.min(range, 366))));
    }
}

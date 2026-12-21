package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.MetricRegistry;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The metrics of one project and of the portfolio of projects a person reads, from the metric registry. */
@RestController
public class MetricsController {

    private final MetricRegistry registry;
    private final ProjectAccess access;

    public MetricsController(MetricRegistry registry, ProjectAccess access) {
        this.registry = registry;
        this.access = access;
    }

    @GetMapping("/api/projects/{projectId}/metrics")
    public List<MetricRegistry.Value> project(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, "PROJECT_READ");
        return registry.project(actor, projectId);
    }

    @GetMapping("/api/users/{userId}/portfolio/metrics")
    public List<MetricRegistry.ProjectMetrics> portfolio(@CurrentUser String actor, @PathVariable String userId) {
        access.requireSelf(actor, userId);
        return registry.portfolio(actor);
    }

    /** The ten earliest overdue tasks and late milestones of the projects the person reads, with the totals. */
    @GetMapping("/api/users/{userId}/portfolio/late")
    public MetricRegistry.Late late(@CurrentUser String actor, @PathVariable String userId) {
        access.requireSelf(actor, userId);
        return registry.late(actor, 10);
    }
}

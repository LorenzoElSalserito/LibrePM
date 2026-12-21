package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.service.ForecastService;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/forecast")
public class ForecastController {

    private static final String PROJECT_READ = "PROJECT_READ";

    private final ForecastService forecastService;
    private final ProjectAccess access;

    public ForecastController(ForecastService forecastService, ProjectAccess access) {
        this.access = access;
        this.forecastService = forecastService;
    }

    @GetMapping("/earned-value")
    public ResponseEntity<Map<String, Object>> getEarnedValueMetrics(
            @CurrentUser String actor, @PathVariable String projectId,
            @RequestParam(required = false) String asOfDate) {
        access.require(actor, projectId, PROJECT_READ);
        LocalDate date = asOfDate != null ? RequestValues.date(asOfDate) : LocalDate.now();
        return ResponseEntity.ok(forecastService.computeEarnedValueMetrics(projectId, date));
    }

    @GetMapping("/resource-issues")
    public ResponseEntity<Map<String, Object>> getResourceIssues(
            @CurrentUser String actor, @PathVariable String projectId,
            @RequestParam String from, @RequestParam String to) {
        access.requireManager(actor, projectId); // per person: only for who manages the team (PRD-08)
        LocalDate start = RequestValues.date(from);
        LocalDate end = RequestValues.date(to);
        RequestValues.range(start, end);
        return ResponseEntity.ok(forecastService.detectResourceIssues(projectId, start, end));
    }
}

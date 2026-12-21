package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.StatusReview;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.StatusReviewService;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/status-reviews")
public class StatusReviewController {

    private static final String PROJECT_READ = "PROJECT_READ";
    private static final String PROJECT_WRITE = "PROJECT_WRITE";

    private final StatusReviewService statusReviewService;
    private final ProjectRepository projectRepo;
    private final UserRepository userRepo;
    private final ProjectAccess access;

    public StatusReviewController(StatusReviewService statusReviewService,
                                  ProjectRepository projectRepo, UserRepository userRepo, ProjectAccess access) {
        this.statusReviewService = statusReviewService;
        this.projectRepo = projectRepo;
        this.userRepo = userRepo;
        this.access = access;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, PROJECT_READ);
        return ResponseEntity.ok(
                statusReviewService.listByProject(projectId).stream().map(this::toMap).toList()
        );
    }

    @GetMapping("/latest")
    public ResponseEntity<Map<String, Object>> getLatest(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, PROJECT_READ);
        return statusReviewService.getLatest(projectId)
                .map(sr -> ResponseEntity.ok(toMap(sr)))
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@CurrentUser String actor,
            @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, PROJECT_WRITE);
        StatusReview sr = new StatusReview();
        sr.setProject(projectRepo.getReferenceById(projectId));
        sr.setReviewer(userRepo.findById(actor).orElseThrow(() -> new ResourceNotFoundException("User not found")));
        sr.setReviewDate(body.get("reviewDate") != null ? RequestValues.date(body.get("reviewDate")) : LocalDate.now());
        sr.setOverallStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("overallStatus")));
        if (body.get("scheduleStatus") != null) sr.setScheduleStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("scheduleStatus")));
        if (body.get("budgetStatus") != null) sr.setBudgetStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("budgetStatus")));
        if (body.get("riskStatus") != null) sr.setRiskStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("riskStatus")));
        if (body.get("summary") != null) sr.setSummary((String) body.get("summary"));
        if (body.get("achievements") != null) sr.setAchievements((String) body.get("achievements"));
        if (body.get("blockers") != null) sr.setBlockers((String) body.get("blockers"));
        if (body.get("nextActions") != null) sr.setNextActions((String) body.get("nextActions"));
        return ResponseEntity.ok(toMap(statusReviewService.create(sr)));
    }

    @PutMapping("/{reviewId}")
    public ResponseEntity<Map<String, Object>> update(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String reviewId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, PROJECT_WRITE);
        StatusReview updated = new StatusReview();
        if (body.get("overallStatus") != null) updated.setOverallStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("overallStatus")));
        if (body.get("scheduleStatus") != null) updated.setScheduleStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("scheduleStatus")));
        if (body.get("budgetStatus") != null) updated.setBudgetStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("budgetStatus")));
        if (body.get("riskStatus") != null) updated.setRiskStatus(RequestValues.choice(StatusReview.TrafficLight.class, body.get("riskStatus")));
        if (body.get("summary") != null) updated.setSummary((String) body.get("summary"));
        if (body.get("achievements") != null) updated.setAchievements((String) body.get("achievements"));
        if (body.get("blockers") != null) updated.setBlockers((String) body.get("blockers"));
        if (body.get("nextActions") != null) updated.setNextActions((String) body.get("nextActions"));
        return ResponseEntity.ok(toMap(statusReviewService.update(projectId, reviewId, updated)));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String reviewId) {
        access.require(actor, projectId, PROJECT_WRITE);
        statusReviewService.delete(projectId, reviewId);
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> toMap(StatusReview sr) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", sr.getId());
        m.put("projectId", sr.getProject().getId());
        m.put("reviewerId", sr.getReviewer().getId());
        m.put("reviewDate", sr.getReviewDate().toString());
        m.put("overallStatus", sr.getOverallStatus().name());
        m.put("scheduleStatus", sr.getScheduleStatus() != null ? sr.getScheduleStatus().name() : null);
        m.put("budgetStatus", sr.getBudgetStatus() != null ? sr.getBudgetStatus().name() : null);
        m.put("riskStatus", sr.getRiskStatus() != null ? sr.getRiskStatus().name() : null);
        m.put("summary", sr.getSummary());
        m.put("achievements", sr.getAchievements());
        m.put("blockers", sr.getBlockers());
        m.put("nextActions", sr.getNextActions());
        m.put("createdAt", sr.getCreatedAt() != null ? sr.getCreatedAt().toString() : null);
        return m;
    }
}

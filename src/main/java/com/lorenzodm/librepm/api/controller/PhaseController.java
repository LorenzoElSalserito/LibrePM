package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.core.entity.Phase;
import com.lorenzodm.librepm.service.PhaseService;
import com.lorenzodm.librepm.service.RecalculationService;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}/phases")
public class PhaseController {

    private static final String GANTT_READ = "GANTT_READ";
    private static final String GANTT_WRITE = "GANTT_WRITE";

    private final PhaseService phaseService;
    private final RecalculationService recalculationService;
    private final ProjectAccess access;

    public PhaseController(PhaseService phaseService, RecalculationService recalculationService, ProjectAccess access) {
        this.access = access;
        this.phaseService = phaseService;
        this.recalculationService = recalculationService;
    }

    @PostMapping("/recalculate")
    public ResponseEntity<Map<String, String>> recalculate(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, GANTT_WRITE);
        recalculationService.recalculate(projectId);
        return ResponseEntity.ok(Map.of("status", "recalculated"));
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, GANTT_READ);
        return ResponseEntity.ok(
                phaseService.listByProject(projectId).stream()
                        .map(this::toMap)
                        .toList()
        );
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@CurrentUser String actor,
            @PathVariable String projectId,
            @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GANTT_WRITE);
        Phase phase = phaseService.create(
                projectId,
                (String) body.get("name"),
                (String) body.get("description"),
                RequestValues.optionalDate(body.get("plannedStart")),
                RequestValues.optionalDate(body.get("plannedEnd")),
                (String) body.get("color"),
                body.get("sortOrder") instanceof Number n ? n.intValue() : 0
        );
        return ResponseEntity.ok(toMap(phase));
    }

    @PutMapping("/{phaseId}")
    public ResponseEntity<Map<String, Object>> update(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String phaseId,
            @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, GANTT_WRITE);
        Phase phase = phaseService.update(
                projectId, phaseId,
                (String) body.get("name"),
                (String) body.get("description"),
                RequestValues.optionalDate(body.get("plannedStart")),
                RequestValues.optionalDate(body.get("plannedEnd")),
                RequestValues.optionalDate(body.get("actualStart")),
                RequestValues.optionalDate(body.get("actualEnd")),
                (String) body.get("status"),
                (String) body.get("color"),
                body.get("sortOrder") instanceof Number n ? n.intValue() : 0
        );
        return ResponseEntity.ok(toMap(phase));
    }

    @DeleteMapping("/{phaseId}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String phaseId) {
        access.require(actor, projectId, GANTT_WRITE);
        phaseService.delete(projectId, phaseId);
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> toMap(Phase p) {
        return Map.ofEntries(
                Map.entry("id", p.getId()),
                Map.entry("name", p.getName()),
                Map.entry("description", p.getDescription() != null ? p.getDescription() : ""),
                Map.entry("sortOrder", p.getSortOrder()),
                Map.entry("plannedStart", p.getPlannedStart() != null ? p.getPlannedStart().toString() : ""),
                Map.entry("plannedEnd", p.getPlannedEnd() != null ? p.getPlannedEnd().toString() : ""),
                Map.entry("actualStart", p.getActualStart() != null ? p.getActualStart().toString() : ""),
                Map.entry("actualEnd", p.getActualEnd() != null ? p.getActualEnd().toString() : ""),
                Map.entry("status", p.getStatus().name()),
                Map.entry("color", p.getColor() != null ? p.getColor() : "")
        );
    }
}

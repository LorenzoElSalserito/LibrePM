package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.request.AddBranchModificationRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.BranchComparison;
import com.lorenzodm.librepm.service.ChangeControlService;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/projects/{projectId}/changes")
@Transactional
public class ChangeControlController {
    private static final Set<String> BRANCH_STATUSES = Set.of("ACTIVE", "APPROVED", "REJECTED", "ARCHIVED");
    private final ChangeRequestRepository crRepo;
    private final ProjectBranchRepository branchRepo;
    private final BranchModificationRepository modRepo;
    private final DecisionLogRepository decisionRepo;
    private final ChangeControlService service;
    private final BranchComparison comparison;

    public ChangeControlController(ChangeRequestRepository crRepo, ProjectBranchRepository branchRepo,
                                   BranchModificationRepository modRepo, DecisionLogRepository decisionRepo,
                                   ChangeControlService service, BranchComparison comparison) {
        this.comparison = comparison;
        this.crRepo = crRepo;
        this.branchRepo = branchRepo;
        this.modRepo = modRepo;
        this.decisionRepo = decisionRepo;
        this.service = service;
    }

    @GetMapping("/requests")
    public ResponseEntity<List<Map<String, Object>>> listRequests(@CurrentUser String actor, @PathVariable String projectId) {
        service.requireProject(actor, projectId, false);
        return ResponseEntity.ok(crRepo.findByProjectIdOrderByRequestedAtDesc(projectId).stream().map(cr -> crToMap(actor, cr)).toList());
    }

    @PostMapping("/requests")
    public ResponseEntity<Map<String, Object>> createRequest(@CurrentUser String actor, @PathVariable String projectId,
                                                            @RequestBody Map<String, Object> body) {
        service.requireProject(actor, projectId, true);
        ChangeRequest cr = new ChangeRequest();
        cr.setProjectId(projectId);
        cr.setTitle(name(body, "title", "New Change Request"));
        cr.setDescription(text(body, "description"));
        cr.setMotivation(text(body, "motivation"));
        cr.setScope(text(body, "scope"));
        cr.setPriority(body.containsKey("priority") ? text(body, "priority") : "MEDIUM");
        cr.setExpectedImpact(text(body, "expectedImpact"));
        cr.setStatus(service.initialStatus(text(body, "status")));
        cr.setRequestedBy(actor);
        return ResponseEntity.ok(crToMap(actor, crRepo.save(cr)));
    }

    @PutMapping("/requests/{crId}")
    public ResponseEntity<Map<String, Object>> updateRequest(@CurrentUser String actor, @PathVariable String projectId,
                                                            @PathVariable String crId, @RequestBody Map<String, Object> body) {
        service.requireProject(actor, projectId, true);
        ChangeRequest cr = service.request(projectId, crId);
        boolean content = body.keySet().stream().anyMatch(key -> !"status".equals(key));
        if (content) service.requireEditable(cr);
        if (body.containsKey("title")) cr.setTitle(name(body, "title", null));
        if (body.containsKey("description")) cr.setDescription(text(body, "description"));
        if (body.containsKey("motivation")) cr.setMotivation(text(body, "motivation"));
        if (body.containsKey("scope")) cr.setScope(text(body, "scope"));
        if (body.containsKey("priority")) cr.setPriority(text(body, "priority"));
        if (body.containsKey("expectedImpact")) cr.setExpectedImpact(text(body, "expectedImpact"));
        if (body.containsKey("status")) service.move(actor, cr, text(body, "status"));
        return ResponseEntity.ok(crToMap(actor, crRepo.save(cr)));
    }

    @DeleteMapping("/requests/{crId}")
    public ResponseEntity<Void> deleteRequest(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String crId) {
        service.requireProject(actor, projectId, true);
        ChangeRequest request = service.request(projectId, crId);
        if (branchRepo.existsByChangeRequestId(crId) || decisionRepo.existsByChangeRequestId(crId)) {
            throw new ConflictException("Change request is referenced by branches or decisions");
        }
        if (!"DRAFT".equals(request.getStatus()) && !"REJECTED".equals(request.getStatus())) {
            throw new ConflictException("Only a draft or rejected change request can be deleted");
        }
        crRepo.delete(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/branches")
    public ResponseEntity<List<Map<String, Object>>> listBranches(@CurrentUser String actor, @PathVariable String projectId) {
        service.requireProject(actor, projectId, false);
        return ResponseEntity.ok(branchRepo.findBySourceProjectIdOrderByCreatedAtDesc(projectId).stream()
                .map(b -> branchToMap(actor, b)).toList());
    }

    @PostMapping("/branches")
    public ResponseEntity<Map<String, Object>> createBranch(@CurrentUser String actor, @PathVariable String projectId,
                                                           @RequestBody Map<String, Object> body) {
        service.requireProject(actor, projectId, true);
        ProjectBranch branch = new ProjectBranch();
        branch.setSourceProjectId(projectId);
        branch.setName(name(body, "name", "New Branch"));
        branch.setDescription(text(body, "description"));
        branch.setBranchType(body.containsKey("branchType") ? text(body, "branchType") : "SCENARIO");
        if (branch.getBranchType() == null || !Set.of("SCENARIO", "REFORECAST", "CANDIDATURE", "PIVOT", "SPINOFF", "EVOLUTIVE").contains(branch.getBranchType())) {
            throw new BadRequestException("Unsupported branch type");
        }
        String requestId = text(body, "changeRequestId");
        service.requireLinkable(projectId, requestId);
        branch.setChangeRequestId(requestId);
        branch.setCreatedBy(actor);
        branch.setSnapshotJson(text(body, "snapshotJson"));
        return ResponseEntity.ok(branchToMap(actor, branchRepo.save(branch)));
    }

    @PutMapping("/branches/{branchId}")
    public ResponseEntity<Map<String, Object>> updateBranch(@CurrentUser String actor, @PathVariable String projectId,
                                                           @PathVariable String branchId, @RequestBody Map<String, Object> body) {
        ProjectBranch branch = service.lockBranch(actor, projectId, branchId);
        if (body.containsKey("name")) branch.setName(name(body, "name", null));
        if (body.containsKey("description")) branch.setDescription(text(body, "description"));
        if (body.containsKey("status")) {
            String status = text(body, "status");
            if ("MERGED".equals(status)) throw new ConflictException("Use the merge action to apply task modifications; status alone cannot merge a branch");
            branch.setStatus(allowed(status, BRANCH_STATUSES));
        }
        return ResponseEntity.ok(branchToMap(actor, branchRepo.save(branch)));
    }

    /** What the branch would change and whether the actor can merge it now; nothing is written. */
    @GetMapping("/branches/{branchId}/compare")
    public ResponseEntity<Map<String, Object>> compareBranch(@CurrentUser String actor, @PathVariable String projectId,
                                                            @PathVariable String branchId, @RequestParam(required = false) String baselineId) {
        return ResponseEntity.ok(comparison.compare(actor, projectId, branchId, baselineId));
    }

    /**
     * Proposes the merge: the branch's change request (created and linked when there is none) is submitted with the
     * impact the person read in the comparison, for who manages the project to approve.
     */
    @PostMapping("/branches/{branchId}/propose")
    public ResponseEntity<Map<String, Object>> proposeMerge(@CurrentUser String actor, @PathVariable String projectId,
                                                           @PathVariable String branchId, @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> values = body == null ? Map.of() : body;
        ProjectBranch branch = service.lockBranch(actor, projectId, branchId);
        if (modRepo.countByBranchId(branchId) == 0) throw new ConflictException("Branch has no modifications to propose");
        String impact = text(values, "expectedImpact");
        if (impact != null && impact.length() > 10_000) throw new BadRequestException("Expected impact must not exceed 10000 characters");
        ChangeRequest cr;
        if (branch.getChangeRequestId() != null) {
            cr = service.request(projectId, branch.getChangeRequestId());
            service.requireEditable(cr);
            cr.setScope(service.scopeOf(branchId));
        } else {
            cr = new ChangeRequest();
            cr.setProjectId(projectId);
            cr.setTitle(branch.getName());
            cr.setDescription(branch.getDescription());
            cr.setPriority("MEDIUM");
            cr.setScope(service.scopeOf(branchId));
            cr.setStatus("DRAFT");
            cr.setRequestedBy(actor);
            cr = crRepo.save(cr);
            branch.setChangeRequestId(cr.getId());
        }
        if (impact != null && !impact.isBlank()) cr.setExpectedImpact(impact);
        if ("DRAFT".equals(cr.getStatus())) service.move(actor, cr, "SUBMITTED");
        crRepo.save(cr);
        branchRepo.save(branch);
        return ResponseEntity.ok(crToMap(actor, cr));
    }

    @PostMapping("/branches/{branchId}/merge")
    public ResponseEntity<Map<String, Object>> mergeBranch(@CurrentUser String actor, @PathVariable String projectId,
                                                          @PathVariable String branchId) {
        return ResponseEntity.ok(branchToMap(actor, service.merge(actor, projectId, branchId)));
    }

    @DeleteMapping("/branches/{branchId}")
    public ResponseEntity<Void> deleteBranch(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String branchId) {
        ProjectBranch branch = service.lockBranch(actor, projectId, branchId);
        if (modRepo.countByBranchId(branchId) > 0 || decisionRepo.existsByBranchId(branchId)) {
            throw new ConflictException("Branch has modifications or decisions; archive it to preserve its history");
        }
        branchRepo.delete(branch);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/branches/{branchId}/modifications")
    public ResponseEntity<List<Map<String, Object>>> listModifications(@CurrentUser String actor, @PathVariable String projectId,
                                                                      @PathVariable String branchId) {
        service.requireProject(actor, projectId, false);
        service.branch(projectId, branchId);
        return ResponseEntity.ok(service.visibleModifications(actor, projectId, branchId).stream().map(this::modToMap).toList());
    }

    @PostMapping("/branches/{branchId}/modifications")
    public ResponseEntity<Map<String, Object>> addModification(@CurrentUser String actor, @PathVariable String projectId,
                                                               @PathVariable String branchId, @RequestBody AddBranchModificationRequest body) {
        BranchModification modification = service.addModification(actor, projectId, branchId, body.entityType(), body.entityId(),
                body.modificationType() == null ? "MODIFY" : body.modificationType(), body.oldValueJson(), body.newValueJson());
        return ResponseEntity.ok(modToMap(modification));
    }

    @DeleteMapping("/branches/{branchId}/modifications/{modId}")
    public ResponseEntity<Void> deleteModification(@CurrentUser String actor, @PathVariable String projectId,
                                                  @PathVariable String branchId, @PathVariable String modId) {
        service.requireProposalsOpen(projectId, service.lockBranch(actor, projectId, branchId));
        modRepo.delete(service.modification(branchId, modId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/decisions")
    public ResponseEntity<List<Map<String, Object>>> listDecisions(@CurrentUser String actor, @PathVariable String projectId) {
        service.requireProject(actor, projectId, false);
        return ResponseEntity.ok(decisionRepo.findByProjectIdOrderByDecidedAtDesc(projectId).stream().map(d -> decisionToMap(actor, d)).toList());
    }

    @PostMapping("/decisions")
    public ResponseEntity<Map<String, Object>> createDecision(@CurrentUser String actor, @PathVariable String projectId,
                                                             @RequestBody Map<String, Object> body) {
        service.requireProject(actor, projectId, true);
        String branchId = text(body, "branchId");
        if (branchId != null) service.lockBranch(actor, projectId, branchId);
        String requestId = text(body, "changeRequestId");
        if (requestId != null) service.request(projectId, requestId);
        DecisionLog decision = new DecisionLog();
        decision.setProjectId(projectId);
        decision.setTitle(name(body, "title", "New Decision"));
        decision.setDecision(body.containsKey("decision") ? text(body, "decision") : "");
        if (decision.getDecision() == null) throw new BadRequestException("Decision text cannot be null");
        decision.setRationale(text(body, "rationale"));
        decision.setDecidedBy(actor);
        decision.setBranchId(branchId);
        decision.setChangeRequestId(requestId);
        decision.setImpactSummary(text(body, "impactSummary"));
        return ResponseEntity.ok(decisionToMap(actor, decisionRepo.save(decision)));
    }

    @PutMapping("/decisions/{decisionId}")
    public ResponseEntity<Map<String, Object>> updateDecision(@CurrentUser String actor, @PathVariable String projectId,
                                                             @PathVariable String decisionId, @RequestBody Map<String, Object> body) {
        service.requireProject(actor, projectId, true);
        DecisionLog decision = service.decision(projectId, decisionId);
        decision = service.lockDecision(actor, projectId, decision);
        if (body.containsKey("title")) decision.setTitle(name(body, "title", null));
        if (body.containsKey("decision")) {
            String value = text(body, "decision");
            if (value == null) throw new BadRequestException("Decision text cannot be null");
            decision.setDecision(value);
        }
        if (body.containsKey("rationale")) decision.setRationale(text(body, "rationale"));
        if (body.containsKey("impactSummary")) decision.setImpactSummary(text(body, "impactSummary"));
        return ResponseEntity.ok(decisionToMap(actor, decisionRepo.save(decision)));
    }

    @DeleteMapping("/decisions/{decisionId}")
    public ResponseEntity<Void> deleteDecision(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String decisionId) {
        service.requireProject(actor, projectId, true);
        DecisionLog decision = service.decision(projectId, decisionId);
        decision = service.lockDecision(actor, projectId, decision);
        decisionRepo.delete(decision);
        return ResponseEntity.noContent().build();
    }

    private String text(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (value == null) return null;
        if (!(value instanceof String result) || result.length() > 1_000_000) throw new BadRequestException("Invalid text field: " + key);
        return result;
    }

    private String name(Map<String, Object> body, String key, String fallback) {
        String value = body.containsKey(key) ? text(body, key) : fallback;
        if (value == null || value.isBlank() || value.length() > 255) throw new BadRequestException("Field must contain 1 to 255 characters: " + key);
        return value;
    }

    private String allowed(String value, Set<String> allowed) {
        if (value == null || !allowed.contains(value)) throw new BadRequestException("Unsupported status");
        return value;
    }

    private Map<String, Object> crToMap(String actor, ChangeRequest cr) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", cr.getId()); map.put("projectId", cr.getProjectId()); map.put("title", cr.getTitle());
        map.put("description", cr.getDescription()); map.put("motivation", cr.getMotivation()); map.put("scope", cr.getScope());
        map.put("priority", cr.getPriority()); map.put("expectedImpact", cr.getExpectedImpact()); map.put("status", cr.getStatus());
        map.put("requestedBy", cr.getRequestedBy()); map.put("approvedBy", cr.getApprovedBy());
        map.put("requestedAt", cr.getRequestedAt()); map.put("resolvedAt", cr.getResolvedAt());
        map.put("nextStatuses", service.nextStatuses(actor, cr));
        map.put("branches", branchRepo.findByChangeRequestId(cr.getId()).stream()
                .map(b -> Map.of("id", b.getId(), "name", b.getName(), "status", b.getStatus())).toList());
        map.put("decisions", decisionRepo.findByChangeRequestId(cr.getId()).stream()
                .map(d -> Map.of("id", d.getId(), "title", d.getTitle())).toList());
        return map;
    }

    private Map<String, Object> branchToMap(String actor, ProjectBranch branch) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", branch.getId()); map.put("sourceProjectId", branch.getSourceProjectId()); map.put("name", branch.getName());
        map.put("description", branch.getDescription()); map.put("branchType", branch.getBranchType()); map.put("status", branch.getStatus());
        map.put("changeRequestId", branch.getChangeRequestId()); map.put("createdBy", branch.getCreatedBy());
        crRepo.findById(branch.getChangeRequestId() == null ? "" : branch.getChangeRequestId()).ifPresent(cr -> {
            map.put("changeRequestTitle", cr.getTitle());
            map.put("changeRequestStatus", cr.getStatus());
        });
        map.put("createdAt", branch.getCreatedAt()); map.put("mergedAt", branch.getMergedAt());
        map.put("mergeVerified", service.mergeVerified(branch));
        map.put("canEdit", service.canEdit(actor, branch.getSourceProjectId(), branch));
        map.put("canMerge", service.canMerge(actor, branch.getSourceProjectId(), branch));
        return map;
    }

    private Map<String, Object> modToMap(BranchModification modification) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", modification.getId()); map.put("branchId", modification.getBranchId());
        map.put("entityType", modification.getEntityType()); map.put("entityId", modification.getEntityId());
        map.put("modificationType", modification.getModificationType()); map.put("oldValueJson", modification.getOldValueJson());
        map.put("newValueJson", modification.getNewValueJson()); map.put("modifiedAt", modification.getModifiedAt());
        return map;
    }

    private Map<String, Object> decisionToMap(String actor, DecisionLog decision) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", decision.getId()); map.put("projectId", decision.getProjectId()); map.put("branchId", decision.getBranchId());
        map.put("changeRequestId", decision.getChangeRequestId()); map.put("title", decision.getTitle()); map.put("decision", decision.getDecision());
        map.put("rationale", decision.getRationale()); map.put("decidedBy", decision.getDecidedBy()); map.put("decidedAt", decision.getDecidedAt());
        map.put("impactSummary", service.visibleImpact(actor, decision)); map.put("immutable", service.immutableDecision(decision));
        map.put("meetingId", decision.getMeetingId()); map.put("agendaItemId", decision.getAgendaItemId());
        if (decision.getChangeRequestId() != null) crRepo.findById(decision.getChangeRequestId()).ifPresent(cr -> map.put("changeRequestTitle", cr.getTitle()));
        if (decision.getBranchId() != null) branchRepo.findById(decision.getBranchId()).ifPresent(b -> map.put("branchName", b.getName()));
        return map;
    }
}

package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.core.entity.ConflictRecord;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.EntityAccess;
import com.lorenzodm.librepm.api.dto.request.ResolveConflictRequest;
import com.lorenzodm.librepm.api.dto.response.AuditEventResponse;
import com.lorenzodm.librepm.api.dto.response.ConflictRecordResponse;
import com.lorenzodm.librepm.api.dto.response.MergePolicyResponse;
import com.lorenzodm.librepm.api.mapper.AuditEventMapper;
import com.lorenzodm.librepm.api.mapper.ConflictRecordMapper;
import com.lorenzodm.librepm.api.mapper.MergePolicyMapper;
import com.lorenzodm.librepm.service.AuditService;
import com.lorenzodm.librepm.service.SyncService;
import com.lorenzodm.librepm.service.impl.ConflictResolutionServiceImpl;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * PRD-13: Conflict review, merge policy inspection, audit log endpoints.
 * PRD-13-FR-005: manual conflict review.
 * PRD-13-FR-006: audit log access.
 */
@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncService syncService;
    private final ConflictResolutionServiceImpl resolutionService;
    private final AuditService auditService;
    private final ConflictRecordMapper conflictMapper;
    private final MergePolicyMapper mergePolicyMapper;
    private final AuditEventMapper auditMapper;
    private final EntityAccess access;

    public SyncController(SyncService syncService,
                          ConflictResolutionServiceImpl resolutionService,
                          AuditService auditService,
                          ConflictRecordMapper conflictMapper,
                          MergePolicyMapper mergePolicyMapper,
                          AuditEventMapper auditMapper,
                          EntityAccess access) {
        this.syncService = syncService;
        this.resolutionService = resolutionService;
        this.auditService = auditService;
        this.conflictMapper = conflictMapper;
        this.mergePolicyMapper = mergePolicyMapper;
        this.auditMapper = auditMapper;
        this.access = access;
    }

    // Conflicts and audit events name a record by type and id: each one is shown only to who may read that record
    // (an audit event also to who made it), so the log never reveals what the project routes hide.
    private boolean visible(String actor, ConflictRecord conflict) {
        return access.canRead(actor, conflict.getEntityType(), conflict.getEntityId());
    }

    private boolean visible(String actor, AuditEvent event) {
        return actor.equals(event.getUserId()) || access.canRead(actor, event.getEntityType(), event.getEntityId());
    }

    private ConflictRecord conflict(String actor, String conflictId, boolean writing) {
        ConflictRecord conflict = resolutionService.getById(conflictId);
        boolean allowed = writing ? access.canWrite(actor, conflict.getEntityType(), conflict.getEntityId()) : visible(actor, conflict);
        if (!allowed) throw new ForbiddenException("No access to this record");
        return conflict;
    }

    private void requireRead(String actor, String entityType, String entityId) {
        if (!access.canRead(actor, entityType, entityId)) throw new ForbiddenException("No access to this record");
    }

    // --- Conflict Records (PRD-13-FR-005) ---

    @GetMapping("/conflicts")
    public ResponseEntity<List<ConflictRecordResponse>> listPendingConflicts(@CurrentUser String actor) {
        return ResponseEntity.ok(syncService.getPendingConflicts()
                .stream().filter(c -> visible(actor, c)).map(conflictMapper::toResponse).toList());
    }

    @GetMapping("/conflicts/{conflictId}")
    public ResponseEntity<ConflictRecordResponse> getConflict(@CurrentUser String actor, @PathVariable String conflictId) {
        return ResponseEntity.ok(conflictMapper.toResponse(conflict(actor, conflictId, false)));
    }

    @GetMapping("/conflicts/entity/{entityType}/{entityId}")
    public ResponseEntity<List<ConflictRecordResponse>> getConflictsByEntity(
            @CurrentUser String actor, @PathVariable String entityType, @PathVariable String entityId) {
        requireRead(actor, entityType, entityId);
        return ResponseEntity.ok(resolutionService.listByEntity(entityType, entityId)
                .stream().map(conflictMapper::toResponse).toList());
    }

    @PostMapping("/conflicts/{conflictId}/resolve")
    public ResponseEntity<ConflictRecordResponse> resolveConflict(
            @CurrentUser String actor,
            @PathVariable String conflictId,
            @Valid @RequestBody ResolveConflictRequest req
    ) {
        conflict(actor, conflictId, true);
        return ResponseEntity.ok(conflictMapper.toResponse(
                resolutionService.resolve(conflictId, req, actor)));
    }

    @GetMapping("/conflicts/count")
    public ResponseEntity<Map<String, Long>> countPendingConflicts(@CurrentUser String actor) {
        long visible = syncService.getPendingConflicts().stream().filter(c -> visible(actor, c)).count();
        return ResponseEntity.ok(Map.of("pendingConflicts", visible));
    }

    // --- Merge Policies (PRD-13-FR-003) ---

    @GetMapping("/policies")
    public ResponseEntity<List<MergePolicyResponse>> listPolicies() {
        return ResponseEntity.ok(syncService.getPendingConflicts().stream()
                .map(c -> mergePolicyMapper.toResponse(syncService.getPolicyFor(c.getEntityType())))
                .distinct().toList());
    }

    @GetMapping("/policies/{entityType}")
    public ResponseEntity<MergePolicyResponse> getPolicyForEntity(@PathVariable String entityType) {
        return ResponseEntity.ok(mergePolicyMapper.toResponse(syncService.getPolicyFor(entityType)));
    }

    // --- Audit Log (PRD-13-FR-006) ---

    @GetMapping("/audit/entity/{entityType}/{entityId}")
    public ResponseEntity<List<AuditEventResponse>> getAuditByEntity(
            @CurrentUser String actor, @PathVariable String entityType, @PathVariable String entityId) {
        requireRead(actor, entityType, entityId);
        return ResponseEntity.ok(auditService.getByEntity(entityType, entityId)
                .stream().map(auditMapper::toResponse).toList());
    }

    @GetMapping("/audit/user/{userId}")
    public ResponseEntity<List<AuditEventResponse>> getAuditByUser(@CurrentUser String actor, @PathVariable String userId) {
        return ResponseEntity.ok(auditService.getByUser(userId)
                .stream().filter(e -> visible(actor, e)).map(auditMapper::toResponse).toList());
    }

    @GetMapping("/audit/since")
    public ResponseEntity<List<AuditEventResponse>> getAuditSince(
            @CurrentUser String actor,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since) {
        return ResponseEntity.ok(auditService.getSince(since)
                .stream().filter(e -> visible(actor, e)).map(auditMapper::toResponse).toList());
    }
}

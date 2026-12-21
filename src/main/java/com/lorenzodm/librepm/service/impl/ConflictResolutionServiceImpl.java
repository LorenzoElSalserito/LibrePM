package com.lorenzodm.librepm.service.impl;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.api.dto.request.ResolveConflictRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.ConflictRecord;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.repository.ConflictRecordRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.service.AuditService;
import com.lorenzodm.librepm.service.BranchDomains;
import com.lorenzodm.librepm.service.PlanningEngine;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Resolves a recorded conflict between two versions of a record. REMOTE keeps the version the database holds now;
 * LOCAL writes the other version back, and MANUAL writes a version the person composed. Writing a version back is
 * possible for tasks, on the fields a branch can propose (title, description, planned dates, deadline, estimate);
 * for any other kind of record only the current version can be kept.
 */
@Service
@Transactional
public class ConflictResolutionServiceImpl {

    private final ConflictRecordRepository conflictRecordRepository;
    private final AuditService auditService;
    private final TaskRepository tasks;
    private final BranchDomains domains;
    private final PlanningEngine planning;
    private final Validator validator;

    public ConflictResolutionServiceImpl(ConflictRecordRepository conflictRecordRepository, AuditService auditService,
                                         TaskRepository tasks, BranchDomains domains, PlanningEngine planning, Validator validator) {
        this.conflictRecordRepository = conflictRecordRepository;
        this.auditService = auditService;
        this.tasks = tasks;
        this.domains = domains;
        this.planning = planning;
        this.validator = validator;
    }

    /** Whether a version of this kind of record can be written back, rather than only the current one kept. */
    public static boolean writable(String entityType) {
        return entityType != null && BranchDomains.TASK.equals(entityType.toUpperCase(Locale.ROOT));
    }

    public ConflictRecord resolve(String conflictId, ResolveConflictRequest req, String userId) {
        ConflictRecord conflict = getById(conflictId);
        if (conflict.isResolved()) return conflict; // Idempotent: already resolved

        String resolution = req.resolution();
        if (!"REMOTE".equals(resolution)) {
            if (!writable(conflict.getEntityType())) {
                throw new ConflictException("Only the current version of this kind of record can be kept");
            }
            String version = "LOCAL".equals(resolution) ? conflict.getLocalState() : req.mergedState();
            if (version == null || version.isBlank()) throw new BadRequestException("The version to keep is required");
            writeTask(conflict.getEntityId(), version);
        }
        conflict.setResolved(true);
        conflict.setResolution(resolution);
        conflict.setResolvedAt(LocalDateTime.now());
        conflict.setResolvedBy(userId);
        conflict = conflictRecordRepository.save(conflict);
        auditService.log(conflict.getEntityType(), conflict.getEntityId(), AuditEvent.Action.CONFLICT_RESOLVED, userId,
                "{\"conflictId\":\"" + conflictId + "\",\"resolution\":\"" + resolution + "\"}");
        return conflict;
    }

    private void writeTask(String taskId, String version) {
        Task task = tasks.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Task no longer exists"));
        ObjectNode values;
        try {
            values = domains.known(BranchDomains.TASK, version);
        } catch (BadRequestException invalid) {
            throw new ConflictException("This version cannot be written back: " + invalid.getMessage());
        }
        if (values.isEmpty()) throw new ConflictException("This version holds no field that can be written back");
        domains.apply(task, values);
        if (!validator.validate(task).isEmpty()) throw new BadRequestException("The version to keep is not a valid task");
        tasks.save(task);
        if (BranchDomains.touchesPlan(List.of(values))) planning.recalculatePlan(task.getProject().getId());
    }

    @Transactional(readOnly = true)
    public List<ConflictRecord> listByEntity(String entityType, String entityId) {
        return conflictRecordRepository.findByEntityTypeAndEntityIdOrderByDetectedAtDesc(entityType, entityId);
    }

    @Transactional(readOnly = true)
    public ConflictRecord getById(String conflictId) {
        return conflictRecordRepository.findById(conflictId)
                .orElseThrow(() -> new ResourceNotFoundException("Conflict not found: " + conflictId));
    }
}

package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.core.entity.ConflictRecord;
import com.lorenzodm.librepm.core.entity.MergePolicy;
import com.lorenzodm.librepm.repository.ConflictRecordRepository;
import com.lorenzodm.librepm.repository.MergePolicyRepository;
import com.lorenzodm.librepm.service.SyncService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reads merge policies, with manual review as the fallback, and the conflicts not yet resolved. */
@Service
@Transactional(readOnly = true)
public class SyncServiceImpl implements SyncService {

    private static final MergePolicy FALLBACK_MANUAL;

    static {
        FALLBACK_MANUAL = new MergePolicy();
        FALLBACK_MANUAL.setEntityType("*");
        FALLBACK_MANUAL.setPolicy(MergePolicy.PolicyType.MANUAL);
        FALLBACK_MANUAL.setAutoResolvable(false);
        FALLBACK_MANUAL.setDescription("Default fallback: require manual review");
    }

    private final MergePolicyRepository mergePolicyRepository;
    private final ConflictRecordRepository conflictRecordRepository;

    public SyncServiceImpl(MergePolicyRepository mergePolicyRepository, ConflictRecordRepository conflictRecordRepository) {
        this.mergePolicyRepository = mergePolicyRepository;
        this.conflictRecordRepository = conflictRecordRepository;
    }

    @Override
    public MergePolicy getPolicyFor(String entityType) {
        return mergePolicyRepository.findByEntityType(entityType).orElse(FALLBACK_MANUAL);
    }

    @Override
    public List<ConflictRecord> getPendingConflicts() {
        return conflictRecordRepository.findByResolvedFalseOrderByDetectedAtDesc();
    }
}

package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.ConflictRecord;
import com.lorenzodm.librepm.core.entity.MergePolicy;

import java.util.List;

/** Merge policies by kind of record and the conflicts still waiting for someone to resolve them. */
public interface SyncService {

    /**
     * Returns the merge policy for an entity type.
     * Falls back to MANUAL if no policy is registered.
     */
    MergePolicy getPolicyFor(String entityType);

    /** Returns all unresolved conflict records. */
    List<ConflictRecord> getPendingConflicts();
}

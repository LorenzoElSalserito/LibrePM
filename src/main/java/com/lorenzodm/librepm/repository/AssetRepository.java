package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for {@link Asset} entities.
 *
 * @author Lorenzo DM
 * @since 1.0.0
 * @version 0.5.2
 */
@Repository
public interface AssetRepository extends JpaRepository<Asset, String> {

    // ========================================
    // Base Queries - Owner
    // ========================================

    /**
     * Finds all assets for a given owner, including soft-deleted ones.
     */
    List<Asset> findByOwnerId(String ownerId);

    /**
     * Finds all active (not deleted) assets for a given owner.
     */
    List<Asset> findByOwnerIdAndDeletedAtIsNull(String ownerId);

    // ========================================
    // Collaborative Queries - Project / Task
    // ========================================

    /**
     * Active attachments of a project (task attachments included), newest first.
     */
    @Query("SELECT a FROM Asset a WHERE a.projectId = :projectId AND a.deletedAt IS NULL ORDER BY a.createdAt DESC, a.id")
    List<Asset> findActiveByProject(@Param("projectId") String projectId);

    /**
     * Active attachments of a task, newest first.
     */
    @Query("SELECT a FROM Asset a WHERE a.task.id = :taskId AND a.deletedAt IS NULL ORDER BY a.createdAt DESC, a.id")
    List<Asset> findActiveByTask(@Param("taskId") String taskId);
}

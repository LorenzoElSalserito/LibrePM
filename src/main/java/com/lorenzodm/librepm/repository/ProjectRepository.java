package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Custom queries for:
 * - Inbox project by name and owner
 * - Projects the user is a member of, active or archived
 *
 * @author Lorenzo DM
 * @since 1.0.0
 */
@Repository
public interface ProjectRepository extends JpaRepository<Project, String> {

    /**
     * Used for the inbox project lookup.
     */
    Optional<Project> findByNameAndOwnerId(String name, String ownerId);

    /**
     * All projects the user is a member of (the owner included).
     */
    @Query("SELECT DISTINCT p FROM Project p JOIN p.members m WHERE m.user.id = :userId")
    List<Project> findAllByMemberId(@Param("userId") String userId);

    /** Direct subprojects of a project (soft-deleted ones excluded by the entity filter). */
    List<Project> findByParent_Id(String parentId);

    @Query("SELECT DISTINCT p FROM Project p JOIN p.members m WHERE m.user.id = :userId AND p.archived = false")
    List<Project> findAllActiveByMemberId(@Param("userId") String userId);

    @Query("SELECT DISTINCT p FROM Project p JOIN p.members m WHERE m.user.id = :userId AND p.archived = true")
    List<Project> findAllArchivedByMemberId(@Param("userId") String userId);
}

package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Custom queries for:
 * - Search by project/user
 * - Multiple filters (status, priority, deadline)
 * - Search on title and description
 * - Manual ordering
 * - Overdue tasks and completion percentage
 * - Inbox
 *
 * @author Lorenzo DM
 * @since 1.0.0
 */
@Repository
public interface TaskRepository extends JpaRepository<Task, String> {

    // ========================================
    // Query Base - Project
    // ========================================

    List<Task> findByProjectId(String projectId);

    List<Task> findByProjectIdAndSprintId(String projectId, String sprintId);

    List<Task> findByVersionIdIn(Collection<String> versionIds);

    List<Task> findByProjectIdInAndTypeAndArchivedFalse(Collection<String> projectIds, Task.Type type);

    /** Reminders due for a person: on the tasks assigned to them, or unassigned in a project they own. */
    @Query("select t from Task t left join t.assignedTo a join t.project p left join p.owner o"
            + " where t.reminderEnabled = true and t.reminderDate <= :now and t.archived = false"
            + " and (a.id = :userId or (a is null and o.id = :userId))")
    List<Task> findDueReminders(@Param("userId") String userId, @Param("now") LocalDateTime now);

    /** Highest list position in the project, -1 when it has no tasks. */
    @Query("SELECT COALESCE(MAX(t.sortOrder), -1) FROM Task t WHERE t.project.id = :projectId")
    int maxSortOrder(@Param("projectId") String projectId);

    /**
     * A specific task in a project (for the ownership check).
     */
    Optional<Task> findByIdAndProjectId(String taskId, String projectId);

    Optional<Task> findByProjectIdAndReferenceNumber(String projectId, Integer referenceNumber);

    // ========================================
    // Filter queries - Status (entity-based)
    // ========================================

    @Query("SELECT t FROM Task t WHERE t.project.id = :projectId AND t.status.name = :statusName")
    List<Task> findByProjectIdAndStatusName(@Param("projectId") String projectId, @Param("statusName") String statusName);

    // ========================================
    // Filter queries - Priority (entity-based)
    // ========================================

    @Query("SELECT t FROM Task t WHERE t.project.id = :projectId AND t.priority.name = :priorityName")
    List<Task> findByProjectIdAndPriorityName(@Param("projectId") String projectId, @Param("priorityName") String priorityName);

    // ========================================
    // Filter queries - Assignment
    // ========================================

    List<Task> findByAssignedToId(String userId);

    @Query("SELECT t FROM Task t WHERE t.project.id = :projectId " +
            "AND (LOWER(t.title) LIKE LOWER(CONCAT('%', :searchText, '%')) " +
            "OR LOWER(t.description) LIKE LOWER(CONCAT('%', :searchText, '%')))")
    List<Task> searchByTitleOrDescription(
            @Param("projectId") String projectId,
            @Param("searchText") String searchText
    );

    /**
     * Advanced search with multiple filters. Status and priority are optional on a task: the explicit
     * LEFT joins keep tasks without priority or status in the unfiltered list.
     */
    @Query("SELECT t FROM Task t LEFT JOIN t.status s LEFT JOIN t.priority p WHERE t.project.id = :projectId " +
            "AND (:statusName IS NULL OR s.name = :statusName) " +
            "AND (:priorityName IS NULL OR p.name = :priorityName) " +
            "AND (:searchText IS NULL OR LOWER(t.title) LIKE LOWER(CONCAT('%', :searchText, '%'))) " +
            "AND t.archived = false")
    List<Task> findWithFilters(
            @Param("projectId") String projectId,
            @Param("statusName") String statusName,
            @Param("priorityName") String priorityName,
            @Param("searchText") String searchText
    );

    List<Task> findByProjectIdOrderBySortOrderAsc(String projectId);

    /**
     * Counts overdue tasks: past due date, not archived, status other than DONE/COMPLETED (no status = open).
     * Single rule for project health, portfolio and the executive dashboard.
     */
    @Query("SELECT COUNT(t) FROM Task t LEFT JOIN t.status s WHERE t.project.id = :projectId " +
            "AND t.deadline < :today " +
            "AND (s IS NULL OR UPPER(s.name) NOT IN ('DONE', 'COMPLETED')) " +
            "AND t.archived = false")
    long countOverdueTasks(@Param("projectId") String projectId, @Param("today") LocalDate today);

    @Query("SELECT COUNT(CASE WHEN t.status IS NOT NULL AND UPPER(t.status.name) IN ('DONE', 'COMPLETED') THEN 1 END) * 100.0 / NULLIF(COUNT(*), 0) " +
            "FROM Task t WHERE t.project.id = :projectId")
    Double getCompletionPercentage(@Param("projectId") String projectId);

    // ========================================
    // Query Inbox (PRD-01-FR-004)
    // ========================================

    /**
     * Finds inbox tasks for a user (inbox=true, assigned to user)
     */
    @Query("SELECT t FROM Task t WHERE t.inbox = true AND t.assignedTo.id = :userId AND t.archived = false ORDER BY t.sortOrder ASC, t.createdAt DESC")
    List<Task> findInboxTasks(@Param("userId") String userId);

    /**
     * Counts inbox tasks for a user
     */
    @Query("SELECT COUNT(t) FROM Task t WHERE t.inbox = true AND t.assignedTo.id = :userId AND t.archived = false")
    long countInboxTasks(@Param("userId") String userId);
}
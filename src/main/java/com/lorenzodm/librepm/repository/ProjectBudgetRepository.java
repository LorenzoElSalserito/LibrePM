package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ProjectBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectBudgetRepository extends JpaRepository<ProjectBudget, String> {
    List<ProjectBudget> findByProjectIdOrderByVersionDesc(String projectId);
    List<ProjectBudget> findByProjectIdAndStatus(String projectId, String status);

    /** The revisions made from a budget. */
    List<ProjectBudget> findByPreviousVersionId(String previousVersionId);

    /** Records the share already reported without touching the budget's change time. */
    @Modifying(flushAutomatically = true)
    @Query("update ProjectBudget b set b.alertNotified = :share where b.id = :id")
    int setAlertNotified(@Param("id") String id, @Param("share") Integer share);
}

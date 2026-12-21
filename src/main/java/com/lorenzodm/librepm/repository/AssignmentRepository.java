package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, String> {

    List<Assignment> findByTaskId(String taskId);

    List<Assignment> findByUserId(String userId);

    boolean existsByTaskIdAndUserId(String taskId, String userId);

    @Query("SELECT a FROM Assignment a WHERE a.task.project.id = :projectId AND a.deletedAt IS NULL")
    List<Assignment> findByProjectId(@Param("projectId") String projectId);
}

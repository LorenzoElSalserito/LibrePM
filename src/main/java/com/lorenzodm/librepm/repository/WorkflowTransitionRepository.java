package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.WorkflowTransition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkflowTransitionRepository extends JpaRepository<WorkflowTransition, String> {
    List<WorkflowTransition> findByTaskType(Task.Type taskType);
    boolean existsByTaskType(Task.Type taskType);
    boolean existsByTaskTypeAndFromStatusIdAndToStatusId(Task.Type taskType, String fromStatusId, String toStatusId);
}

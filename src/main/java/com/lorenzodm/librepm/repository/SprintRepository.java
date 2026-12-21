package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Sprint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SprintRepository extends JpaRepository<Sprint, String> {
    List<Sprint> findByProjectIdOrderByCreatedAtAsc(String projectId);
    List<Sprint> findByProjectIdIn(Collection<String> projectIds);
    Optional<Sprint> findByIdAndProjectId(String id, String projectId);
    boolean existsByProjectIdAndStatus(String projectId, Sprint.Status status);
}

package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ProjectVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProjectVersionRepository extends JpaRepository<ProjectVersion, String> {
    List<ProjectVersion> findByProjectIdOrderByCreatedAtAsc(String projectId);
    List<ProjectVersion> findByProjectIdIn(Collection<String> projectIds);
    Optional<ProjectVersion> findByIdAndProjectId(String id, String projectId);
}

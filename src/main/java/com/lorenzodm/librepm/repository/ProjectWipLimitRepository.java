package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ProjectWipLimit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectWipLimitRepository extends JpaRepository<ProjectWipLimit, String> {
    List<ProjectWipLimit> findByProjectId(String projectId);
}

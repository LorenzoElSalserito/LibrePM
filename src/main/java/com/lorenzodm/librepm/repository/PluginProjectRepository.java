package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.PluginProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PluginProjectRepository extends JpaRepository<PluginProject, String> {
    List<PluginProject> findByProjectId(String projectId);
    Optional<PluginProject> findByPluginIdAndProjectId(String pluginId, String projectId);
    long countByPluginId(String pluginId);
    void deleteByPluginId(String pluginId);
    void deleteByProjectId(String projectId);
}

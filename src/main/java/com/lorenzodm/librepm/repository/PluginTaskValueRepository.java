package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.PluginTaskValue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PluginTaskValueRepository extends JpaRepository<PluginTaskValue, String> {
    List<PluginTaskValue> findByTaskId(String taskId);
    List<PluginTaskValue> findByProjectIdAndPluginId(String projectId, String pluginId);
    List<PluginTaskValue> findByPluginId(String pluginId);
    long countByPluginId(String pluginId);
    void deleteByPluginId(String pluginId);
    void deleteByProjectId(String projectId);
    void deleteByTaskId(String taskId);
}

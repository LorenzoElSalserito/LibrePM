package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A project that turned a plugin on: only there do its fields, types and views apply. */
@Entity
@Table(name = "plugin_projects")
public class PluginProject {

    @Id
    private String id = UUID.randomUUID().toString();

    @Column(name = "plugin_id", nullable = false, length = 100)
    private String pluginId;

    @Column(name = "project_id", nullable = false)
    private String projectId;

    @Column(name = "enabled_by")
    private String enabledBy;

    @Column(name = "enabled_at", nullable = false)
    private Instant enabledAt = Instant.now();

    protected PluginProject() {}

    public PluginProject(String pluginId, String projectId, String enabledBy) {
        this.pluginId = pluginId;
        this.projectId = projectId;
        this.enabledBy = enabledBy;
    }

    public String getId() { return id; }
    public String getPluginId() { return pluginId; }
    public String getProjectId() { return projectId; }
    public String getEnabledBy() { return enabledBy; }
    public Instant getEnabledAt() { return enabledAt; }
}

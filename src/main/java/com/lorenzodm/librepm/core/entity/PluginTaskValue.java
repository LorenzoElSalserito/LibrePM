package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * The value of one plugin field on one task, kept as text in its canonical form; the key {@code @type} holds the
 * task's plugin type.
 */
@Entity
@Table(name = "plugin_task_values")
public class PluginTaskValue {

    @Id
    private String id = UUID.randomUUID().toString();

    @Column(name = "plugin_id", nullable = false, length = 100)
    private String pluginId;

    @Column(name = "project_id", nullable = false)
    private String projectId;

    @Column(name = "task_id", nullable = false)
    private String taskId;

    @Column(name = "field_key", nullable = false, length = 41)
    private String fieldKey;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String value;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected PluginTaskValue() {}

    public PluginTaskValue(String pluginId, String projectId, String taskId, String fieldKey) {
        this.pluginId = pluginId;
        this.projectId = projectId;
        this.taskId = taskId;
        this.fieldKey = fieldKey;
    }

    public String getId() { return id; }
    public String getPluginId() { return pluginId; }
    public String getProjectId() { return projectId; }
    public String getTaskId() { return taskId; }
    public String getFieldKey() { return fieldKey; }
    public String getValue() { return value; }
    public void setValue(String value) {
        this.value = value;
        this.updatedAt = Instant.now();
    }
    public Instant getUpdatedAt() { return updatedAt; }
}

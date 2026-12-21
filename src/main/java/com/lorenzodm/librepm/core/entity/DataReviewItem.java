package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** A case an upgrade could not settle alone: the user confirms or chooses where the data goes. */
@Entity
@Table(name = "data_review_items")
public class DataReviewItem {

    public static final String OPEN = "OPEN";
    public static final String RESOLVED = "RESOLVED";

    @Id
    @Column(name = "id", length = 64, nullable = false, updatable = false)
    private String id;
    @Column(name = "project_id", length = 36)
    private String projectId;
    @Column(name = "kind", length = 64, nullable = false)
    private String kind;
    @Column(name = "entity_type", length = 64, nullable = false)
    private String entityType;
    @Column(name = "entity_id", length = 64)
    private String entityId;
    @Column(name = "related_id", length = 64)
    private String relatedId;
    @Column(name = "details", columnDefinition = "TEXT")
    private String details;
    @Column(name = "status", length = 16, nullable = false)
    private String status = OPEN;
    @Column(name = "resolution", columnDefinition = "TEXT")
    private String resolution;
    @Column(name = "source", length = 64)
    private String source;
    @Column(name = "column_name", length = 64)
    private String columnName;
    @Column(name = "old_value", columnDefinition = "TEXT")
    private String oldValue;
    @Column(name = "suggestion_json", columnDefinition = "TEXT")
    private String suggestionJson;
    @Column(name = "resolved_by", length = 36)
    private String resolvedBy;
    /** The profile a case belongs to when it is not of a project (proposals of the suite adoption). */
    @Column(name = "owner_user_id", length = 36)
    private String ownerUserId;
    @Column(name = "migration_version", length = 16)
    private String migrationVersion;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getRelatedId() { return relatedId; }
    public void setRelatedId(String relatedId) { this.relatedId = relatedId; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getResolution() { return resolution; }
    public void setResolution(String resolution) { this.resolution = resolution; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }
    public String getOldValue() { return oldValue; }
    public String getSuggestionJson() { return suggestionJson; }
    public void setSuggestionJson(String suggestionJson) { this.suggestionJson = suggestionJson; }
    public String getResolvedBy() { return resolvedBy; }
    public String getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; }
    public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }
    public String getMigrationVersion() { return migrationVersion; }
    public void setMigrationVersion(String migrationVersion) { this.migrationVersion = migrationVersion; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}

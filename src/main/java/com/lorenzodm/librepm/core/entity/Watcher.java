package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A person following an item of a project (task, wiki page, document, budget, grant call) to hear of its changes. */
@Entity
@Table(name = "watchers")
public class Watcher {
    /** What can be followed, and the permission that reads it. */
    public enum Kind {
        TASK("PROJECT_READ"), WIKI_PAGE("KNOWLEDGE_READ"), DOCUMENT("KNOWLEDGE_READ"), BUDGET("BUDGET_READ"),
        GRANT_CALL("GRANT_READ");

        private final String readPermission;

        Kind(String readPermission) {
            this.readPermission = readPermission;
        }

        public String readPermission() {
            return readPermission;
        }
    }

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "project_id", nullable = false)
    private String projectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false)
    private Kind entityType;

    @Column(name = "entity_id", nullable = false)
    private String entityId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Watcher() {
    }

    public Watcher(String userId, String projectId, Kind entityType, String entityId) {
        this.userId = userId;
        this.projectId = projectId;
        this.entityType = entityType;
        this.entityId = entityId;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getProjectId() { return projectId; }
    public Kind getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public Instant getCreatedAt() { return createdAt; }
}

package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;
import java.time.Instant;

@Entity
@Table(name = "idempotent_operations")
public class IdempotentOperation implements Persistable<String> {
    @Id
    @Column(length = 64)
    private String id;
    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;
    @Column(name = "resource_id", length = 191)
    private String resourceId;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean newRecord = true;

    protected IdempotentOperation() { }

    @Override
    public boolean isNew() { return newRecord; }

    @PostLoad
    @PostPersist
    void markExisting() { newRecord = false; }

    public IdempotentOperation(String id, String requestHash) {
        this.id = id;
        this.requestHash = requestHash;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getRequestHash() { return requestHash; }
    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
}

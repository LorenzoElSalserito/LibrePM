package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

/**
 * A non-scheduling link between two tasks (PRD-03). {@link Type#RELATES} reads the same from both
 * sides; {@link Type#DUPLICATES} goes from the duplicate (source) to the original (target).
 * Parent/child and "blocks" keep their own structures ({@code parent_task_id}, {@code task_blockers}).
 */
@Entity
@Table(name = "task_relations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"source_task_id", "target_task_id", "type"}),
        indexes = {
                @Index(name = "idx_task_relation_source", columnList = "source_task_id"),
                @Index(name = "idx_task_relation_target", columnList = "target_task_id")
        })
public class TaskRelation {

    public enum Type { RELATES, DUPLICATES }

    @Id
    @Column(length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_task_id", nullable = false)
    private Task source;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_task_id", nullable = false)
    private Task target;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TaskRelation() {}

    public TaskRelation(Task source, Task target, Type type, User createdBy) {
        this.source = source;
        this.target = target;
        this.type = type;
        this.createdBy = createdBy;
    }

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID().toString();
        if (createdAt == null) createdAt = Instant.now();
    }

    public String getId() { return id; }
    public Task getSource() { return source; }
    public Task getTarget() { return target; }
    public Type getType() { return type; }
    public User getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}

package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

/**
 * A status change allowed for one task type. A type with no transitions changes status freely; a type with some
 * changes only along them.
 */
@Entity
@Table(name = "workflow_transitions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"task_type", "from_status_id", "to_status_id"}))
public class WorkflowTransition {

    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 20)
    private Task.Type taskType;

    @Column(name = "from_status_id", nullable = false, length = 36)
    private String fromStatusId;

    @Column(name = "to_status_id", nullable = false, length = 36)
    private String toStatusId;

    protected WorkflowTransition() {}

    public WorkflowTransition(Task.Type taskType, String fromStatusId, String toStatusId) {
        this.taskType = taskType;
        this.fromStatusId = fromStatusId;
        this.toStatusId = toStatusId;
    }

    public Task.Type getTaskType() { return taskType; }
    public String getFromStatusId() { return fromStatusId; }
    public String getToStatusId() { return toStatusId; }
}

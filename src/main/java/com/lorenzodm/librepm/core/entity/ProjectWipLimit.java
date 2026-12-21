package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

/** The most tasks a project wants in one status at a time. Advisory: the board warns, it does not refuse. */
@Entity
@Table(name = "project_wip_limits", uniqueConstraints = @UniqueConstraint(columnNames = {"project_id", "status_id"}))
public class ProjectWipLimit {

    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "project_id", nullable = false, length = 36)
    private String projectId;

    @Column(name = "status_id", nullable = false, length = 36)
    private String statusId;

    @Column(name = "wip_limit", nullable = false)
    private int wipLimit;

    protected ProjectWipLimit() {}

    public ProjectWipLimit(String projectId, String statusId, int wipLimit) {
        this.projectId = projectId;
        this.statusId = statusId;
        this.wipLimit = wipLimit;
    }

    public String getProjectId() { return projectId; }
    public String getStatusId() { return statusId; }
    public int getWipLimit() { return wipLimit; }
    public void setWipLimit(int wipLimit) { this.wipLimit = wipLimit; }
}

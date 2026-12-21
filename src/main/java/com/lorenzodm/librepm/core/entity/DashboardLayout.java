package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** The widgets a person keeps on their dashboard, in order, as a JSON array of widget ids. */
@Entity
@Table(name = "dashboard_layouts")
public class DashboardLayout {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private String userId;

    @Column(name = "widgets", nullable = false, columnDefinition = "TEXT")
    private String widgets;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DashboardLayout() {
    }

    public DashboardLayout(String userId) {
        this.userId = userId;
    }

    public String getUserId() { return userId; }
    public String getWidgets() { return widgets; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setWidgets(String widgets) {
        this.widgets = widgets;
        this.updatedAt = Instant.now();
    }
}

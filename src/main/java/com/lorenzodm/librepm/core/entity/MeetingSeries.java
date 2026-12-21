package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A weekly or monthly rule that made a project's meetings: every {@code intervalCount} weeks or months, until a
 * day or for a number of occurrences. The occurrences are ordinary meetings that point back to it.
 */
@Entity
@Table(name = "meeting_series")
public class MeetingSeries {

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "project_id")
    private String projectId;

    @Column(name = "frequency")
    private String frequency;

    @Column(name = "interval_count")
    private Integer intervalCount = 1;

    @Column(name = "until_date")
    private LocalDate untilDate;

    @Column(name = "occurrence_count")
    private Integer occurrenceCount;

    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public Integer getIntervalCount() { return intervalCount; }
    public void setIntervalCount(Integer intervalCount) { this.intervalCount = intervalCount; }
    public LocalDate getUntilDate() { return untilDate; }
    public void setUntilDate(LocalDate untilDate) { this.untilDate = untilDate; }
    public Integer getOccurrenceCount() { return occurrenceCount; }
    public void setOccurrenceCount(Integer occurrenceCount) { this.occurrenceCount = occurrenceCount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * A task of the project that a meeting gave rise to, from one of its agenda items or from the meeting as a whole.
 */
@Entity
@Table(name = "meeting_actions")
public class MeetingAction {

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "meeting_id")
    private String meetingId;

    @Column(name = "agenda_item_id")
    private String agendaItemId;

    @Column(name = "task_id")
    private String taskId;

    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public String getMeetingId() { return meetingId; }
    public void setMeetingId(String meetingId) { this.meetingId = meetingId; }
    public String getAgendaItemId() { return agendaItemId; }
    public void setAgendaItemId(String agendaItemId) { this.agendaItemId = agendaItemId; }
    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

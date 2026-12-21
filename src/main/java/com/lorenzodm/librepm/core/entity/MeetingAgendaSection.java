package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * A section of a meeting's agenda, in order.
 */
@Entity
@Table(name = "meeting_agenda_sections")
public class MeetingAgendaSection {

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "meeting_id")
    private String meetingId;

    @Column(name = "title")
    private String title;

    @Column(name = "position")
    private Integer position = 0;

    public String getId() { return id; }
    public String getMeetingId() { return meetingId; }
    public void setMeetingId(String meetingId) { this.meetingId = meetingId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }
}

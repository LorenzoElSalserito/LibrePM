package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * Someone expected at a meeting: a person of the project or a guest by name, and whether they came.
 */
@Entity
@Table(name = "meeting_participants")
public class MeetingParticipant {

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "meeting_id")
    private String meetingId;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "name")
    private String name;

    @Column(name = "attendance")
    private String attendance = "INVITED";

    public String getId() { return id; }
    public String getMeetingId() { return meetingId; }
    public void setMeetingId(String meetingId) { this.meetingId = meetingId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAttendance() { return attendance; }
    public void setAttendance(String attendance) { this.attendance = attendance; }
}

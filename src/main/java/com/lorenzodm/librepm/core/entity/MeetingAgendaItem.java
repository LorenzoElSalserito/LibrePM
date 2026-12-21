package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * An item of a meeting's agenda: what is discussed, for how long, by whom, what was noted; it can point to a task
 * of the project.
 */
@Entity
@Table(name = "meeting_agenda_items")
public class MeetingAgendaItem {

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "meeting_id")
    private String meetingId;

    @Column(name = "section_id")
    private String sectionId;

    @Column(name = "title")
    private String title;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "presenter")
    private String presenter;

    @Column(name = "notes")
    private String notes;

    @Column(name = "minutes")
    private String minutes;

    @Column(name = "task_id")
    private String taskId;

    @Column(name = "position")
    private Integer position = 0;

    public String getId() { return id; }
    public String getMeetingId() { return meetingId; }
    public void setMeetingId(String meetingId) { this.meetingId = meetingId; }
    public String getSectionId() { return sectionId; }
    public void setSectionId(String sectionId) { this.sectionId = sectionId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getPresenter() { return presenter; }
    public void setPresenter(String presenter) { this.presenter = presenter; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getMinutes() { return minutes; }
    public void setMinutes(String minutes) { this.minutes = minutes; }
    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }
}

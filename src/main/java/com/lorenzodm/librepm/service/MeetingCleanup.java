package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.DecisionLog;
import com.lorenzodm.librepm.core.entity.Meeting;
import com.lorenzodm.librepm.repository.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Removes meetings without leaving rows behind (SQLite runs without foreign keys): a meeting goes with its agenda,
 * participants and action links; its decisions stay in the log, unlinked; its tasks stay in the project. Repositories
 * only, so that project and task deletion can use it.
 */
@Component
@Transactional
public class MeetingCleanup {

    private final MeetingRepository meetings;
    private final MeetingSeriesRepository series;
    private final MeetingAgendaSectionRepository sections;
    private final MeetingAgendaItemRepository items;
    private final MeetingParticipantRepository participants;
    private final MeetingActionRepository actions;
    private final DecisionLogRepository decisions;

    public MeetingCleanup(MeetingRepository meetings, MeetingSeriesRepository series, MeetingAgendaSectionRepository sections,
                          MeetingAgendaItemRepository items, MeetingParticipantRepository participants,
                          MeetingActionRepository actions, DecisionLogRepository decisions) {
        this.meetings = meetings;
        this.series = series;
        this.sections = sections;
        this.items = items;
        this.participants = participants;
        this.actions = actions;
        this.decisions = decisions;
    }

    public void remove(Meeting meeting) {
        for (DecisionLog decision : decisions.findByMeetingIdOrderByDecidedAtAsc(meeting.getId())) {
            decision.setMeetingId(null);
            decision.setAgendaItemId(null);
        }
        actions.deleteAll(actions.findByMeetingIdOrderByCreatedAtAsc(meeting.getId()));
        participants.deleteAll(participants.findByMeetingId(meeting.getId()));
        items.deleteAll(items.findByMeetingIdOrderByPositionAsc(meeting.getId()));
        sections.deleteAll(sections.findByMeetingIdOrderByPositionAsc(meeting.getId()));
        meetings.delete(meeting);
    }

    /** A series no meeting points to any more. */
    public void removeSeriesIfEmpty(String seriesId) {
        if (seriesId != null && meetings.countBySeriesId(seriesId) == 0) series.deleteById(seriesId);
    }

    /** A deleted task leaves the meetings: its action links go, agenda items keep their place without it. */
    public void taskRemoved(String taskId) {
        actions.deleteAll(actions.findByTaskId(taskId));
        items.findByTaskId(taskId).forEach(item -> item.setTaskId(null));
    }

    public void deleteProjectRecords(String projectId) {
        meetings.findByProjectIdOrderByStartsAtAsc(projectId).forEach(this::remove);
        series.deleteAll(series.findByProjectId(projectId));
    }
}

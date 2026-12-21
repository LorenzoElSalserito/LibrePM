package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.MeetingAgendaItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeetingAgendaItemRepository extends JpaRepository<MeetingAgendaItem, String> {
    List<MeetingAgendaItem> findByMeetingIdOrderByPositionAsc(String meetingId);

    List<MeetingAgendaItem> findBySectionIdOrderByPositionAsc(String sectionId);

    List<MeetingAgendaItem> findByTaskId(String taskId);
}

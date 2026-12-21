package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.MeetingAgendaSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeetingAgendaSectionRepository extends JpaRepository<MeetingAgendaSection, String> {
    List<MeetingAgendaSection> findByMeetingIdOrderByPositionAsc(String meetingId);
}

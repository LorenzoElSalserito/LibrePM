package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.MeetingParticipant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeetingParticipantRepository extends JpaRepository<MeetingParticipant, String> {
    List<MeetingParticipant> findByMeetingId(String meetingId);
}

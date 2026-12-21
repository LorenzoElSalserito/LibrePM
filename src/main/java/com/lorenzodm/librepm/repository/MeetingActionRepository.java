package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.MeetingAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeetingActionRepository extends JpaRepository<MeetingAction, String> {
    List<MeetingAction> findByMeetingIdOrderByCreatedAtAsc(String meetingId);

    List<MeetingAction> findByTaskId(String taskId);
}

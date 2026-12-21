package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface MeetingRepository extends JpaRepository<Meeting, String> {
    List<Meeting> findByProjectIdOrderByStartsAtAsc(String projectId);

    List<Meeting> findBySeriesIdOrderByStartsAtAsc(String seriesId);

    List<Meeting> findByProjectIdInAndStartsAtBetweenOrderByStartsAtAsc(Collection<String> projectIds, LocalDateTime from, LocalDateTime to);

    long countBySeriesId(String seriesId);
}

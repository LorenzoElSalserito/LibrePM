package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.MeetingSeries;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeetingSeriesRepository extends JpaRepository<MeetingSeries, String> {
    List<MeetingSeries> findByProjectId(String projectId);
}

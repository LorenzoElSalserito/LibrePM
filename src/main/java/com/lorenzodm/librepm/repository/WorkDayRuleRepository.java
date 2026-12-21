package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.WorkDayRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;

@Repository
public interface WorkDayRuleRepository extends JpaRepository<WorkDayRule, String> {

    List<WorkDayRule> findByCalendarId(String calendarId);

    boolean existsByCalendarIdAndDayOfWeek(String calendarId, DayOfWeek dayOfWeek);
}

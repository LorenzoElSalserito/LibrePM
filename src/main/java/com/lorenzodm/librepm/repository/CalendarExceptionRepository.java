package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.CalendarException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface CalendarExceptionRepository extends JpaRepository<CalendarException, String> {

    List<CalendarException> findByCalendarIdAndDateBetween(String calendarId, LocalDate from, LocalDate to);

    List<CalendarException> findByCalendarId(String calendarId);
    boolean existsByCalendarIdAndDate(String calendarId, LocalDate date);
}

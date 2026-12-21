package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.core.entity.CalendarException;
import com.lorenzodm.librepm.core.entity.WorkDayRule;
import com.lorenzodm.librepm.repository.CalendarExceptionRepository;
import com.lorenzodm.librepm.repository.WorkCalendarRepository;
import com.lorenzodm.librepm.repository.WorkDayRuleRepository;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A forced working day keeps the weekday's configured hours; holidays always win. */
class CapacityEngineExceptionHoursTest {

    private static final String CALENDAR = "cal-1";
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SATURDAY = LocalDate.of(2026, 12, 19);

    private final WorkDayRuleRepository rules = mock(WorkDayRuleRepository.class);
    private final CalendarExceptionRepository exceptions = mock(CalendarExceptionRepository.class);
    private final CapacityEngineImpl engine =
            new CapacityEngineImpl(mock(WorkCalendarRepository.class), rules, exceptions);

    @Test
    void workingExceptionOnConfiguredWeekdayKeepsItsHours() {
        when(rules.findByCalendarId(CALENDAR)).thenReturn(List.of(rule(DayOfWeek.MONDAY, true, 8, 12)));
        when(exceptions.findByCalendarIdAndDateBetween(eq(CALENDAR), any(), any()))
                .thenReturn(List.of(exception(MONDAY, true)));

        assertEquals(4 * 60, engine.getWorkingMinutes(CALENDAR, MONDAY, MONDAY));
    }

    @Test
    void workingExceptionOnNonWorkingWeekdayUsesDefaultHours() {
        when(rules.findByCalendarId(CALENDAR)).thenReturn(List.of(rule(DayOfWeek.SATURDAY, false, 9, 17)));
        when(exceptions.findByCalendarIdAndDateBetween(eq(CALENDAR), any(), any()))
                .thenReturn(List.of(exception(SATURDAY, true)));

        assertTrue(engine.isWorkingDay(CALENDAR, SATURDAY));
        assertEquals(8 * 60, engine.getWorkingMinutes(CALENDAR, SATURDAY, SATURDAY));
    }

    @Test
    void holidayExceptionOverridesWorkingRule() {
        when(rules.findByCalendarId(CALENDAR)).thenReturn(List.of(rule(DayOfWeek.MONDAY, true, 8, 12)));
        when(exceptions.findByCalendarIdAndDateBetween(eq(CALENDAR), any(), any()))
                .thenReturn(List.of(exception(MONDAY, false)));

        assertFalse(engine.isWorkingDay(CALENDAR, MONDAY));
        assertEquals(0, engine.getWorkingMinutes(CALENDAR, MONDAY, MONDAY));
    }

    private static WorkDayRule rule(DayOfWeek day, boolean working, int startHour, int endHour) {
        WorkDayRule rule = new WorkDayRule();
        rule.setDayOfWeek(day);
        rule.setWorkingDay(working);
        rule.setStartTime(LocalTime.of(startHour, 0));
        rule.setEndTime(LocalTime.of(endHour, 0));
        return rule;
    }

    private static CalendarException exception(LocalDate date, boolean working) {
        CalendarException exception = new CalendarException();
        exception.setDate(date);
        exception.setWorkingDay(working);
        return exception;
    }
}

package com.lorenzodm.librepm.api.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

/**
 * A sprint with its figures: counted from its tasks while it is open, frozen in {@code summary} once closed.
 * Figures are totals of the sprint, never per person.
 */
public record SprintResponse(
        String id,
        String name,
        String goal,
        LocalDate startDate,
        LocalDate endDate,
        Double capacityHours,
        String status,
        String retrospective,
        Instant closedAt,
        int taskCount,
        int doneCount,
        int estimatedMinutes,
        int doneMinutes,
        Map<String, Object> summary
) {}

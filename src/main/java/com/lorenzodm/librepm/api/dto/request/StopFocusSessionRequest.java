package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * What to do with a stopped timer. {@code save} false discards the time; true records an entry with the minutes the
 * person confirmed (the measured time when missing), on {@code entryDate} (the person's local day; today when missing).
 */
public record StopFocusSessionRequest(
        boolean save,
        @Min(1) @Max(1440) Integer durationMinutes,
        String activity,
        @Size(max = 500) String description,
        LocalDate entryDate
) {}

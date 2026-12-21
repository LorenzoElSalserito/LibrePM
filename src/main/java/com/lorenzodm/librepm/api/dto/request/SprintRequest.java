package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Creates or changes a sprint. On a change, null leaves a field as it is and an empty text clears it. */
public record SprintRequest(
        @Size(max = 200) String name,
        @Size(max = 2000) String goal,
        LocalDate startDate,
        LocalDate endDate,
        @PositiveOrZero Double capacityHours,
        @Size(max = 10000) String retrospective
) {}

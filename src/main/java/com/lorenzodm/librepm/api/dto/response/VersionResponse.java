package com.lorenzodm.librepm.api.dto.response;

import java.time.LocalDate;

/** A version with the tasks planned for it, counted live (archived tasks excluded). */
public record VersionResponse(
        String id,
        String name,
        String description,
        LocalDate targetDate,
        String status,
        LocalDate releasedOn,
        int taskCount,
        int doneCount
) {}

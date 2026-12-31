package com.lorenzodm.librepm.api.dto.response;

import org.springframework.lang.Nullable;

import java.time.LocalDate;

/** A version with the tasks planned for it, counted live (archived tasks excluded). */
public record VersionResponse(
        String id,
        String name,
        @Nullable String description,
        @Nullable LocalDate targetDate,
        String status,
        @Nullable LocalDate releasedOn,
        int taskCount,
        int doneCount
) {}

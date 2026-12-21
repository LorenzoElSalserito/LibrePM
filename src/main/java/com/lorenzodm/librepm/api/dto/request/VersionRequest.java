package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** The whole description of a version, on creation and on a change: a missing description or date clears it. */
public record VersionRequest(
        @Size(max = 200) String name,
        @Size(max = 2000) String description,
        LocalDate targetDate
) {}

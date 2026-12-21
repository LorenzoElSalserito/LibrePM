package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * How to resolve a recorded conflict: REMOTE keeps the current version, LOCAL writes the other version back and
 * MANUAL writes {@code mergedState}.
 */
public record ResolveConflictRequest(
        @NotBlank @Pattern(regexp = "LOCAL|REMOTE|MANUAL") String resolution,
        /** Optional merged state JSON when resolution=MANUAL. */
        String mergedState
) {}

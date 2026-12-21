package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.NotBlank;

/** {@code type}: RELATES or DUPLICATES (this task duplicates the target). */
public record CreateTaskRelationRequest(@NotBlank String targetTaskId, @NotBlank String type) {}

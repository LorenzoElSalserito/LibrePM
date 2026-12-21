package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to change a task's status (assigns a different TaskStatus).
 */
public record ChangeTaskStatusRequest(
        @NotBlank(message = "ID stato obbligatorio")
        String statusId
) {}

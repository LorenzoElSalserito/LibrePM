package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(
        @Size(max = 200) String name,
        @Size(max = 5000) String description,
        @Size(max = 20) String color,
        @Size(max = 50) String icon,
        Boolean archived,
        Boolean favorite,
        Boolean timeTrackingEnabled,
        Boolean planningEnabled,
        Boolean financeEnabled,
        Boolean grantsEnabled,
        // For these three, null leaves the value unchanged and an empty string clears it.
        String parentProjectId,
        String status,
        String lifecycleStage,
        // Task types the project offers; null leaves them unchanged, an empty list offers every type
        java.util.List<String> enabledTaskTypes
) {}

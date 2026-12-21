package com.lorenzodm.librepm.api.dto.response;

import java.time.Instant;

/** A running timer: the task it measures and when it started. */
public record FocusSessionResponse(
        String id,
        String taskId,
        String taskTitle,
        String projectId,
        String userId,
        Instant startedAt
) {}

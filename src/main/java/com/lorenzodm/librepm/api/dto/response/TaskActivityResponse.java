package com.lorenzodm.librepm.api.dto.response;

import java.time.Instant;
import java.util.Map;

/** One entry of a task's activity log: who did what, when; {@code details} depends on {@code action}. */
public record TaskActivityResponse(
        String id,
        String action,
        String actorId,
        String actorName,
        Instant at,
        Map<String, Object> details
) {}

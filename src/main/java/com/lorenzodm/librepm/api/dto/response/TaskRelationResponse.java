package com.lorenzodm.librepm.api.dto.response;

import java.time.Instant;

/**
 * A relation seen from one task. {@code direction} is OUTGOING when that task is the source
 * ("duplicates"), INCOMING when it is the target ("duplicated by"); RELATES reads the same both ways.
 */
public record TaskRelationResponse(
        String id,
        String type,
        String direction,
        String taskId,
        String taskTitle,
        String taskType,
        String projectId,
        Instant createdAt
) {}

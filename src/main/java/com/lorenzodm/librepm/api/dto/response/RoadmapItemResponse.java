package com.lorenzodm.librepm.api.dto.response;

import java.time.LocalDate;

/**
 * One entry of the roadmap: a version (on its target or release day), a milestone (a task of type MILESTONE) or an
 * iteration (from its start to its end). {@code start} equals {@code end} for a single day.
 */
public record RoadmapItemResponse(
        String kind,
        String id,
        String projectId,
        String projectName,
        String name,
        LocalDate start,
        LocalDate end,
        String status,
        int taskCount,
        int doneCount
) {}

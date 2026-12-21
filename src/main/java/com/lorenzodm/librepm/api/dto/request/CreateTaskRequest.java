package com.lorenzodm.librepm.api.dto.request;

import com.lorenzodm.librepm.metamodel.generated.TaskSchema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Lorenzo DM
 * @since 0.2.0
 * @version 0.5.0
 */
public record CreateTaskRequest(
        @NotBlank @Size(max = TaskSchema.TITLE_MAX_LENGTH) String title,
        @Size(max = TaskSchema.DESCRIPTION_MAX_LENGTH) String description,
        String statusId,
        String priorityId,
        LocalDate deadline,
        @Size(max = TaskSchema.OWNER_MAX_LENGTH) String owner,
        @Size(max = TaskSchema.NOTES_MAX_LENGTH) String notes,
        String markdownNotes,
        Integer sortOrder,
        String assignedToId,

        // Reminder
        LocalDateTime reminderDate,
        Boolean reminderEnabled,

        // Time Tracking
        Integer estimatedEffort,
        Integer actualEffort,

        // Asset legacy
        @Size(max = 500) String assetPath,
        @Size(max = 100) String assetFileName,
        @Size(max = 50) String assetMimeType,
        Long assetSizeBytes,

        List<String> tagIds,

        // Task type & planning
        String type,
        LocalDateTime plannedStart,
        LocalDateTime plannedFinish,

        // Phase 2 - SUMMARY_TASK hierarchy
        String parentTaskId,

        // Extended fields (PRD-01-FR-006)
        String phaseId,
        String deliverableId,
        String stakeholderId,
        String fundingContext,
        Boolean planningEnabled,
        Boolean financeEnabled,
        LocalDate actualStart,
        LocalDate actualEnd,
        Double estimatedEffortHours,
        Double actualEffortHours,

        // AUTO (moved after its predecessors) or MANUAL (dates kept as set)
        String schedulingMode,

        // Sprint of the task; an empty string puts it back in the backlog
        String sprintId,

        // Version the task is planned for; an empty string removes it
        String versionId,

        // How far along the task is, 0-100
        @Min(0) @Max(100) Integer progress
) {}

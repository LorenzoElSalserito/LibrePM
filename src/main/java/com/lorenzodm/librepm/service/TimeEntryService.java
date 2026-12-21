package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.CreateTimeEntryRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTimeEntryRequest;
import com.lorenzodm.librepm.api.dto.response.EffortDeviationResponse;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TimeEntry;

import java.time.LocalDate;
import java.util.List;

/**
 * The record of time spent on tasks. A task's spent time ({@code actualEffort} in minutes and
 * {@code actualEffortHours}) is the sum of its entries, recomputed on every change.
 */
public interface TimeEntryService {
    /** An entry typed by hand: always {@link TimeEntry.EntryType#MANUAL}. */
    TimeEntry create(String userId, CreateTimeEntryRequest request);
    /** An entry from a stopped timer the person confirmed. */
    TimeEntry createFromTimer(String userId, Task task, LocalDate date, int minutes, String activity, String description);
    /**
     * An entry from a workspace file, attributed to the person importing it. Values the routes would refuse (a date
     * ahead, an unknown kind) are kept or replaced by defaults instead of failing the whole import.
     */
    TimeEntry restore(String userId, Task task, LocalDate date, int minutes, String type, String activity, String description);
    TimeEntry getById(String id);
    TimeEntry update(String id, UpdateTimeEntryRequest request);
    void delete(String id);
    List<TimeEntry> findByTaskId(String taskId);
    List<TimeEntry> findByUserId(String userId);
    List<TimeEntry> findByProjectId(String projectId);
    int getTotalMinutesByTaskId(String taskId);
    EffortDeviationResponse calculateDeviation(String taskId);
    List<EffortDeviationResponse> calculateProjectVariance(String projectId);
}

package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.dto.response.AnalyticsResponse;
import com.lorenzodm.librepm.api.dto.response.FocusHeatmapResponse;
import com.lorenzodm.librepm.api.dto.response.ProjectAnalyticsResponse;
import com.lorenzodm.librepm.api.dto.response.TaskDeviationResponse;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.TimeEntryRepository;
import com.lorenzodm.librepm.service.AnalyticsService;
import com.lorenzodm.librepm.service.PermissionChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements AnalyticsService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TimeEntryRepository timeEntryRepository;
    private final PermissionChecker permissionChecker;

    public AnalyticsServiceImpl(ProjectRepository projectRepository, TaskRepository taskRepository,
                                TimeEntryRepository timeEntryRepository, PermissionChecker permissionChecker) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.timeEntryRepository = timeEntryRepository;
        this.permissionChecker = permissionChecker;
    }

    @Override
    public AnalyticsResponse getEstimatesAnalytics(String userId, String projectId) {
        // Owned and shared projects alike: membership with read permission decides visibility.
        List<Project> candidates = projectId != null && !projectId.isBlank()
                ? projectRepository.findById(projectId).map(List::of).orElse(List.of())
                : projectRepository.findAllByMemberId(userId);
        List<Project> projects = candidates.stream()
                .filter(p -> permissionChecker.hasPermission(userId, p.getId(), "PROJECT_READ"))
                .toList();

        List<Task> allTasks = new ArrayList<>();
        
        // A task without recorded time says nothing about its estimate: counted as done in no time, it would pull every average to -100%.
        for (Project p : projects) {
            allTasks.addAll(taskRepository.findByProjectId(p.getId()).stream()
                    .filter(t -> t.getEstimatedEffort() != null && t.getEstimatedEffort() > 0)
                    .filter(t -> t.getActualEffort() != null && t.getActualEffort() > 0)
                    .toList());
        }

        if (allTasks.isEmpty()) {
            return new AnalyticsResponse(0.0, List.of(), List.of(), List.of());
        }

        List<TaskDeviationResponse> taskDeviations = allTasks.stream()
                .map(this::calculateDeviation)
                .toList();

        // 1. Media Globale
        double globalDeviation = taskDeviations.stream()
                .mapToDouble(TaskDeviationResponse::deviationPercentage)
                .average()
                .orElse(0.0);

        List<ProjectAnalyticsResponse> projectAnalytics = projects.stream()
                .map(p -> calculateProjectAnalytics(p, taskDeviations))
                .filter(pa -> pa.totalTasksWithEstimates() > 0)
                .sorted(Comparator.comparingDouble(ProjectAnalyticsResponse::deviationPercentage).reversed())
                .toList();

        // 3. Top Outliers
        List<TaskDeviationResponse> topUnderestimated = taskDeviations.stream()
                .filter(t -> t.deviationPercentage() > 0) // It took longer
                .sorted(Comparator.comparingDouble(TaskDeviationResponse::deviationPercentage).reversed())
                .limit(5)
                .toList();

        List<TaskDeviationResponse> topOverestimated = taskDeviations.stream()
                .filter(t -> t.deviationPercentage() < 0) // It took less
                .sorted(Comparator.comparingDouble(TaskDeviationResponse::deviationPercentage))
                .limit(5)
                .toList();

        return new AnalyticsResponse(
                globalDeviation,
                projectAnalytics,
                topUnderestimated,
                topOverestimated
        );
    }

    @Override
    public FocusHeatmapResponse getFocusHeatmap(String userId, String projectId, int daysRange) {
        LocalDate since = LocalDate.now().minusDays(daysRange - 1L);
        Set<String> readable = permissionChecker.readableProjects(userId);
        Map<LocalDate, List<TimeEntry>> byDay = timeEntryRepository.findByUserSince(userId, since).stream()
                .filter(e -> e.getTask() != null && e.getTask().getProject() != null)
                .filter(e -> readable.contains(e.getTask().getProject().getId()))
                .filter(e -> projectId == null || projectId.isBlank() || projectId.equals(e.getTask().getProject().getId()))
                .collect(Collectors.groupingBy(TimeEntry::getEntryDate));
        List<FocusHeatmapResponse.DayEntry> entries = byDay.entrySet().stream()
                .map(day -> new FocusHeatmapResponse.DayEntry(day.getKey(), day.getValue().size(),
                        day.getValue().stream().mapToLong(TimeEntry::getDurationMinutes).sum()))
                .sorted(Comparator.comparing(FocusHeatmapResponse.DayEntry::date))
                .toList();
        return new FocusHeatmapResponse(entries);
    }

    private TaskDeviationResponse calculateDeviation(Task t) {
        int estimated = t.getEstimatedEffort();
        int actual = t.getActualEffort();
        
        // Formula: (actual - estimated) / estimated * 100
        // If actual > estimated: positive (underestimated, it took longer)
        // If actual < estimated: negative (overestimated, it took less)
        double deviation = ((double) (actual - estimated) / estimated) * 100.0;

        return new TaskDeviationResponse(
                t.getId(),
                t.getTitle(),
                t.getProject().getId(),
                t.getProject().getName(),
                estimated,
                actual,
                deviation
        );
    }

    private ProjectAnalyticsResponse calculateProjectAnalytics(Project p, List<TaskDeviationResponse> allDeviations) {
        List<TaskDeviationResponse> projectTasks = allDeviations.stream()
                .filter(t -> t.projectId().equals(p.getId()))
                .toList();

        if (projectTasks.isEmpty()) {
            return new ProjectAnalyticsResponse(p.getId(), p.getName(), 0.0, 0, 0, 0);
        }

        double avgDeviation = projectTasks.stream()
                .mapToDouble(TaskDeviationResponse::deviationPercentage)
                .average()
                .orElse(0.0);

        int totalEstimated = projectTasks.stream().mapToInt(TaskDeviationResponse::estimatedMinutes).sum();
        int totalActual = projectTasks.stream().mapToInt(TaskDeviationResponse::actualMinutes).sum();

        return new ProjectAnalyticsResponse(
                p.getId(),
                p.getName(),
                avgDeviation,
                projectTasks.size(),
                totalEstimated,
                totalActual
        );
    }
}

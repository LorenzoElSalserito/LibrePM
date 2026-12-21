package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.response.RoadmapItemResponse;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ProjectVersion;
import com.lorenzodm.librepm.core.entity.Sprint;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.ProjectVersionRepository;
import com.lorenzodm.librepm.repository.SprintRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The roadmap of one project or of every project a person reads: versions, milestones and iterations on their
 * dates. It reads the records where they live and copies nothing.
 */
@Service
@Transactional(readOnly = true)
public class RoadmapService {

    private final ProjectAccess access;
    private final ProjectRepository projects;
    private final ProjectVersionRepository versions;
    private final VersionService versionService;
    private final SprintRepository sprints;
    private final TaskRepository tasks;

    public RoadmapService(ProjectAccess access, ProjectRepository projects, ProjectVersionRepository versions,
                          VersionService versionService, SprintRepository sprints, TaskRepository tasks) {
        this.access = access;
        this.projects = projects;
        this.versions = versions;
        this.versionService = versionService;
        this.sprints = sprints;
        this.tasks = tasks;
    }

    /** Items of {@code projectId}, or of every readable project when it is null, by date (undated last). */
    public List<RoadmapItemResponse> items(String actor, String userId, String projectId) {
        access.requireSelf(actor, userId);
        Set<String> scope;
        if (projectId != null && !projectId.isBlank()) {
            access.require(userId, projectId, "PROJECT_READ");
            scope = Set.of(projectId);
        } else {
            scope = access.readableProjects(userId);
        }
        if (scope.isEmpty()) return List.of();
        Map<String, String> names = projects.findAllById(scope).stream()
                .collect(Collectors.toMap(Project::getId, Project::getName));
        Function<String, String> name = id -> names.getOrDefault(id, "");

        List<RoadmapItemResponse> items = new ArrayList<>();
        List<ProjectVersion> allVersions = versions.findByProjectIdIn(scope);
        Map<String, List<Task>> byVersion = versionService.tasksOf(allVersions);
        for (ProjectVersion v : allVersions) {
            List<Task> list = byVersion.getOrDefault(v.getId(), List.of());
            LocalDate day = v.getReleasedOn() != null ? v.getReleasedOn() : v.getTargetDate();
            items.add(new RoadmapItemResponse("VERSION", v.getId(), v.getProjectId(), name.apply(v.getProjectId()),
                    v.getName(), day, day, v.getStatus().name(), list.size(), VersionService.done(list)));
        }
        for (Task t : tasks.findByProjectIdInAndTypeAndArchivedFalse(scope, Task.Type.MILESTONE)) {
            LocalDate day = t.getPlannedStart() != null ? t.getPlannedStart().toLocalDate() : t.getDeadline();
            boolean done = t.getStatus() != null && t.getStatus().isCompleted();
            String projectOf = t.getProject().getId();
            items.add(new RoadmapItemResponse("MILESTONE", t.getId(), projectOf, name.apply(projectOf), t.getTitle(),
                    day, day, done ? "DONE" : "OPEN", 1, done ? 1 : 0));
        }
        for (Sprint s : sprints.findByProjectIdIn(scope)) {
            items.add(new RoadmapItemResponse("ITERATION", s.getId(), s.getProjectId(), name.apply(s.getProjectId()),
                    s.getName(), s.getStartDate(), s.getEndDate() != null ? s.getEndDate() : s.getStartDate(),
                    s.getStatus().name(), 0, 0));
        }
        items.sort(Comparator.comparing(RoadmapItemResponse::start, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(RoadmapItemResponse::name, String.CASE_INSENSITIVE_ORDER));
        return items;
    }
}

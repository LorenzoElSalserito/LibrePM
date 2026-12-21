package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.VersionRequest;
import com.lorenzodm.librepm.api.dto.response.VersionResponse;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.ProjectVersion;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.repository.ProjectVersionRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Versions of a project. A version goes PLANNED → RELEASED → ARCHIVED; an archived one takes no new tasks. Reading
 * needs access to the project, every change TASK_WRITE.
 */
@Service
@Transactional
public class VersionService {

    private final ProjectVersionRepository versions;
    private final TaskRepository tasks;
    private final ProjectAccess access;

    public VersionService(ProjectVersionRepository versions, TaskRepository tasks, ProjectAccess access) {
        this.versions = versions;
        this.tasks = tasks;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<VersionResponse> list(String userId, String projectId) {
        access.require(userId, projectId, "PROJECT_READ");
        List<ProjectVersion> all = versions.findByProjectIdOrderByCreatedAtAsc(projectId);
        Map<String, List<Task>> byVersion = tasksOf(all);
        return all.stream().map(v -> response(v, byVersion.getOrDefault(v.getId(), List.of()))).toList();
    }

    public VersionResponse create(String userId, String projectId, VersionRequest req) {
        access.require(userId, projectId, "TASK_WRITE");
        requireName(req);
        ProjectVersion version = new ProjectVersion();
        version.setProjectId(projectId);
        apply(version, req);
        return response(versions.save(version));
    }

    public VersionResponse update(String userId, String projectId, String versionId, VersionRequest req) {
        access.require(userId, projectId, "TASK_WRITE");
        ProjectVersion version = get(projectId, versionId);
        if (version.getStatus() == ProjectVersion.Status.ARCHIVED) throw new ConflictException("Una versione archiviata non si modifica");
        requireName(req);
        apply(version, req);
        return response(versions.save(version));
    }

    /** Its tasks keep existing without a version. A released version stays as a record. */
    public void delete(String userId, String projectId, String versionId) {
        access.require(userId, projectId, "TASK_WRITE");
        ProjectVersion version = get(projectId, versionId);
        if (version.getStatus() != ProjectVersion.Status.PLANNED) throw new ConflictException("Una versione rilasciata non si elimina");
        for (Task task : tasks.findByVersionIdIn(List.of(versionId))) task.setVersionId(null);
        versions.delete(version);
    }

    public VersionResponse release(String userId, String projectId, String versionId) {
        access.require(userId, projectId, "TASK_WRITE");
        ProjectVersion version = get(projectId, versionId);
        if (version.getStatus() != ProjectVersion.Status.PLANNED) throw new ConflictException("La versione è già rilasciata");
        version.setStatus(ProjectVersion.Status.RELEASED);
        version.setReleasedOn(LocalDate.now());
        return response(versions.save(version));
    }

    public VersionResponse archive(String userId, String projectId, String versionId) {
        access.require(userId, projectId, "TASK_WRITE");
        ProjectVersion version = get(projectId, versionId);
        if (version.getStatus() != ProjectVersion.Status.RELEASED) throw new ConflictException("Si archivia solo una versione rilasciata");
        version.setStatus(ProjectVersion.Status.ARCHIVED);
        return response(versions.save(version));
    }

    /** Live tasks of each version, archived ones excluded. */
    Map<String, List<Task>> tasksOf(List<ProjectVersion> all) {
        if (all.isEmpty()) return Map.of();
        return tasks.findByVersionIdIn(all.stream().map(ProjectVersion::getId).toList()).stream()
                .filter(task -> !task.isArchived())
                .collect(Collectors.groupingBy(Task::getVersionId));
    }

    static int done(List<Task> list) {
        return (int) list.stream().filter(t -> t.getStatus() != null && t.getStatus().isCompleted()).count();
    }

    private ProjectVersion get(String projectId, String versionId) {
        return versions.findByIdAndProjectId(versionId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Versione non trovata"));
    }

    private static void requireName(VersionRequest req) {
        if (req.name() == null || req.name().isBlank()) throw new BadRequestException("Il nome della versione è obbligatorio");
    }

    private static void apply(ProjectVersion version, VersionRequest req) {
        version.setName(req.name().trim());
        version.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        version.setTargetDate(req.targetDate());
    }

    private VersionResponse response(ProjectVersion version) {
        return response(version, tasksOf(List.of(version)).getOrDefault(version.getId(), List.of()));
    }

    private static VersionResponse response(ProjectVersion v, List<Task> list) {
        return new VersionResponse(v.getId(), v.getName(), v.getDescription(), v.getTargetDate(), v.getStatus().name(),
                v.getReleasedOn(), list.size(), done(list));
    }
}

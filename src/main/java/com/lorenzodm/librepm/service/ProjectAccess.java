package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Asset;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.core.entity.Stakeholder;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.AssetRepository;
import com.lorenzodm.librepm.repository.DeliverableRepository;
import com.lorenzodm.librepm.repository.PhaseRepository;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.StakeholderRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Single gate for project-scoped routes ({@code /api/projects/{projectId}/...}).
 * <p>
 * The project must exist (404), the caller must hold the permission on it (403), and a child resource
 * loaded by id must belong to the project in the URL: a resource of another project is reported as
 * missing (404), so its existence does not leak.
 */
@Service
public class ProjectAccess {

    private final ProjectRepository projects;
    private final PermissionChecker permissions;
    private final PhaseRepository phases;
    private final DeliverableRepository deliverables;
    private final AssetRepository assets;
    private final TaskRepository tasks;
    private final ProjectMemberRepository members;
    private final StakeholderRepository stakeholders;

    public ProjectAccess(ProjectRepository projects, PermissionChecker permissions, PhaseRepository phases,
                         DeliverableRepository deliverables, AssetRepository assets, TaskRepository tasks,
                         ProjectMemberRepository members, StakeholderRepository stakeholders) {
        this.stakeholders = stakeholders;
        this.tasks = tasks;
        this.members = members;
        this.projects = projects;
        this.permissions = permissions;
        this.phases = phases;
        this.deliverables = deliverables;
        this.assets = assets;
    }

    /** Requires {@code permission} on an existing project. */
    public void require(String actor, String projectId, String permission) {
        if (!projects.existsById(projectId)) throw new ResourceNotFoundException("Project not found");
        permissions.requirePermission(actor, projectId, permission);
    }

    /** Requires {@code permission} on the project of an existing task. */
    public void requireOnTask(String actor, String taskId, String permission) {
        Task task = tasks.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        permissions.requirePermission(actor, task.getProject().getId(), permission);
    }

    /** Lists kept per person (their time entries, their assignments) are shown only to that person. */
    public void requireSelf(String actor, String userId) {
        if (actor == null || !actor.equals(userId)) throw new ForbiddenException("Only your own records");
    }

    /**
     * Requires {@code permission} on the project and, for a record someone else wrote (a time entry), that the actor
     * manages the project: its owner or an administrator. A record whose author was removed counts as someone else's.
     */
    public void requireAuthorOrManager(String actor, String projectId, String permission, String authorId) {
        require(actor, projectId, permission);
        if (actor.equals(authorId)) return;
        if (!manages(actor, projectId)) throw new ForbiddenException("Only the author or who manages the project changes this record");
    }

    /** Requires that the actor manages the project and its team: its owner or an administrator. */
    public void requireManager(String actor, String projectId) {
        require(actor, projectId, "PROJECT_READ");
        if (!manages(actor, projectId)) throw new ForbiddenException("Only who manages the project's team sees this");
    }

    /** Whether the actor is the project's owner or an administrator of it. */
    public boolean manages(String actor, String projectId) {
        return members.findByProjectIdAndUserId(projectId, actor)
                .map(m -> m.getRole() == ProjectMember.Role.OWNER || m.getRole() == ProjectMember.Role.ADMIN)
                .orElse(false);
    }

    /** Whether {@code userId} reads the project (e.g. to receive a task's title in a notification). */
    public boolean reads(String userId, String projectId) {
        return permissions.hasPermission(userId, projectId, "PROJECT_READ");
    }

    /** The people of the project who read it: the ones a record of the project may name (see {@link #memberId}). */
    public List<User> readers(String projectId) {
        return members.findByProjectId(projectId).stream().map(ProjectMember::getUser)
                .filter(user -> user != null && reads(user.getId(), projectId)).toList();
    }

    /** Whether {@code userId} holds {@code permission} on the project (e.g. to list its meetings in their calendar). */
    public boolean has(String userId, String projectId, String permission) {
        return permissions.hasPermission(userId, projectId, permission);
    }

    /** The projects whose content {@code actor} reads (see {@link PermissionChecker#readableProjects}). */
    public Set<String> readableProjects(String actor) {
        return permissions.readableProjects(actor);
    }

    /**
     * Whether a person's own record on a task (an assignment, a time entry) may still show that task: only while they
     * read its project. A record without a task carries no project data.
     */
    public Predicate<Task> readableTasks(String actor) {
        Set<String> readable = readableProjects(actor);
        return task -> task == null || (task.getProject() != null && readable.contains(task.getProject().getId()));
    }

    /** Whether {@code actor} can open the task with this id: false for a task deleted since or of a project they do not read. */
    public Predicate<String> opensTask(String actor) {
        Set<String> readable = readableProjects(actor);
        return taskId -> taskId != null && tasks.findById(taskId)
                .map(task -> task.getProject() != null && readable.contains(task.getProject().getId())).orElse(false);
    }

    /** The resource, only if it belongs to {@code projectId}. */
    public <T> T owned(Optional<T> resource, Function<T, String> projectOf, String projectId, String label) {
        return resource.filter(r -> projectId.equals(projectOf.apply(r)))
                .orElseThrow(() -> new ResourceNotFoundException(label + " not found in project"));
    }

    /** A phase id stored on another record: an empty value clears it, otherwise it must be a phase of the project. */
    public String phaseId(Object id, String projectId) {
        return reference(id, "phaseId", phases, p -> p.getProject().getId(), projectId, "Phase");
    }

    /** A deliverable id stored on another record: an empty value clears it, otherwise it must belong to the project. */
    public String deliverableId(Object id, String projectId) {
        return reference(id, "deliverableId", deliverables, d -> d.getProject().getId(), projectId, "Deliverable");
    }

    /**
     * The phase, deliverable and stakeholder a task links to. The editor keeps them as free text, so a value that names
     * no record stays as written; one that names a record of another project is refused (404), never stored. Empty clears.
     */
    public String taskPhase(String value, String projectId) {
        return notOfAnotherProject(value, phases, p -> p.getProject().getId(), projectId, "Phase");
    }

    public String taskDeliverable(String value, String projectId) {
        return notOfAnotherProject(value, deliverables, d -> d.getProject().getId(), projectId, "Deliverable");
    }

    public String taskStakeholder(String value, String projectId) {
        return notOfAnotherProject(value, stakeholders, Stakeholder::getProjectId, projectId, "Stakeholder");
    }

    private <T> String notOfAnotherProject(String value, CrudRepository<T, String> repository, Function<T, String> projectOf,
                                           String projectId, String label) {
        if (value == null || value.isBlank()) return null;
        repository.findById(value).filter(record -> !projectId.equals(projectOf.apply(record))).ifPresent(record -> {
            throw new ResourceNotFoundException(label + " not found in project");
        });
        return value;
    }

    /** An attachment id stored on another record: an empty value clears it, otherwise it must belong to the project. */
    public String assetId(Object id, String projectId) {
        return reference(id, "assetId", assets, ProjectAccess::projectOf, projectId, "Attachment");
    }

    /** A person stored on another record: an empty value clears it, otherwise the person must read the project. */
    public String memberId(Object id, String projectId) {
        if (id == null || id instanceof String text && text.isBlank()) return null;
        String value = RequestValues.text(id, "userId");
        if (!reads(value, projectId)) throw new ResourceNotFoundException("Person not found in project");
        return value;
    }

    /** Older attachments carry their project only through their task. */
    private static String projectOf(Asset asset) {
        if (asset.getProjectId() != null) return asset.getProjectId();
        return asset.getTask() != null && asset.getTask().getProject() != null ? asset.getTask().getProject().getId() : null;
    }

    private <T> String reference(Object id, String field, CrudRepository<T, String> repository,
                                 Function<T, String> projectOf, String projectId, String label) {
        if (id == null || id instanceof String text && text.isBlank()) return null;
        String value = RequestValues.text(id, field);
        owned(repository.findById(value), projectOf, projectId, label);
        return value;
    }
}

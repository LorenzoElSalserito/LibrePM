package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TaskStatus;
import com.lorenzodm.librepm.core.entity.WorkflowTransition;
import com.lorenzodm.librepm.repository.TaskStatusRepository;
import com.lorenzodm.librepm.repository.WorkflowTransitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Declarative workflow (PRD-03, PRD-17): the status changes each task type allows, and the task types each project
 * offers. A type with no transitions changes status freely, as every type did before; a project with no list of
 * types offers every type. {@link Task.Type#TASK} and {@link Task.Type#SUMMARY_TASK} are always offered: a task
 * created without a type, and a parent that sums up its children, always fit.
 */
@Service
public class WorkflowService {

    private final WorkflowTransitionRepository transitions;
    private final TaskStatusRepository statuses;

    public WorkflowService(WorkflowTransitionRepository transitions, TaskStatusRepository statuses) {
        this.transitions = transitions;
        this.statuses = statuses;
    }

    public record Transition(String fromStatusId, String toStatusId) {}

    public List<WorkflowTransition> list() {
        return transitions.findAll();
    }

    /** Replaces the transitions of one type; an empty list leaves the type free again. */
    @Transactional
    public List<WorkflowTransition> replace(String rawType, List<Transition> wanted) {
        Task.Type type = type(rawType);
        Set<Transition> unique = new LinkedHashSet<>(wanted == null ? List.of() : wanted);
        for (Transition t : unique) {
            if (t == null || t.fromStatusId() == null || t.toStatusId() == null || t.fromStatusId().equals(t.toStatusId())
                    || !statuses.existsById(t.fromStatusId()) || !statuses.existsById(t.toStatusId())) {
                throw new BadRequestException("Transizione non valida");
            }
        }
        transitions.deleteAll(transitions.findByTaskType(type));
        transitions.flush();
        List<WorkflowTransition> saved = new ArrayList<>();
        for (Transition t : unique) saved.add(transitions.save(new WorkflowTransition(type, t.fromStatusId(), t.toStatusId())));
        return saved;
    }

    /** Refuses a status change the task's type does not allow. Keeping the same status is always allowed. */
    public void checkTransition(Task.Type taskType, TaskStatus from, TaskStatus to) {
        if (from == null || to == null || from.getId().equals(to.getId())) return;
        Task.Type type = taskType != null ? taskType : Task.Type.TASK;
        if (transitions.existsByTaskType(type)
                && !transitions.existsByTaskTypeAndFromStatusIdAndToStatusId(type, from.getId(), to.getId())) {
            throw new ConflictException("Cambio di stato non previsto per questo tipo: " + from.getName() + " → " + to.getName());
        }
    }

    /** Refuses a type the project does not offer. */
    public void checkTypeEnabled(Project project, Task.Type type) {
        if (type == null || type == Task.Type.TASK || type == Task.Type.SUMMARY_TASK) return;
        List<String> enabled = enabledTypes(project);
        if (!enabled.isEmpty() && !enabled.contains(type.name())) {
            throw new BadRequestException("Tipo non abilitato nel progetto: " + type.name());
        }
    }

    /** The types the project offers; an empty list means every type. */
    public static List<String> enabledTypes(Project project) {
        String raw = project.getEnabledTaskTypes();
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    /** Validates a list of types for storage: null for none (every type), otherwise TASK plus the chosen ones. */
    public static String storedTypes(List<String> requested) {
        if (requested == null || requested.isEmpty()) return null;
        Set<String> types = new LinkedHashSet<>();
        types.add(Task.Type.TASK.name());
        for (String raw : requested) types.add(type(raw).name());
        return String.join(",", types);
    }

    private static Task.Type type(String raw) {
        try {
            return Task.Type.valueOf(raw);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BadRequestException("Tipo di task non valido: " + raw);
        }
    }
}

package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.dto.response.TaskActivityResponse;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Activity log of a task (PRD-03), stored as {@code Task} events in the append-only audit log.
 * Field changes carry the old and new value as shown to people (status and priority names, the
 * assignee's name, the parent's title); a description change records only that it changed.
 */
@Service
public class TaskActivityService {

    private static final String ENTITY = "Task";
    private static final TypeReference<Map<String, Object>> DETAILS = new TypeReference<>() {};

    private final AuditService auditService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public TaskActivityService(AuditService auditService, UserRepository userRepository, ObjectMapper objectMapper) {
        this.auditService = auditService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    /** The tracked fields of a task, in display form. */
    public static Map<String, String> snapshot(Task task) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("title", task.getTitle());
        fields.put("description", task.getDescription());
        fields.put("type", text(task.getType()));
        fields.put("status", task.getStatus() != null ? task.getStatus().getName() : null);
        fields.put("priority", task.getPriority() != null ? task.getPriority().getName() : null);
        fields.put("assignee", name(task.getAssignedTo()));
        fields.put("deadline", text(task.getDeadline()));
        fields.put("plannedStart", text(task.getPlannedStart()));
        fields.put("plannedFinish", text(task.getPlannedFinish()));
        fields.put("schedulingMode", text(task.getSchedulingMode()));
        fields.put("estimatedEffort", text(task.getEstimatedEffort()));
        fields.put("parent", task.getParentTask() != null ? task.getParentTask().getTitle() : null);
        return fields;
    }

    /** One event per tracked field that differs between the two snapshots. */
    public void recordChanges(String taskId, String userId, Map<String, String> before, Map<String, String> after) {
        before.forEach((field, oldValue) -> {
            String newValue = after.get(field);
            if (Objects.equals(oldValue, newValue)) return;
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("field", field);
            if (!"description".equals(field)) {
                details.put("oldValue", oldValue);
                details.put("newValue", newValue);
            }
            record(taskId, userId, "status".equals(field) ? AuditEvent.Action.STATUS_CHANGED : AuditEvent.Action.UPDATED, details);
        });
    }

    public void record(String taskId, String userId, AuditEvent.Action action, Map<String, ?> details) {
        try {
            auditService.log(ENTITY, taskId, action, userId, objectMapper.writeValueAsString(details));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Activity details not serialisable", e);
        }
    }

    /**
     * Newest first. Callers check that the user may read the task; {@code opensTask} tells which other tasks they may
     * open: a relation or blocker with a task they cannot open keeps the event, without that task's title.
     */
    public List<TaskActivityResponse> list(String taskId, Predicate<String> opensTask) {
        List<AuditEvent> events = auditService.getByEntity(ENTITY, taskId);
        Map<String, String> actors = userRepository.findAllById(events.stream()
                        .map(AuditEvent::getUserId).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, TaskActivityService::name));
        return events.stream().map(event -> new TaskActivityResponse(
                event.getId(),
                event.getAction().name(),
                event.getUserId(),
                actors.get(event.getUserId()),
                event.getEventTimestamp(),
                withoutHiddenTitle(parse(event.getDetails()), opensTask))).toList();
    }

    private static Map<String, Object> withoutHiddenTitle(Map<String, Object> details, Predicate<String> opensTask) {
        if (!details.containsKey("taskTitle") || details.get("taskId") instanceof String id && opensTask.test(id)) return details;
        Map<String, Object> shown = new LinkedHashMap<>(details);
        shown.remove("taskTitle");
        return shown;
    }

    private Map<String, Object> parse(String details) {
        if (details == null || details.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(details, DETAILS);
        } catch (JsonProcessingException e) {
            // Older events written by hand: keep them visible without details.
            return Map.of();
        }
    }

    private static String name(User user) {
        if (user == null) return null;
        return user.getDisplayName() != null && !user.getDisplayName().isBlank() ? user.getDisplayName() : user.getUsername();
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}

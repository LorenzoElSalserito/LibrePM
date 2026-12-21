package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.repository.TaskRepository;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Whether someone may see or change a record named only by type and id, as audit events, sync conflicts and the event
 * journal name them. A task and a project follow the project's permissions, a user record only its own person; any
 * other type is refused, so a log never shows what the project routes would hide.
 */
@Component
public class EntityAccess {

    private final PermissionChecker permissions;
    private final TaskRepository tasks;

    public EntityAccess(PermissionChecker permissions, TaskRepository tasks) {
        this.permissions = permissions;
        this.tasks = tasks;
    }

    public boolean canRead(String actor, String entityType, String entityId) {
        return allowed(actor, entityType, entityId, "PROJECT_READ", "PROJECT_READ");
    }

    public boolean canWrite(String actor, String entityType, String entityId) {
        return allowed(actor, entityType, entityId, "TASK_WRITE", "PROJECT_WRITE");
    }

    private boolean allowed(String actor, String entityType, String entityId, String onTask, String onProject) {
        if (actor == null || entityType == null || entityId == null) return false;
        return switch (entityType.toUpperCase(Locale.ROOT)) {
            case "TASK" -> tasks.findById(entityId)
                    .map(task -> permissions.hasPermission(actor, task.getProject().getId(), onTask)).orElse(false);
            case "PROJECT" -> permissions.hasPermission(actor, entityId, onProject);
            case "USER" -> actor.equals(entityId);
            default -> false;
        };
    }
}

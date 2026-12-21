package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.Watcher;
import com.lorenzodm.librepm.repository.GrantCallRepository;
import com.lorenzodm.librepm.repository.ProjectBudgetRepository;
import com.lorenzodm.librepm.repository.ProjectDocumentRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.repository.WatcherRepository;
import com.lorenzodm.librepm.repository.WikiPageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

/**
 * Following an item of a project: whoever reads it may follow it, and hears of each change made by someone else,
 * as long as they still read it.
 */
@Service
@Transactional
public class WatcherService {

    private final WatcherRepository watchers;
    private final PermissionChecker permissions;
    private final NotificationService notifications;
    private final UserRepository users;
    private final TaskRepository tasks;
    private final WikiPageRepository wikiPages;
    private final ProjectDocumentRepository documents;
    private final ProjectBudgetRepository budgets;
    private final GrantCallRepository calls;

    public WatcherService(WatcherRepository watchers, PermissionChecker permissions, NotificationService notifications,
                          UserRepository users, TaskRepository tasks, WikiPageRepository wikiPages,
                          ProjectDocumentRepository documents, ProjectBudgetRepository budgets, GrantCallRepository calls) {
        this.watchers = watchers;
        this.permissions = permissions;
        this.notifications = notifications;
        this.users = users;
        this.tasks = tasks;
        this.wikiPages = wikiPages;
        this.documents = documents;
        this.budgets = budgets;
        this.calls = calls;
    }

    public static Watcher.Kind kind(String name) {
        try {
            return Watcher.Kind.valueOf(name);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ResourceNotFoundException("Elemento non trovato");
        }
    }

    /** Whether {@code actor} follows the item, and how many people do. */
    @Transactional(readOnly = true)
    public Map<String, Object> state(String actor, String projectId, Watcher.Kind kind, String entityId) {
        requireItem(actor, projectId, kind, entityId);
        return Map.of("watching", watchers.findByUserIdAndEntityTypeAndEntityId(actor, kind, entityId).isPresent(),
                "watchers", watchers.findByEntityTypeAndEntityId(kind, entityId).size());
    }

    public Map<String, Object> watch(String actor, String projectId, Watcher.Kind kind, String entityId) {
        requireItem(actor, projectId, kind, entityId);
        if (watchers.findByUserIdAndEntityTypeAndEntityId(actor, kind, entityId).isEmpty()) {
            watchers.save(new Watcher(actor, projectId, kind, entityId));
        }
        return state(actor, projectId, kind, entityId);
    }

    public Map<String, Object> unwatch(String actor, String projectId, Watcher.Kind kind, String entityId) {
        requireItem(actor, projectId, kind, entityId);
        watchers.findByUserIdAndEntityTypeAndEntityId(actor, kind, entityId).ifPresent(watchers::delete);
        return state(actor, projectId, kind, entityId);
    }

    /** {@code actor} changed the item: everyone else who follows it and still reads it hears of it. */
    public void changed(String actor, String projectId, Watcher.Kind kind, String entityId, String subject) {
        var author = users.findById(actor).orElse(null);
        for (Watcher watcher : watchers.findByEntityTypeAndEntityId(kind, entityId)) {
            if (watcher.getUserId().equals(actor) || !reads(watcher.getUserId(), projectId, kind)) continue;
            users.findById(watcher.getUserId()).filter(user -> user.isActive()).ifPresent(user ->
                    notifications.create(user, author, Notification.NotificationType.WATCHED,
                            "\"" + subject + "\" changed", kind.name(), entityId, projectId, subject));
        }
    }

    /** The item is gone: nobody follows it any more. */
    public void removed(Watcher.Kind kind, String entityId) {
        watchers.deleteByEntity(kind, entityId);
    }

    /** A deleted item loses its followers and the notifications that lead to it. */
    public void deleted(Watcher.Kind kind, String entityId) {
        removed(kind, entityId);
        notifications.itemRemoved(kind.name(), entityId);
    }

    public void projectRemoved(String projectId) {
        watchers.deleteByProjectId(projectId);
    }

    private boolean reads(String userId, String projectId, Watcher.Kind kind) {
        return permissions.hasPermission(userId, projectId, "PROJECT_READ")
                && permissions.hasPermission(userId, projectId, kind.readPermission());
    }

    private void requireItem(String actor, String projectId, Watcher.Kind kind, String entityId) {
        permissions.requirePermission(actor, projectId, "PROJECT_READ");
        permissions.requirePermission(actor, projectId, kind.readPermission());
        if (!projectId.equals(projectOf(kind, entityId).orElse(null))) throw new ResourceNotFoundException("Elemento non trovato");
    }

    private Optional<String> projectOf(Watcher.Kind kind, String entityId) {
        return switch (kind) {
            case TASK -> tasks.findById(entityId).map(task -> task.getProject().getId());
            case WIKI_PAGE -> wikiPages.findById(entityId).map(page -> page.getProjectId());
            case DOCUMENT -> documents.findById(entityId).map(document -> document.getProjectId());
            case BUDGET -> budgets.findById(entityId).map(budget -> budget.getProjectId());
            case GRANT_CALL -> calls.findById(entityId).map(call -> call.getProjectId());
        };
    }
}

package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.NotificationPreference;
import com.lorenzodm.librepm.core.entity.User;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface NotificationService {
    /**
     * Notifies {@code recipient} unless they turned this kind off. {@code projectId} (when the event belongs to a
     * project) lets the center filter by it and hides the notification from someone who stops reading the project;
     * {@code subject} is the title of what it is about, which the app words in the reader's language. {@code message}
     * is the fallback text.
     */
    void create(User recipient, User sender, Notification.NotificationType type, String message, String refType,
                String refId, String projectId, String subject);
    /** Whether the person keeps this kind of notification on for the channel; on unless they turned it off. */
    boolean isEnabled(String userId, Notification.NotificationType type, NotificationPreference.Channel channel);
    List<Notification> listUnread(String userId);
    long countUnread(String userId);
    /** The notification center: newest first, only what the person may still see, narrowed by the filters given. */
    Page<Notification> list(String userId, boolean unreadOnly, Collection<Notification.NotificationType> types,
                            String projectId, int page, int size);
    /**
     * The next {@code size} notifications of the center after the one created at {@code at} with id {@code id}, the
     * last one shown: what was removed or arrived since the first page moves nothing. {@code total} counts them all.
     */
    Page<Notification> listAfter(String userId, boolean unreadOnly, Collection<Notification.NotificationType> types,
                                 String projectId, Instant at, String id, int size);
    void setRead(String userId, String notificationId, boolean read);
    void delete(String userId, String notificationId);
    void markAllAsRead(String userId);
    /** A deleted item (a task, a note, a wiki page…) takes with it the notifications that lead to it: they lead nowhere now. */
    void itemRemoved(String referenceType, String referenceId);
    /** A deleted project takes its notifications with it: they name what was in it. */
    void projectRemoved(String projectId);
}

package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.NotificationPreference;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.NotificationPreferenceRepository;
import com.lorenzodm.librepm.repository.NotificationRepository;
import com.lorenzodm.librepm.service.NotificationService;
import com.lorenzodm.librepm.service.PermissionChecker;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    static final int MAX_PAGE = 100;
    /** No project id looks like this: it keeps {@code in :readable} valid when the person reads no project. */
    private static final String NO_PROJECT = "-";
    private static final int SUBJECT_MAX = 255;
    private static final int MESSAGE_MAX = 500;

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final PermissionChecker permissions;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationPreferenceRepository preferenceRepository,
                                   PermissionChecker permissions) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.permissions = permissions;
    }

    @Override
    public void create(User recipient, User sender, Notification.NotificationType type, String message, String refType,
                       String refId, String projectId, String subject) {
        if (!isEnabled(recipient.getId(), type, NotificationPreference.Channel.IN_APP)) return;
        // Changes to a followed item while its notice is still unread refresh that notice instead of piling up.
        Notification notification = type == Notification.NotificationType.WATCHED && refId != null
                ? notificationRepository.findFirstByRecipientIdAndTypeAndReferenceTypeAndReferenceIdAndReadFalse(
                        recipient.getId(), type, refType, refId).orElseGet(Notification::new)
                : new Notification();
        notification.setCreatedAt(Instant.now());
        notification.setRecipient(recipient);
        notification.setSender(sender);
        notification.setType(type);
        notification.setMessage(message.length() <= MESSAGE_MAX ? message : message.substring(0, MESSAGE_MAX - 1) + "…");
        notification.setReferenceType(refType);
        notification.setReferenceId(refId);
        notification.setProjectId(projectId);
        notification.setSubject(subject == null || subject.length() <= SUBJECT_MAX ? subject : subject.substring(0, SUBJECT_MAX));
        notificationRepository.save(notification);
    }

    @Override
    public boolean isEnabled(String userId, Notification.NotificationType type, NotificationPreference.Channel channel) {
        return preferenceRepository.findByUserIdAndEventTypeAndChannel(userId, type.name(), channel)
                .map(NotificationPreference::isEnabled).orElse(true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> listUnread(String userId) {
        return list(userId, true, null, null, 0, MAX_PAGE).getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(String userId) {
        return list(userId, true, null, null, 0, 1).getTotalElements();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Notification> list(String userId, boolean unreadOnly, Collection<Notification.NotificationType> types,
                                   String projectId, int page, int size) {
        Set<String> readable = new HashSet<>(permissions.readableProjects(userId));
        readable.add(NO_PROJECT);
        boolean anyType = types == null || types.isEmpty();
        return notificationRepository.findVisible(userId, readable, unreadOnly, anyType,
                anyType ? Set.of(Notification.NotificationType.MENTION) : types, blankToNull(projectId),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Notification> listAfter(String userId, boolean unreadOnly, Collection<Notification.NotificationType> types,
                                        String projectId, Instant at, String id, int size) {
        Set<String> readable = new HashSet<>(permissions.readableProjects(userId));
        readable.add(NO_PROJECT);
        boolean anyType = types == null || types.isEmpty();
        Collection<Notification.NotificationType> kinds = anyType ? Set.of(Notification.NotificationType.MENTION) : types;
        int limit = Math.min(Math.max(size, 1), MAX_PAGE);
        List<Notification> next = notificationRepository.findVisibleAfter(userId, readable, unreadOnly, anyType, kinds,
                blankToNull(projectId), at, id, PageRequest.of(0, limit));
        long total = notificationRepository.findVisible(userId, readable, unreadOnly, anyType, kinds, blankToNull(projectId),
                PageRequest.of(0, 1)).getTotalElements();
        return new PageImpl<>(next, PageRequest.of(0, limit), total);
    }

    @Override
    public void setRead(String userId, String notificationId, boolean read) {
        own(userId, notificationId).setRead(read);
    }

    @Override
    public void delete(String userId, String notificationId) {
        notificationRepository.delete(own(userId, notificationId));
    }

    @Override
    public void markAllAsRead(String userId) {
        notificationRepository.markAllRead(userId);
    }

    @Override
    public void itemRemoved(String referenceType, String referenceId) {
        notificationRepository.deleteByReference(referenceType, referenceId);
    }

    @Override
    public void projectRemoved(String projectId) {
        notificationRepository.deleteByProjectId(projectId);
    }

    private Notification own(String userId, String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notifica non trovata"));
        if (!notification.getRecipient().getId().equals(userId)) {
            throw new ForbiddenException("Non puoi gestire le notifiche di altri utenti");
        }
        return notification;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}

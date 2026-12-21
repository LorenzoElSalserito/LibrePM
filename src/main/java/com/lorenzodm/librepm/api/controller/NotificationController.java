package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.response.NotificationResponse;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.mapper.NotificationMapper;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The person's own notifications: every route acts only on the caller's. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationMapper notificationMapper;

    public NotificationController(NotificationService notificationService, NotificationMapper notificationMapper) {
        this.notificationService = notificationService;
        this.notificationMapper = notificationMapper;
    }

    /**
     * The notification center: {@code types} and {@code projectId} narrow it, {@code unread} keeps the unread only.
     * {@code after} and {@code afterId} (the creation time and id of the last notification shown) ask for the ones
     * after it, in place of {@code page}.
     */
    @GetMapping
    public Map<String, Object> list(@CurrentUser String userId,
                                    @RequestParam(defaultValue = "false") boolean unread,
                                    @RequestParam(required = false) List<String> types,
                                    @RequestParam(required = false) String projectId,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "50") int size,
                                    @RequestParam(required = false) Instant after,
                                    @RequestParam(required = false) String afterId) {
        if ((after == null) != (afterId == null)) throw new BadRequestException("after and afterId go together");
        Page<Notification> found = after == null
                ? notificationService.list(userId, unread, types(types), projectId, page, size)
                : notificationService.listAfter(userId, unread, types(types), projectId, after, afterId, size);
        return Map.of("items", found.getContent().stream().map(notificationMapper::toResponse).toList(),
                "total", found.getTotalElements(), "page", found.getNumber(), "size", found.getSize());
    }

    @GetMapping("/unread")
    public List<NotificationResponse> listUnread(@CurrentUser String userId) {
        return notificationService.listUnread(userId).stream().map(notificationMapper::toResponse).toList();
    }

    @GetMapping("/count")
    public ResponseEntity<Long> countUnread(@CurrentUser String userId) {
        return ResponseEntity.ok(notificationService.countUnread(userId));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markAsRead(@CurrentUser String userId, @PathVariable String id) {
        notificationService.setRead(userId, id, true);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/unread")
    public ResponseEntity<Void> markAsUnread(@CurrentUser String userId, @PathVariable String id) {
        notificationService.setRead(userId, id, false);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@CurrentUser String userId, @PathVariable String id) {
        notificationService.delete(userId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(@CurrentUser String userId) {
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok().build();
    }

    private static List<Notification.NotificationType> types(List<String> names) {
        if (names == null) return null;
        List<Notification.NotificationType> types = new ArrayList<>();
        for (String name : names) {
            if (name == null || name.isBlank()) continue;
            try {
                types.add(Notification.NotificationType.valueOf(name.trim()));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Tipo di notifica sconosciuto: " + name);
            }
        }
        return types;
    }
}

package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.response.ReminderResponse;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.NotificationPreference;
import com.lorenzodm.librepm.core.entity.ObligationRecord;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.ObligationRecordRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Task and obligation reminders. The desktop app asks for the due ones every minute; each is handed out once (its
 * task's reminder is switched off, its obligation remembers the deadline it was reminded for) and leaves an in-app
 * notification, unless the person turned those off. Reminders in projects the person no longer reads are not shown.
 * <p>
 * An obligation reminds its responsible person, or the project owner when nobody is responsible, from the given
 * number of days before its deadline until it is completed or reminded.
 */
@Service
@Transactional
public class ReminderService {

    private final TaskRepository tasks;
    private final ObligationRecordRepository obligations;
    private final ProjectRepository projects;
    private final UserRepository users;
    private final ProjectAccess access;
    private final NotificationService notifications;

    public ReminderService(TaskRepository tasks, ObligationRecordRepository obligations, ProjectRepository projects,
                           UserRepository users, ProjectAccess access, NotificationService notifications) {
        this.tasks = tasks;
        this.obligations = obligations;
        this.projects = projects;
        this.users = users;
        this.access = access;
        this.notifications = notifications;
    }

    public List<ReminderResponse> fireDue(String actor, String userId) {
        access.requireSelf(actor, userId);
        User user = users.findById(userId).orElse(null);
        if (user == null) return List.of();
        Set<String> readable = access.readableProjects(userId);
        boolean inApp = notifications.isEnabled(userId, Notification.NotificationType.DEADLINE_APPROACHING, NotificationPreference.Channel.IN_APP);
        boolean desktop = notifications.isEnabled(userId, Notification.NotificationType.DEADLINE_APPROACHING, NotificationPreference.Channel.DESKTOP);
        List<ReminderResponse> due = new ArrayList<>();
        for (Task task : tasks.findDueReminders(userId, LocalDateTime.now())) {
            task.setReminderEnabled(false);
            boolean completed = task.getStatus() != null && task.getStatus().isCompleted();
            if (completed || !readable.contains(task.getProject().getId())) continue;
            notifications.create(user, null, Notification.NotificationType.DEADLINE_APPROACHING,
                    "Promemoria: " + task.getTitle(), "TASK", task.getId(), task.getProject().getId(), task.getTitle());
            due.add(new ReminderResponse(task.getId(), task.getProject().getId(), task.getTitle(), task.getReminderDate(),
                    inApp, desktop, null, null));
        }
        LocalDate today = LocalDate.now();
        for (ObligationRecord obligation : obligations.findAwaitingReminder()) {
            LocalDate from = obligation.getDeadline().minusDays(obligation.getRemindDaysBefore());
            if (from.isAfter(today) || !userId.equals(recipient(obligation)) || !readable.contains(obligation.getProjectId())) continue;
            obligation.setRemindedFor(obligation.getDeadline());
            notifications.create(user, null, Notification.NotificationType.DEADLINE_APPROACHING,
                    "Promemoria: " + obligation.getTitle(), "OBLIGATIONS", obligation.getProjectId(), obligation.getProjectId(),
                    obligation.getTitle());
            due.add(new ReminderResponse(null, obligation.getProjectId(), obligation.getTitle(), from.atStartOfDay(),
                    inApp, desktop, obligation.getId(), obligation.getDeadline()));
        }
        return due;
    }

    /** The person responsible while they can still read the project; otherwise, as when nobody is named, the owner. */
    private String recipient(ObligationRecord obligation) {
        String responsible = obligation.getResponsibleUserId();
        if (responsible != null && access.reads(responsible, obligation.getProjectId())) return responsible;
        return projects.findById(obligation.getProjectId()).map(p -> p.getOwner() != null ? p.getOwner().getId() : null).orElse(null);
    }
}

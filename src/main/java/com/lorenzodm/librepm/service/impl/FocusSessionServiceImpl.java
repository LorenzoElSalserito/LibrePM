package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.dto.request.StopFocusSessionRequest;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.FocusSession;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.FocusSessionRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.service.FocusSessionService;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.TimeEntryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

@Service
@Transactional
public class FocusSessionServiceImpl implements FocusSessionService {

    private static final String WRITE = "TIME_ENTRY_WRITE";

    private final FocusSessionRepository sessions;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final ProjectAccess access;
    private final TimeEntryService timeEntries;

    public FocusSessionServiceImpl(FocusSessionRepository sessions, TaskRepository tasks, UserRepository users,
                                   ProjectAccess access, TimeEntryService timeEntries) {
        this.sessions = sessions;
        this.tasks = tasks;
        this.users = users;
        this.access = access;
        this.timeEntries = timeEntries;
    }

    @Override
    public FocusSession start(String actor, String userId, String taskId) {
        access.requireSelf(actor, userId);
        access.requireOnTask(actor, taskId, WRITE);
        // A timer left on a task the person no longer reads can neither be shown nor stopped: it is dropped unsaved.
        Predicate<Task> readable = access.readableTasks(userId);
        for (FocusSession running : runningOf(userId)) {
            if (readable.test(running.getTask())) throw new ConflictException("A timer is already running: stop it first");
            sessions.delete(running);
        }
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Task task = tasks.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        return sessions.save(new FocusSession(task, user));
    }

    @Override
    public Optional<TimeEntry> stop(String actor, String userId, String sessionId, StopFocusSessionRequest req) {
        access.requireSelf(actor, userId);
        FocusSession session = sessions.findById(sessionId)
                .filter(s -> s.getUser() != null && userId.equals(s.getUser().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Timer not found"));
        Optional<TimeEntry> saved = Optional.empty();
        if (req != null && req.save()) {
            Task task = session.getTask();
            access.requireOnTask(actor, task.getId(), WRITE);
            int measured = (int) Math.max(1, Math.round(Duration.between(session.getStartedAt(), Instant.now()).toSeconds() / 60.0));
            int minutes = req.durationMinutes() != null ? req.durationMinutes() : Math.min(measured, 24 * 60);
            LocalDate day = req.entryDate() != null ? req.entryDate() : LocalDate.now();
            saved = Optional.of(timeEntries.createFromTimer(actor, task, day, minutes, req.activity(), req.description()));
        }
        sessions.delete(session);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FocusSession> running(String actor, String userId) {
        access.requireSelf(actor, userId);
        Predicate<Task> readable = access.readableTasks(userId);
        return runningOf(userId).stream().filter(s -> readable.test(s.getTask())).toList();
    }

    private List<FocusSession> runningOf(String userId) {
        return sessions.findByUserIdOrderByStartedAtDesc(userId).stream().filter(s -> s.getEndedAt() == null).toList();
    }
}

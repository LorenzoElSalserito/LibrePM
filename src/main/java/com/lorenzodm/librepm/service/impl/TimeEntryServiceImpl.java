package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.dto.request.CreateTimeEntryRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTimeEntryRequest;
import com.lorenzodm.librepm.api.dto.response.EffortDeviationResponse;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.TimeEntryRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.service.TimeEntryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class TimeEntryServiceImpl implements TimeEntryService {

    private static final Logger log = LoggerFactory.getLogger(TimeEntryServiceImpl.class);
    private static final int MAX_MINUTES = 24 * 60;
    private final TimeEntryRepository timeEntryRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TimeEntryServiceImpl(
            TimeEntryRepository timeEntryRepository,
            TaskRepository taskRepository,
            UserRepository userRepository) {
        this.timeEntryRepository = timeEntryRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Override
    public TimeEntry create(String userId, CreateTimeEntryRequest request) {
        Task task = taskRepository.findById(request.taskId())
                .orElseThrow(() -> new ResourceNotFoundException("Task non trovato: " + request.taskId()));
        return record(userId, task, request.entryDate(), request.durationMinutes(), TimeEntry.EntryType.MANUAL,
                request.activity(), request.description());
    }

    @Override
    public TimeEntry createFromTimer(String userId, Task task, LocalDate date, int minutes, String activity, String description) {
        if (minutes < 1 || minutes > MAX_MINUTES) throw new BadRequestException("Una registrazione dura da 1 minuto a 24 ore");
        return record(userId, task, date, minutes, TimeEntry.EntryType.TIMER, activity, description);
    }

    @Override
    public TimeEntry restore(String userId, Task task, LocalDate date, int minutes, String type, String activity, String description) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utente non trovato: " + userId));
        TimeEntry entry = new TimeEntry();
        entry.setTask(task);
        entry.setUser(user);
        entry.setEntryDate(date);
        entry.setDurationMinutes(Math.max(1, Math.min(minutes, MAX_MINUTES)));
        entry.setType("TIMER".equalsIgnoreCase(type) ? TimeEntry.EntryType.TIMER : TimeEntry.EntryType.MANUAL);
        TimeEntry.Activity kind;
        try {
            kind = activity(activity, TimeEntry.Activity.WORK);
        } catch (BadRequestException unknown) {
            kind = TimeEntry.Activity.OTHER;
        }
        entry.setActivity(kind);
        entry.setDescription(description == null || description.isBlank() ? null
                : description.trim().substring(0, Math.min(description.trim().length(), 500)));
        TimeEntry saved = timeEntryRepository.save(entry);
        updateTaskActualEffort(task);
        return saved;
    }

    private TimeEntry record(String userId, Task task, LocalDate date, int minutes, TimeEntry.EntryType type,
                             String activity, String description) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utente non trovato: " + userId));
        TimeEntry entry = new TimeEntry();
        entry.setTask(task);
        entry.setUser(user);
        entry.setEntryDate(requireDate(date));
        entry.setDurationMinutes(minutes);
        entry.setType(type);
        entry.setActivity(activity(activity, TimeEntry.Activity.WORK));
        entry.setDescription(blankToNull(description));
        TimeEntry saved = timeEntryRepository.save(entry);
        updateTaskActualEffort(task);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public TimeEntry getById(String id) {
        return timeEntryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Time entry non trovata: " + id));
    }

    @Override
    public TimeEntry update(String id, UpdateTimeEntryRequest request) {
        log.debug("Aggiornamento time entry: {}", id);
        TimeEntry entry = getById(id);

        if (request.entryDate() != null) entry.setEntryDate(request.entryDate());
        if (request.durationMinutes() != null) entry.setDurationMinutes(request.durationMinutes());
        if (request.activity() != null) entry.setActivity(activity(request.activity(), entry.getActivity()));
        if (request.description() != null) entry.setDescription(blankToNull(request.description()));

        TimeEntry saved = timeEntryRepository.save(entry);

        // Recalculate actual effort
        updateTaskActualEffort(entry.getTask());

        return saved;
    }

    @Override
    public void delete(String id) {
        log.debug("Eliminazione time entry: {}", id);
        TimeEntry entry = getById(id);
        Task task = entry.getTask();
        timeEntryRepository.delete(entry);
        updateTaskActualEffort(task);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimeEntry> findByTaskId(String taskId) {
        return timeEntryRepository.findActiveByTaskId(taskId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimeEntry> findByUserId(String userId) {
        return timeEntryRepository.findActiveByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimeEntry> findByProjectId(String projectId) {
        return timeEntryRepository.findByProjectId(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public int getTotalMinutesByTaskId(String taskId) {
        return timeEntryRepository.sumDurationByTaskId(taskId);
    }

    @Override
    @Transactional(readOnly = true)
    public EffortDeviationResponse calculateDeviation(String taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task non trovato: " + taskId));

        int actualMinutes = timeEntryRepository.sumDurationByTaskId(taskId);
        Integer estimatedMinutes = task.getEstimatedEffort();

        int deviationMinutes = 0;
        double deviationPercentage = 0.0;

        if (estimatedMinutes != null && estimatedMinutes > 0) {
            deviationMinutes = actualMinutes - estimatedMinutes;
            deviationPercentage = ((double) deviationMinutes / estimatedMinutes) * 100.0;
        }

        return new EffortDeviationResponse(
                taskId,
                task.getTitle(),
                estimatedMinutes,
                actualMinutes,
                deviationMinutes,
                Math.round(deviationPercentage * 100.0) / 100.0
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<EffortDeviationResponse> calculateProjectVariance(String projectId) {
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        return tasks.stream()
                .filter(t -> t.getEstimatedEffort() != null && t.getEstimatedEffort() > 0)
                .map(t -> calculateDeviation(t.getId()))
                .toList();
    }

    /** The entries are the record: both spent-time fields of the task follow their sum. */
    private void updateTaskActualEffort(Task task) {
        int totalMinutes = timeEntryRepository.sumDurationByTaskId(task.getId());
        task.setActualEffort(totalMinutes);
        task.setActualEffortHours(totalMinutes == 0 ? null : Math.round(totalMinutes / 60.0 * 100) / 100.0);
        taskRepository.save(task);
    }

    private static LocalDate requireDate(LocalDate date) {
        if (date == null) throw new BadRequestException("Data registrazione obbligatoria");
        return date;
    }

    private static TimeEntry.Activity activity(String value, TimeEntry.Activity fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return TimeEntry.Activity.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Tipo di attività non valido: " + value);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

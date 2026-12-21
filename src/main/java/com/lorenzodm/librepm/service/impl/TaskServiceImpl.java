package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.WatcherService;
import com.lorenzodm.librepm.service.CodeRepositoryService;
import com.lorenzodm.librepm.core.entity.Watcher;
import com.lorenzodm.librepm.service.MeetingCleanup;
import com.lorenzodm.librepm.core.entity.ProjectVersion;
import com.lorenzodm.librepm.core.entity.Sprint;
import com.lorenzodm.librepm.repository.ProjectVersionRepository;
import com.lorenzodm.librepm.repository.SprintRepository;
import com.lorenzodm.librepm.service.WorkflowService;

import com.lorenzodm.librepm.api.dto.request.CreateTaskRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTaskRequest;
import com.lorenzodm.librepm.api.dto.request.ChangeTaskStatusRequest;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.service.IdempotentOperationService;
import com.lorenzodm.librepm.service.PermissionChecker;
import com.lorenzodm.librepm.api.exception.OwnershipViolationException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.core.entity.Tag;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TaskPriority;
import com.lorenzodm.librepm.core.entity.TaskStatus;
import com.lorenzodm.librepm.core.entity.TaskStatusHistory;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TagRepository;
import com.lorenzodm.librepm.repository.TaskPriorityRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.TimeEntryRepository;
import com.lorenzodm.librepm.repository.TaskStatusHistoryRepository;
import com.lorenzodm.librepm.repository.TaskStatusRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.service.AuditService;
import com.lorenzodm.librepm.service.TaskActivityService;
import com.lorenzodm.librepm.service.NotificationService;
import com.lorenzodm.librepm.service.PlanningEngine;
import com.lorenzodm.librepm.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lorenzodm.librepm.service.events.ActivityEvent;
import com.lorenzodm.librepm.service.plugin.Plugins;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Task Service Implementation v0.5.0
 *
 * Supporta:
 * - Tag multipli
 * - Markdown notes
 * - Reminder
 * - Time Tracking (estimated/actual minutes)
 * - Calendar & Resource View (type, scheduledStart/End)
 * - Dependencies (Blockers)
 * - Context Aware Visibility (Owner vs Member)
 * - Notifiche Assegnazione (v0.5.3)
 * - Planning Engine Integration (PRD-08)
 */
@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskServiceImpl.class);

    private final IdempotentOperationService idempotency;
    private final PermissionChecker permissionChecker;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final NotificationService notificationService;
    private final TaskStatusRepository taskStatusRepository;
    private final TaskPriorityRepository taskPriorityRepository;
    private final PlanningEngine planningEngine;
    private final AuditService auditService;
    private final TaskStatusHistoryRepository taskStatusHistoryRepository;
    private final TaskActivityService activity;
    private final WorkflowService workflow;
    private final SprintRepository sprintRepository;
    private final ProjectVersionRepository versionRepository;
    private final TimeEntryRepository timeEntryRepository;
    private final MeetingCleanup meetings;
    private final WatcherService watchers;
    private final CodeRepositoryService code;
    private final ApplicationEventPublisher events;
    private final Plugins plugins;
    private final ProjectAccess access;

    public TaskServiceImpl(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TagRepository tagRepository,
            ProjectMemberRepository projectMemberRepository,
            NotificationService notificationService,
            TaskStatusRepository taskStatusRepository,
            TaskPriorityRepository taskPriorityRepository,
            PlanningEngine planningEngine,
            AuditService auditService,
            TaskStatusHistoryRepository taskStatusHistoryRepository,
            IdempotentOperationService idempotency, PermissionChecker permissionChecker,
            TaskActivityService activity,
            WorkflowService workflow,
            SprintRepository sprintRepository,
            ProjectVersionRepository versionRepository,
            TimeEntryRepository timeEntryRepository,
            MeetingCleanup meetings,
            WatcherService watchers,
            CodeRepositoryService code,
            ApplicationEventPublisher events,
            Plugins plugins,
            ProjectAccess access
    ) {
        this.access = access;
        this.events = events;
        this.plugins = plugins;
        this.watchers = watchers;
        this.code = code;
        this.timeEntryRepository = timeEntryRepository;
        this.meetings = meetings;
        this.activity = activity;
        this.workflow = workflow;
        this.sprintRepository = sprintRepository;
        this.versionRepository = versionRepository;
        this.idempotency = idempotency;
        this.permissionChecker = permissionChecker;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.tagRepository = tagRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.notificationService = notificationService;
        this.taskStatusRepository = taskStatusRepository;
        this.taskPriorityRepository = taskPriorityRepository;
        this.planningEngine = planningEngine;
        this.auditService = auditService;
        this.taskStatusHistoryRepository = taskStatusHistoryRepository;
    }

    @Override
    public Task create(String userId, String projectId, CreateTaskRequest req) {
        return create(userId, projectId, req, null);
    }

    @Override
    public Task create(String userId, String projectId, CreateTaskRequest req, String idempotencyKey) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        getProjectAccess(userId, projectId);
        return idempotency.execute(userId, "TASK_CREATE", projectId, idempotencyKey, idempotency.hash(req),
                () -> createTask(userId, projectId, req), id -> getOwned(userId, projectId, id), Task::getId);
    }

    private Task createTask(String userId, String projectId, CreateTaskRequest req) {
        log.debug("Creating task for user {} in project {}", userId, projectId);

        Project project = getProjectAccess(userId, projectId);
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User non trovato"));

        Task t = new Task();
        t.setTitle(req.title());
        t.setDescription(req.description());

        // Status entity lookup
        if (req.statusId() != null && !req.statusId().isBlank()) {
            TaskStatus status = taskStatusRepository.findById(req.statusId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stato non trovato: " + req.statusId()));
            t.setStatus(status);
        } else {
            // Default to TODO
            taskStatusRepository.findByNameIgnoreCase("TODO").ifPresent(t::setStatus);
        }

        // Priority entity lookup
        if (req.priorityId() != null && !req.priorityId().isBlank()) {
            TaskPriority priority = taskPriorityRepository.findById(req.priorityId())
                    .orElseThrow(() -> new ResourceNotFoundException("Priorità non trovata: " + req.priorityId()));
            t.setPriority(priority);
        } else {
            // Default to MEDIUM
            taskPriorityRepository.findByNameIgnoreCase("MEDIUM").ifPresent(t::setPriority);
        }

        t.setDeadline(req.deadline());
        t.setOwner(req.owner());
        t.setNotes(req.notes());
        t.setMarkdownNotes(req.markdownNotes());

        // Without an explicit position a new task goes after the others, so a reordered list keeps its order.
        t.setSortOrder(req.sortOrder() != null ? req.sortOrder() : taskRepository.maxSortOrder(project.getId()) + 1);

        t.setArchived(false);

        // Reminder
        t.setReminderDate(req.reminderDate());
        t.setReminderEnabled(req.reminderEnabled() != null && req.reminderEnabled());

        // Time Tracking
        t.setEstimatedEffort(req.estimatedEffort());
        if (req.actualEffort() != null) {
            t.setActualEffort(req.actualEffort());
        }

        // Task type & planning
        if (req.type() != null) {
            t.setType(parseType(req.type()));
            workflow.checkTypeEnabled(project, t.getType());
        }
        if (req.schedulingMode() != null) t.setSchedulingMode(parseSchedulingMode(req.schedulingMode()));
        if (req.sprintId() != null && !req.sprintId().isBlank()) t.setSprintId(openSprint(projectId, req.sprintId()).getId());
        if (req.versionId() != null && !req.versionId().isBlank()) t.setVersionId(openVersion(projectId, req.versionId()).getId());
        t.setPlannedStart(req.plannedStart());
        t.setPlannedFinish(req.plannedFinish());

        // Auto-calculate effort from dates if not provided
        if (t.getEstimatedEffort() == null && t.getPlannedStart() != null && t.getPlannedFinish() != null) {
            t.setEstimatedEffort(calculateEffortFromDates(t.getPlannedStart(), t.getPlannedFinish()));
        }

        // Parent task (SUMMARY_TASK hierarchy)
        if (req.parentTaskId() != null && !req.parentTaskId().isBlank()) {
            Task parent = taskRepository.findByIdAndProjectId(req.parentTaskId(), projectId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent task non trovato: " + req.parentTaskId()));
            t.setParentTask(parent);
        }

        // Extended fields (PRD-01-FR-006)
        // Linked records: an id of another project is refused (404), never stored.
        t.setPhaseId(access.taskPhase(req.phaseId(), projectId));
        t.setDeliverableId(access.taskDeliverable(req.deliverableId(), projectId));
        t.setStakeholderId(access.taskStakeholder(req.stakeholderId(), projectId));
        t.setFundingContext(req.fundingContext());
        if (req.planningEnabled() != null) t.setPlanningEnabled(req.planningEnabled());
        if (req.financeEnabled() != null) t.setFinanceEnabled(req.financeEnabled());
        t.setActualStart(req.actualStart());
        t.setActualEnd(req.actualEnd());
        t.setEstimatedEffortHours(req.estimatedEffortHours());
        t.setActualEffortHours(req.actualEffortHours());
        t.setProgress(req.progress());

        // Asset legacy
        t.setAssetPath(req.assetPath());
        t.setAssetFileName(req.assetFileName());
        t.setAssetMimeType(req.assetMimeType());
        t.setAssetSizeBytes(req.assetSizeBytes());

        t.setProject(project);

        // Assigned user
        if (req.assignedToId() != null && !req.assignedToId().isBlank()) {
            validateAssignee(projectId, req.assignedToId());
            User assigned = userRepository.findById(req.assignedToId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assigned user non trovato: " + req.assignedToId()));
            t.setAssignedTo(assigned);
        }

        // Save to generate ID
        t = taskRepository.save(t);

        // Send notification after save (so we have the task ID)
        if (t.getAssignedTo() != null && !t.getAssignedTo().getId().equals(userId)) {
            notificationService.create(
                    t.getAssignedTo(),
                    creator,
                    Notification.NotificationType.TASK_ASSIGNED,
                    "Ti è stato assegnato un nuovo task: " + t.getTitle(),
                    "TASK",
                    t.getId(),
                    t.getProject().getId(),
                    t.getTitle()
            );
        }

        // Tag (v0.2.0)
        if (req.tagIds() != null && !req.tagIds().isEmpty()) {
            Set<Tag> tags = loadTagsForUser(userId, req.tagIds(), Set.of());
            tags.forEach(t::addTag);
            t = taskRepository.save(t);
        }

        // Trigger Planning Engine if dates or parent set
        if (t.getPlannedStart() != null || t.getParentTask() != null) {
            planningEngine.recalculatePlan(projectId);
        }

        // Audit: task created
        auditService.log("Task", t.getId(), AuditEvent.Action.CREATED, userId,
                "{\"title\":\"" + escapeJson(t.getTitle()) + "\",\"projectId\":\"" + projectId + "\"}");
        events.publishEvent(new ActivityEvent(ActivityEvent.TASK_CREATED, projectId, t.getId()));

        return t;
    }

    @Override
    @Transactional(readOnly = true)
    public Task getOwned(String userId, String projectId, String taskId) {
        Project project = getProjectAccess(userId, projectId);

        return taskRepository.findByIdAndProjectId(taskId, project.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Task non trovato: " + taskId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> listOwned(String userId, String projectId, String status, String priority, String search, boolean includeArchived) {
        Project project = getProjectAccess(userId, projectId);
        
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro"));
        
        boolean isOwnerOrAdmin = member.getRole() == ProjectMember.Role.OWNER || member.getRole() == ProjectMember.Role.ADMIN;
        
        List<Task> tasks;

        if (!includeArchived) {
            String st = (status != null && !status.isBlank()) ? status : null;
            String pr = (priority != null && !priority.isBlank()) ? priority : null;
            String se = (search != null && !search.isBlank()) ? search : null;
            tasks = taskRepository.findWithFilters(project.getId(), st, pr, se);
        } else {
            if (search != null && !search.isBlank()) {
                tasks = taskRepository.searchByTitleOrDescription(project.getId(), search);
            } else if (status != null && !status.isBlank()) {
                tasks = taskRepository.findByProjectIdAndStatusName(project.getId(), status);
            } else if (priority != null && !priority.isBlank()) {
                tasks = taskRepository.findByProjectIdAndPriorityName(project.getId(), priority);
            } else {
                tasks = taskRepository.findByProjectId(project.getId());
            }
        }

        // The order the user set (Planner), then creation order.
        List<Task> ordered = new ArrayList<>(tasks);
        ordered.sort(LIST_ORDER);
        return ordered;
    }

    private static final Comparator<Task> LIST_ORDER = Comparator.comparingInt(Task::getSortOrder)
            .thenComparing(Task::getReferenceNumber, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Task::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    @Override
    public Task update(String userId, String projectId, String taskId, UpdateTaskRequest req) {
        return update(userId, projectId, taskId, req, null);
    }

    @Override
    public Task update(String userId, String projectId, String taskId, UpdateTaskRequest req, String clearFieldsHeader) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        Set<String> clearFields = parseClearFields(req, clearFieldsHeader);
        log.debug("Updating task {} for user {}", taskId, userId);

        Task t = getOwned(userId, projectId, taskId);
        Map<String, String> before = snapshot(t);
        TaskStatus oldStatus = t.getStatus();
        Task.Type oldType = t.getType();
        User updater = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User non trovato"));

        // Capture old assignee for notification check
        User oldAssignee = t.getAssignedTo();
        String oldAssigneeId = oldAssignee != null ? oldAssignee.getId() : null;

        if (req.title() != null) t.setTitle(req.title());
        if (req.description() != null) t.setDescription(req.description());

        // Status entity lookup
        if (req.statusId() != null) {
            TaskStatus newStatus = taskStatusRepository.findById(req.statusId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stato non trovato: " + req.statusId()));
            String statusName = newStatus.getName().toUpperCase();
            if (("DONE".equals(statusName) || "COMPLETED".equals(statusName)) && t.isBlocked()) {
                throw new ConflictException("Impossibile completare il task: ci sono dipendenze non risolte.");
            }
            t.setStatus(newStatus);
        }

        // Priority entity lookup
        if (req.priorityId() != null) {
            TaskPriority newPriority = taskPriorityRepository.findById(req.priorityId())
                    .orElseThrow(() -> new ResourceNotFoundException("Priorità non trovata: " + req.priorityId()));
            t.setPriority(newPriority);
        }

        if (req.deadline() != null) t.setDeadline(req.deadline());
        if (req.owner() != null) t.setOwner(req.owner());
        if (req.notes() != null) t.setNotes(req.notes());

        if (req.markdownNotes() != null) t.setMarkdownNotes(req.markdownNotes());

        if (req.archived() != null) t.setArchived(req.archived());
        if (req.sortOrder() != null) t.setSortOrder(req.sortOrder());

        if (req.reminderDate() != null) t.setReminderDate(req.reminderDate());
        if (req.reminderEnabled() != null) t.setReminderEnabled(req.reminderEnabled());

        if (req.estimatedEffort() != null) t.setEstimatedEffort(req.estimatedEffort());
        if (req.actualEffort() != null) t.setActualEffort(req.actualEffort());

        if (req.type() != null) t.setType(parseType(req.type()));
        if (t.getType() != oldType) workflow.checkTypeEnabled(t.getProject(), t.getType());
        workflow.checkTransition(t.getType(), oldStatus, t.getStatus());
        if (req.schedulingMode() != null) t.setSchedulingMode(parseSchedulingMode(req.schedulingMode()));
        if (req.sprintId() != null) moveToSprint(t, req.sprintId());
        if (req.versionId() != null) moveToVersion(t, req.versionId());
        if (req.plannedStart() != null) t.setPlannedStart(req.plannedStart());
        if (req.plannedFinish() != null) t.setPlannedFinish(req.plannedFinish());

        applyClearFields(t, clearFields);

        // Auto-recalculate effort when dates change and no explicit effort was provided
        if (!clearFields.contains("estimatedEffort") && req.estimatedEffort() == null
                && (req.plannedStart() != null || req.plannedFinish() != null)
                && t.getPlannedStart() != null && t.getPlannedFinish() != null) {
            t.setEstimatedEffort(calculateEffortFromDates(t.getPlannedStart(), t.getPlannedFinish()));
        }

        // Parent task hierarchy (Phase 2)
        if (req.parentTaskId() != null) {
            if (req.parentTaskId().isBlank()) {
                t.setParentTask(null);
            } else {
                Task parent = taskRepository.findByIdAndProjectId(req.parentTaskId(), projectId)
                        .orElseThrow(() -> new ResourceNotFoundException("Parent task non trovato"));
                t.setParentTask(parent);
            }
        }

        // Extended fields (PRD-01-FR-006)
        // Checked only when changed: a value stored before these checks does not block saving the rest of the task.
        if (req.phaseId() != null && !req.phaseId().equals(t.getPhaseId())) t.setPhaseId(access.taskPhase(req.phaseId(), projectId));
        if (req.deliverableId() != null && !req.deliverableId().equals(t.getDeliverableId())) t.setDeliverableId(access.taskDeliverable(req.deliverableId(), projectId));
        if (req.stakeholderId() != null && !req.stakeholderId().equals(t.getStakeholderId())) t.setStakeholderId(access.taskStakeholder(req.stakeholderId(), projectId));
        if (req.fundingContext() != null) t.setFundingContext(req.fundingContext());
        if (req.planningEnabled() != null) t.setPlanningEnabled(req.planningEnabled());
        if (req.financeEnabled() != null) t.setFinanceEnabled(req.financeEnabled());
        if (req.actualStart() != null) t.setActualStart(req.actualStart());
        if (req.actualEnd() != null) t.setActualEnd(req.actualEnd());
        if (req.estimatedEffortHours() != null) t.setEstimatedEffortHours(req.estimatedEffortHours());
        if (req.actualEffortHours() != null) t.setActualEffortHours(req.actualEffortHours());
        if (req.progress() != null) t.setProgress(req.progress());

        if (req.assetPath() != null) t.setAssetPath(req.assetPath());
        if (req.assetFileName() != null) t.setAssetFileName(req.assetFileName());
        if (req.assetMimeType() != null) t.setAssetMimeType(req.assetMimeType());
        if (req.assetSizeBytes() != null) t.setAssetSizeBytes(req.assetSizeBytes());

        // Assigned user logic
        if (req.assignedToId() != null) {
            if (req.assignedToId().isBlank()) {
                t.setAssignedTo(null);
            } else {
                if (!req.assignedToId().equals(oldAssigneeId)) {
                    validateAssignee(projectId, req.assignedToId());
                    User assigned = userRepository.findById(req.assignedToId())
                            .orElseThrow(() -> new ResourceNotFoundException("Assigned user non trovato: " + req.assignedToId()));
                    t.setAssignedTo(assigned);
                    
                    // Notifica
                    if (!assigned.getId().equals(userId)) {
                        notificationService.create(
                                assigned,
                                updater,
                                Notification.NotificationType.TASK_ASSIGNED,
                                "Ti è stato assegnato il task: " + t.getTitle(),
                                "TASK",
                                t.getId(),
                                t.getProject().getId(),
                                t.getTitle()
                        );
                    }
                }
            }
        }

        if (req.tagIds() != null) {
            Set<Tag> currentTags = new HashSet<>(t.getTags());
            Set<String> currentTagIds = currentTags.stream().map(Tag::getId).collect(Collectors.toSet());
            Set<Tag> newTags = loadTagsForUser(userId, req.tagIds(), currentTagIds);
            currentTags.forEach(t::removeTag);
            newTags.forEach(t::addTag);
        }

        // Once time is recorded on the task, its spent time is the sum of the entries, whatever the request carried.
        int recordedMinutes = timeEntryRepository.sumDurationByTaskId(t.getId());
        if (recordedMinutes > 0) {
            t.setActualEffort(recordedMinutes);
            t.setActualEffortHours(Math.round(recordedMinutes / 60.0 * 100) / 100.0);
        }

        Task saved = taskRepository.save(t);

        // Trigger Planning Engine on significant changes
        boolean planningRelevant = req.plannedStart() != null || req.plannedFinish() != null || req.schedulingMode() != null ||
                                   req.estimatedEffort() != null || req.parentTaskId() != null ||
                                   clearFields.contains("plannedStart") || clearFields.contains("plannedFinish") ||
                                   clearFields.contains("estimatedEffort");
        if (planningRelevant) {
            planningEngine.recalculatePlan(projectId);
        }
        // Clearing the spent hours of a task with recorded time is moot: the entries set them again.
        verifyClearFields(saved, recordedMinutes > 0
                ? clearFields.stream().filter(field -> !"actualEffortHours".equals(field)).collect(java.util.stream.Collectors.toSet())
                : clearFields);
        Map<String, String> after = snapshot(saved);
        activity.recordChanges(taskId, userId, before, after);
        taskRepository.flush();
        if (!before.equals(after)) watchers.changed(userId, projectId, Watcher.Kind.TASK, taskId, saved.getTitle());
        if (!done(oldStatus) && done(saved.getStatus())) completed(saved);
        return saved;
    }

    private static boolean done(TaskStatus status) {
        return status != null && status.isCompleted();
    }

    private void completed(Task task) {
        events.publishEvent(new ActivityEvent(ActivityEvent.TASK_COMPLETED, task.getProject().getId(), task.getId()));
    }

    private Set<String> parseClearFields(UpdateTaskRequest req, String header) {
        if (header == null || header.isBlank()) return Set.of();
        Set<String> fields = new HashSet<>();
        for (String token : header.split(",", -1)) {
            String field = token.trim();
            Object value = switch (field) {
                case "deadline" -> req.deadline();
                case "plannedStart" -> req.plannedStart();
                case "plannedFinish" -> req.plannedFinish();
                case "actualStart" -> req.actualStart();
                case "actualEnd" -> req.actualEnd();
                case "estimatedEffort" -> req.estimatedEffort();
                case "estimatedEffortHours" -> req.estimatedEffortHours();
                case "actualEffortHours" -> req.actualEffortHours();
                case "progress" -> req.progress();
                default -> throw new BadRequestException("Campo non cancellabile: " + field);
            };
            if (value != null) throw new BadRequestException("Campo da cancellare presente anche nei valori: " + field);
            fields.add(field);
        }
        return fields;
    }

    private void verifyClearFields(Task task, Set<String> fields) {
        for (String field : fields) {
            Object value = switch (field) {
                case "deadline" -> task.getDeadline();
                case "plannedStart" -> task.getPlannedStart();
                case "plannedFinish" -> task.getPlannedFinish();
                case "actualStart" -> task.getActualStart();
                case "actualEnd" -> task.getActualEnd();
                case "estimatedEffort" -> task.getEstimatedEffort();
                case "estimatedEffortHours" -> task.getEstimatedEffortHours();
                case "actualEffortHours" -> task.getActualEffortHours();
                case "progress" -> task.getProgress();
                default -> throw new IllegalStateException("Campo di cancellazione non validato");
            };
            if (value != null) throw new BadRequestException("Il campo " + field
                    + " è calcolato dalla pianificazione: modificare o rimuovere anche date, stime o vincoli collegati");
        }
    }

    private void applyClearFields(Task task, Set<String> fields) {
        for (String field : fields) {
            switch (field) {
                case "deadline" -> task.setDeadline(null);
                case "plannedStart" -> task.setPlannedStart(null);
                case "plannedFinish" -> task.setPlannedFinish(null);
                case "actualStart" -> task.setActualStart(null);
                case "actualEnd" -> task.setActualEnd(null);
                case "estimatedEffort" -> task.setEstimatedEffort(null);
                case "estimatedEffortHours" -> task.setEstimatedEffortHours(null);
                case "actualEffortHours" -> task.setActualEffortHours(null);
                case "progress" -> task.setProgress(null);
                default -> throw new IllegalStateException("Campo di cancellazione non validato");
            }
        }
    }

    @Override
    public Task updateStatus(String userId, String projectId, String taskId, ChangeTaskStatusRequest req) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        log.debug("Updating task {} status to {} for user {}", taskId, req.statusId(), userId);

        Task t = getOwned(userId, projectId, taskId);
        String oldStatusName = t.getStatus() != null ? t.getStatus().getName() : "null";

        TaskStatus newStatus = taskStatusRepository.findById(req.statusId())
                .orElseThrow(() -> new ResourceNotFoundException("Stato non trovato: " + req.statusId()));

        String statusName = newStatus.getName().toUpperCase();
        if (("DONE".equals(statusName) || "COMPLETED".equals(statusName)) && t.isBlocked()) {
            throw new ConflictException("Impossibile completare il task: ci sono dipendenze non risolte.");
        }
        workflow.checkTransition(t.getType(), t.getStatus(), newStatus);

        boolean wasDone = done(t.getStatus());
        t.setStatus(newStatus);
        Task saved = taskRepository.save(t);
        if (!wasDone && done(newStatus)) completed(saved);

        // Record status history (PRD-01-FR-008)
        taskStatusHistoryRepository.save(new TaskStatusHistory(
                taskId, oldStatusName, newStatus.getName(), userId));

        // Audit: status change
        auditService.log("Task", taskId, AuditEvent.Action.STATUS_CHANGED, userId,
                "{\"field\":\"status\",\"oldValue\":\"" + escapeJson(oldStatusName) +
                "\",\"newValue\":\"" + escapeJson(newStatus.getName()) + "\"}");
        watchers.changed(userId, projectId, Watcher.Kind.TASK, taskId, saved.getTitle());

        return saved;
    }

    @Override
    public Task setArchived(String userId, String projectId, String taskId, boolean archived) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        log.debug("Setting archived={} for task {} (user={}, project={})", archived, taskId, userId, projectId);

        Task t = getOwned(userId, projectId, taskId);
        String currentStatus = t.getStatus() != null ? t.getStatus().getName() : "null";
        t.setArchived(archived);
        Task saved = taskRepository.save(t);

        // Record status history for archive/restore (PRD-01-FR-008)
        String historyStatus = archived ? "ARCHIVED" : "RESTORED:" + currentStatus;
        taskStatusHistoryRepository.save(new TaskStatusHistory(
                taskId, currentStatus, historyStatus, userId));

        // Audit: archive/restore
        AuditEvent.Action action = archived ? AuditEvent.Action.ARCHIVED : AuditEvent.Action.RESTORED;
        auditService.log("Task", taskId, action, userId,
                "{\"title\":\"" + escapeJson(t.getTitle()) + "\"}");

        return saved;
    }

    @Override
    public void delete(String userId, String projectId, String taskId) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        log.debug("Deleting task {} for user {}", taskId, userId);

        Task t = getOwned(userId, projectId, taskId);

        // Audit: deletion (log before the actual delete so the event is captured)
        auditService.log("Task", taskId, AuditEvent.Action.DELETED, userId,
                "{\"title\":\"" + escapeJson(t.getTitle()) + "\",\"projectId\":\"" + projectId + "\"}");

        // SQLite runs without foreign keys: the task's time entries and meeting action links would stay behind.
        timeEntryRepository.deleteByTaskId(taskId);
        meetings.taskRemoved(taskId);
        watchers.deleted(Watcher.Kind.TASK, taskId);
        code.taskRemoved(taskId);
        plugins.taskRemoved(taskId);
        taskRepository.delete(t);
        // Recalculate plan after deletion
        planningEngine.recalculatePlan(projectId);
    }

    @Override
    public void reorder(String userId, String projectId, List<String> orderedTaskIds) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        getProjectAccess(userId, projectId);

        for (int i = 0; i < orderedTaskIds.size(); i++) {
            String taskId = orderedTaskIds.get(i);
            Task task = taskRepository.findById(taskId)
                    .orElseThrow(() -> new ResourceNotFoundException("Task non trovato: " + taskId));
            
            if (task.getProject() == null || !task.getProject().getId().equals(projectId)) {
                throw new ResourceNotFoundException("Task non appartiene al progetto specificato: " + taskId);
            }

            task.setSortOrder(i);
            taskRepository.save(task);
        }
    }

    public void addBlocker(String userId, String projectId, String taskId, String blockerTaskId) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        Task t = getOwned(userId, projectId, taskId);
        Task blocker = getOwned(userId, projectId, blockerTaskId);
        permissionChecker.requirePermission(userId, blocker.getProject().getId(), "PROJECT_READ");

        if (t.getId().equals(blocker.getId())) {
            throw new ConflictException("Un task non può bloccare se stesso");
        }

        t.addBlocker(blocker);
        taskRepository.save(t);
        recordBlocker(userId, t, blocker, AuditEvent.Action.RELATION_ADDED);
        
        // Recalculate plan after dependency change
        planningEngine.recalculatePlan(projectId);
    }

    public void removeBlocker(String userId, String projectId, String taskId, String blockerTaskId) {
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        Task t = getOwned(userId, projectId, taskId);
        Task blocker = getOwned(userId, projectId, blockerTaskId);
        permissionChecker.requirePermission(userId, blocker.getProject().getId(), "PROJECT_READ");

        t.removeBlocker(blocker);
        taskRepository.save(t);
        recordBlocker(userId, t, blocker, AuditEvent.Action.RELATION_REMOVED);
        
        // Recalculate plan after dependency change
        planningEngine.recalculatePlan(projectId);
    }

    /** The tracked fields, with the task's iteration by name. */
    private Map<String, String> snapshot(Task t) {
        Map<String, String> fields = TaskActivityService.snapshot(t);
        fields.put("sprint", t.getSprintId() == null ? null
                : sprintRepository.findById(t.getSprintId()).map(Sprint::getName).orElse(null));
        fields.put("version", t.getVersionId() == null ? null
                : versionRepository.findById(t.getVersionId()).map(ProjectVersion::getName).orElse(null));
        return fields;
    }

    /** A sprint of the project that still takes tasks. */
    private Sprint openSprint(String projectId, String sprintId) {
        Sprint sprint = sprintRepository.findByIdAndProjectId(sprintId, projectId)
                .orElseThrow(() -> new BadRequestException("Iterazione non valida: " + sprintId));
        if (sprint.getStatus() == Sprint.Status.CLOSED) throw new ConflictException("L'iterazione è chiusa");
        return sprint;
    }

    /** Moves a task into a sprint, or back to the backlog with an empty id. A closed sprint keeps its tasks. */
    private void moveToSprint(Task t, String sprintId) {
        String target = sprintId.isBlank() ? null : sprintId;
        if (Objects.equals(target, t.getSprintId())) return;
        if (t.getSprintId() != null && sprintRepository.findById(t.getSprintId())
                .map(current -> current.getStatus() == Sprint.Status.CLOSED).orElse(false)) {
            throw new ConflictException("L'iterazione è chiusa");
        }
        t.setSprintId(target == null ? null : openSprint(t.getProject().getId(), target).getId());
    }

    /** A version of the project that still takes tasks: an archived one keeps only those it had. */
    private ProjectVersion openVersion(String projectId, String versionId) {
        ProjectVersion version = versionRepository.findByIdAndProjectId(versionId, projectId)
                .orElseThrow(() -> new BadRequestException("Versione non valida: " + versionId));
        if (version.getStatus() == ProjectVersion.Status.ARCHIVED) throw new ConflictException("La versione è archiviata");
        return version;
    }

    /** Plans a task for a version, or for none with an empty id. */
    private void moveToVersion(Task t, String versionId) {
        String target = versionId.isBlank() ? null : versionId;
        if (Objects.equals(target, t.getVersionId())) return;
        t.setVersionId(target == null ? null : openVersion(t.getProject().getId(), target).getId());
    }

    /** An unknown type is an error, not a silent fallback to TASK. */
    private static Task.Type parseType(String raw) {
        try {
            return Task.Type.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Tipo di task non valido: " + raw);
        }
    }

    private static Task.SchedulingMode parseSchedulingMode(String raw) {
        try {
            return Task.SchedulingMode.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Modalità di pianificazione non valida: " + raw);
        }
    }

    private void recordBlocker(String userId, Task task, Task blocker, AuditEvent.Action action) {
        activity.record(task.getId(), userId, action,
                Map.of("relation", "BLOCKED_BY", "taskId", blocker.getId(), "taskTitle", blocker.getTitle()));
        activity.record(blocker.getId(), userId, action,
                Map.of("relation", "BLOCKS", "taskId", task.getId(), "taskTitle", task.getTitle()));
    }

    // ========================================
    // Inbox (PRD-01-FR-004)
    // ========================================

    @Override
    public Task createInboxTask(String userId, CreateTaskRequest req) {
        log.debug("Creating inbox task for user {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User non trovato"));

        // Inbox tasks need a project — use/create a special "__INBOX__" project for this user
        Project inboxProject = getOrCreateInboxProject(user);
        permissionChecker.requirePermission(userId, inboxProject.getId(), "TASK_WRITE");

        Task t = new Task();
        t.setTitle(req.title());
        t.setDescription(req.description());
        t.setNotes(req.notes());
        t.setMarkdownNotes(req.markdownNotes());
        t.setDeadline(req.deadline());
        t.setInbox(true);
        t.setProject(inboxProject);
        t.setAssignedTo(user);

        // Status: default TODO
        if (req.statusId() != null && !req.statusId().isBlank()) {
            taskStatusRepository.findById(req.statusId()).ifPresent(t::setStatus);
        } else {
            taskStatusRepository.findByNameIgnoreCase("TODO").ifPresent(t::setStatus);
        }

        // Priority: default MEDIUM
        if (req.priorityId() != null && !req.priorityId().isBlank()) {
            taskPriorityRepository.findById(req.priorityId()).ifPresent(t::setPriority);
        } else {
            taskPriorityRepository.findByNameIgnoreCase("MEDIUM").ifPresent(t::setPriority);
        }

        // Task type
        if (req.type() != null) t.setType(parseType(req.type()));

        t = taskRepository.save(t);
        auditService.log("Task", t.getId(), AuditEvent.Action.CREATED, userId,
                "{\"inbox\":true,\"title\":\"" + escapeJson(t.getTitle()) + "\"}");

        log.info("Inbox task created: {} ({})", t.getTitle(), t.getId());
        return t;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> listInboxTasks(String userId) {
        return taskRepository.findInboxTasks(userId);
    }

    @Override
    public Task moveToProject(String userId, String taskId, String projectId) {
        log.info("Moving task {} to project {} for user {}", taskId, projectId, userId);

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task non trovato: " + taskId));

        // Verify user is task owner or assigned
        if (task.getAssignedTo() == null || !task.getAssignedTo().getId().equals(userId)) {
            throw new OwnershipViolationException("Non sei il proprietario di questo task inbox");
        }

        if (task.getProject() == null) throw new BadRequestException("Progetto sorgente del task mancante");
        permissionChecker.requirePermission(userId, task.getProject().getId(), "TASK_WRITE");
        permissionChecker.requirePermission(userId, projectId, "TASK_WRITE");
        Project targetProject = getProjectAccess(userId, projectId);

        String oldProjectId = task.getProject() != null ? task.getProject().getId() : "null";
        // Who followed it read the old project, not necessarily the new one; its code lives in the old project's repositories.
        watchers.removed(Watcher.Kind.TASK, taskId);
        code.taskRemoved(taskId);
        task.setProject(targetProject);
        task.setInbox(false);
        // Phase, deliverable and stakeholder belong to the old project.
        task.setPhaseId(null);
        task.setDeliverableId(null);
        task.setStakeholderId(null);
        task = taskRepository.save(task);

        auditService.log("Task", taskId, AuditEvent.Action.UPDATED, userId,
                "{\"field\":\"project\",\"from\":\"" + escapeJson(oldProjectId) + "\",\"to\":\"" + escapeJson(projectId) + "\",\"inbox\":false}");

        // Recalculate plan for target project
        planningEngine.recalculatePlan(projectId);

        log.info("Task {} moved to project {}", taskId, projectId);
        return task;
    }

    @Override
    @Transactional(readOnly = true)
    public long countInboxTasks(String userId) {
        return taskRepository.countInboxTasks(userId);
    }

    /**
     * Gets or creates the special inbox project for a user.
     * The inbox project is a hidden project used to hold inbox tasks.
     */
    private Project getOrCreateInboxProject(User user) {
        String inboxProjectName = "__INBOX__" + user.getId();
        return projectRepository.findByNameAndOwnerId(inboxProjectName, user.getId())
                .orElseGet(() -> {
                    Project p = new Project();
                    p.setName(inboxProjectName);
                    p.setDescription("Personal inbox for " + user.getDisplayName());
                    p.setOwner(user);
                    p.setArchived(false);
                    p = projectRepository.save(p);

                    // Add user as member
                    ProjectMember pm = new ProjectMember(p, user, ProjectMember.Role.OWNER);
                    projectMemberRepository.save(pm);

                    log.info("Created inbox project for user {}: {}", user.getId(), p.getId());
                    return p;
                });
    }

    private Project getProjectAccess(String userId, String projectId) {
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro di questo progetto"));
        
        return member.getProject();
    }

    private void validateAssignee(String projectId, String assigneeId) {
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, assigneeId)) {
            throw new ConflictException("L'utente assegnato non è membro del progetto.");
        }
        // A member who does not read the project (Auditor) would receive the task's title in the notification.
        if (!permissionChecker.hasPermission(assigneeId, projectId, "PROJECT_READ")) {
            throw new ConflictException("L'utente assegnato non può leggere il progetto.");
        }
    }

    /**
     * Calculates estimated effort in minutes from planned dates.
     * Uses business days (Mon-Fri) × 480 min (8h/day).
     */
    private int calculateEffortFromDates(LocalDateTime start, LocalDateTime finish) {
        var cur = start.toLocalDate();
        var end = finish.toLocalDate();
        // Whole weeks by arithmetic, the few days left one by one: a span of centuries costs no more than a week.
        long total = Math.max(0, ChronoUnit.DAYS.between(cur, end));
        long days = total / 7 * 5;
        cur = cur.plusDays(total / 7 * 7);
        while (cur.isBefore(end)) {
            DayOfWeek dow = cur.getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                days++;
            }
            cur = cur.plusDays(1);
        }
        return (int) Math.min(Math.max(1, days) * 480, Integer.MAX_VALUE);
    }

    private Set<Tag> loadTagsForUser(String userId, List<String> tagIds, Set<String> currentTaskTagIds) {
        Set<Tag> tags = new HashSet<>();

        for (String tagId : tagIds) {
            Tag tag = tagRepository.findById(tagId)
                    .orElseThrow(() -> new ResourceNotFoundException("Tag non trovato: " + tagId));
            boolean owned = tag.getOwner() != null && userId.equals(tag.getOwner().getId());
            if (!owned && !currentTaskTagIds.contains(tagId)) {
                throw new ResourceNotFoundException("Tag non trovato: " + tagId);
            }
            tags.add(tag);
        }

        return tags;
    }

    /**
     * Escapes a string for safe embedding in a JSON value.
     * Handles null, quotes, backslashes, and control characters.
     */
    private static String escapeJson(String value) {
        if (value == null) return "null";
        return value.replace("\\", "\\\\")
                     .replace("\"", "\\\"")
                     .replace("\n", "\\n")
                     .replace("\r", "\\r")
                     .replace("\t", "\\t");
    }
}

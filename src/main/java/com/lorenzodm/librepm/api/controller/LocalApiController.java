package com.lorenzodm.librepm.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.dto.request.CreateTaskRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTaskRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TaskPriority;
import com.lorenzodm.librepm.core.entity.TaskStatus;
import com.lorenzodm.librepm.core.reference.ReferenceNumberListener;
import com.lorenzodm.librepm.metamodel.generated.TaskSchema;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TaskPriorityRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.TaskStatusRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.security.LocalApiFilter;
import com.lorenzodm.librepm.security.RequiresScope;
import com.lorenzodm.librepm.service.MetricRegistry;
import com.lorenzodm.librepm.service.PermissionChecker;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.TaskService;
import com.lorenzodm.librepm.service.localapi.LocalApiOpenApi;
import com.lorenzodm.librepm.service.localapi.LocalApiScope;
import com.lorenzodm.librepm.service.localapi.LocalApiTokens.Caller;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.core.env.Environment;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static com.lorenzodm.librepm.service.localapi.LocalApiScope.*;

/**
 * The local API for other programs on this computer, version 1. Every route acts for the profile of the personal
 * token, with that profile's permissions on each project, and within the scopes of the token ({@link RequiresScope}).
 * Work items are the tasks of a project; their fields are those of the metamodel's task type.
 */
@RestController
@RequestMapping("/api/local/v1")
public class LocalApiController {

    /** The fields a work item takes on creation and change; any other field is refused. */
    public static final Set<String> WRITABLE = Set.of("title", "description", "type", "statusId", "priorityId", "deadline", "progress");

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final TaskStatusRepository statuses;
    private final TaskPriorityRepository priorities;
    private final UserRepository users;
    private final TaskService taskService;
    private final ProjectAccess access;
    private final PermissionChecker permissions;
    private final MetricsController metrics;
    private final ProjectReportController reports;
    private final ObjectMapper json;
    private final Validator validator;
    private final LocalApiOpenApi openApi;
    private final Environment environment;

    public LocalApiController(ProjectRepository projects, TaskRepository tasks, TaskStatusRepository statuses,
                              TaskPriorityRepository priorities, UserRepository users, TaskService taskService,
                              ProjectAccess access, PermissionChecker permissions, MetricsController metrics,
                              ProjectReportController reports, ObjectMapper json, Validator validator,
                              LocalApiOpenApi openApi, Environment environment) {
        this.projects = projects;
        this.tasks = tasks;
        this.statuses = statuses;
        this.priorities = priorities;
        this.users = users;
        this.taskService = taskService;
        this.access = access;
        this.permissions = permissions;
        this.metrics = metrics;
        this.reports = reports;
        this.json = json;
        this.validator = validator;
        this.openApi = openApi;
        this.environment = environment;
    }

    /** The OpenAPI document of these routes, with the scopes each needs; served, like every route, only while the API is on. */
    @GetMapping("/openapi.json")
    @RequiresScope({})
    public JsonNode openApi() {
        return openApi.document(LocalApiSettingsController.baseUrl(environment));
    }

    /** Who the token acts for and what it may do: what a client reads first. */
    @GetMapping("/me")
    @RequiresScope({})
    public Map<String, Object> me(@RequestAttribute(LocalApiFilter.CALLER) Caller caller) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("profileId", caller.userId());
        out.put("displayName", users.findById(caller.userId()).map(u -> u.getDisplayName() != null ? u.getDisplayName() : u.getUsername()).orElse(null));
        out.put("scopes", caller.scopes().stream().map(LocalApiScope::id).toList());
        return out;
    }

    @GetMapping("/projects")
    @RequiresScope(PROJECTS_READ)
    public List<Map<String, Object>> projects(@RequestAttribute(LocalApiFilter.CALLER) Caller caller,
                                              @RequestParam(defaultValue = "false") boolean includeArchived) {
        return projects.findAllById(permissions.readableProjects(caller.userId())).stream()
                .filter(p -> !p.getName().startsWith("__INBOX__"))
                .filter(p -> includeArchived || !p.isArchived())
                .sorted(Comparator.comparing(Project::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(Project::getId))
                .map(LocalApiController::projectView).toList();
    }

    @GetMapping("/projects/{projectId}")
    @RequiresScope(PROJECTS_READ)
    public Map<String, Object> project(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId) {
        access.require(caller.userId(), projectId, "PROJECT_READ");
        return projectView(projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Project not found")));
    }

    @GetMapping("/projects/{projectId}/workitems")
    @RequiresScope(WORKITEMS_READ)
    public List<Map<String, Object>> workItems(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String search,
                                               @RequestParam(defaultValue = "false") boolean includeArchived) {
        access.require(caller.userId(), projectId, "PROJECT_READ");
        return taskService.listOwned(caller.userId(), projectId, status, null, search, includeArchived).stream()
                .map(t -> workItemView(t, caller)).toList();
    }

    @GetMapping("/workitems/{taskId}")
    @RequiresScope(WORKITEMS_READ)
    public Map<String, Object> workItem(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String taskId) {
        return workItemView(readable(caller, taskId), caller);
    }

    @PostMapping("/projects/{projectId}/workitems")
    @RequiresScope(WORKITEMS_WRITE)
    public ResponseEntity<Map<String, Object>> create(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                                      @RequestBody Map<String, Object> body,
                                                      @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        access.require(caller.userId(), projectId, "PROJECT_READ");
        Task created = taskService.create(caller.userId(), projectId, request(body, CreateTaskRequest.class), idempotencyKey);
        return ResponseEntity.created(URI.create("/api/local/v1/workitems/" + created.getId())).body(workItemView(created, caller));
    }

    @PatchMapping("/workitems/{taskId}")
    @RequiresScope(WORKITEMS_WRITE)
    public Map<String, Object> update(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String taskId,
                                      @RequestBody Map<String, Object> body) {
        Task task = readable(caller, taskId);
        UpdateTaskRequest change = request(body, UpdateTaskRequest.class);
        return workItemView(taskService.update(caller.userId(), task.getProject().getId(), taskId, change), caller);
    }

    /** The values a work item's status, priority and type take. */
    @GetMapping("/workitem-options")
    @RequiresScope(WORKITEMS_READ)
    public Map<String, Object> options() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("statuses", statuses.findAllActive().stream().map(LocalApiController::statusView).toList());
        out.put("priorities", priorities.findAllActiveOrderByLevel().stream().map(LocalApiController::priorityView).toList());
        out.put("types", TaskSchema.TYPE_VALUES);
        return out;
    }

    @GetMapping("/projects/{projectId}/metrics")
    @RequiresScope(REPORTS_READ)
    public List<MetricRegistry.Value> metrics(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId) {
        return metrics.project(caller.userId(), projectId);
    }

    /** The reports of the Reports page, with the same permissions: budget and time-cost need BUDGET_READ, grants GRANT_READ. */
    @GetMapping("/projects/{projectId}/reports/{kind}")
    @RequiresScope(REPORTS_READ)
    public ResponseEntity<byte[]> report(@RequestAttribute(LocalApiFilter.CALLER) Caller caller, @PathVariable String projectId,
                                         @PathVariable String kind,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                         @RequestParam(required = false) String format, @RequestParam(required = false) String lang) {
        return switch (kind) {
            case "budget" -> reports.budget(caller.userId(), projectId, format, lang);
            case "time-cost" -> reports.timeAndCost(caller.userId(), projectId, from, to, format, lang);
            case "grants" -> reports.grants(caller.userId(), projectId, format, lang);
            default -> throw new ResourceNotFoundException("No such report: " + kind);
        };
    }

    /** A task the caller can read; a task of a project the caller cannot read is refused like its project. */
    private Task readable(Caller caller, String taskId) {
        access.requireOnTask(caller.userId(), taskId, "PROJECT_READ");
        return tasks.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
    }

    /** The body with only the writable fields, as the request of the app, validated the same way. */
    private <T> T request(Map<String, Object> body, Class<T> type) {
        requireKnown(body, WRITABLE);
        T request;
        try {
            request = json.convertValue(body, type);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Malformed field value");
        }
        Set<ConstraintViolation<T>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new BadRequestException(violations.stream().map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted().collect(Collectors.joining("; ")));
        }
        return request;
    }

    /** Refuses a body with any field but the accepted ones. */
    static void requireKnown(Map<String, Object> body, Set<String> accepted) {
        Set<String> unknown = new TreeSet<>(body.keySet());
        unknown.removeAll(accepted);
        if (!unknown.isEmpty()) {
            throw new BadRequestException("Fields not accepted: " + String.join(", ", unknown) + ". Accepted: " + String.join(", ", new TreeSet<>(accepted)));
        }
    }

    private static Map<String, Object> projectView(Project project) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", project.getId());
        out.put("code", ReferenceNumberListener.projectCode(project.getReferenceYear(), project.getReferenceNumber()));
        out.put("name", project.getName());
        out.put("description", project.getDescription());
        out.put("status", project.getStatus() == null ? null : project.getStatus().name());
        out.put("archived", project.isArchived());
        out.put("updatedAt", project.getUpdatedAt());
        return out;
    }

    private static Map<String, Object> workItemView(Task task, Caller caller) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", task.getId());
        out.put("code", ReferenceNumberListener.taskCode(task.getProject(), task));
        out.put("projectId", task.getProject().getId());
        out.put("type", task.getType() == null ? null : task.getType().name());
        out.put("title", task.getTitle());
        out.put("description", task.getDescription());
        out.put("statusId", task.getStatus() == null ? null : task.getStatus().getId());
        out.put("status", task.getStatus() == null ? null : task.getStatus().getName());
        out.put("done", task.getStatus() != null && task.getStatus().isCompleted());
        out.put("priorityId", task.getPriority() == null ? null : task.getPriority().getId());
        out.put("priority", task.getPriority() == null ? null : task.getPriority().getName());
        out.put("deadline", task.getDeadline());
        out.put("progress", task.getProgress());
        out.put("assignedToMe", task.getAssignedTo() != null && caller.userId().equals(task.getAssignedTo().getId()));
        out.put("archived", task.isArchived());
        out.put("createdAt", task.getCreatedAt());
        out.put("updatedAt", task.getUpdatedAt());
        return out;
    }

    private static Map<String, Object> statusView(TaskStatus status) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", status.getId());
        out.put("name", status.getName());
        out.put("done", status.isCompleted());
        return out;
    }

    private static Map<String, Object> priorityView(TaskPriority priority) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", priority.getId());
        out.put("name", priority.getName());
        out.put("level", priority.getLevel());
        return out;
    }
}

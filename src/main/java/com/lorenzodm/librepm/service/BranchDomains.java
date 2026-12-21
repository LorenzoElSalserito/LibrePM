package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.BudgetLine;
import com.lorenzodm.librepm.core.entity.ProjectBudget;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.ProjectBudgetRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a branch may propose, domain by domain: the fields of a task and the planned amount of a budget line. Values
 * travel as JSON objects in one normal form (dates as ISO text, effort in whole minutes, amounts as decimals), so the
 * values captured when proposing compare exactly with the values read again when merging.
 */
@Component
public class BranchDomains {

    public static final String TASK = "TASK";
    public static final String BUDGET_LINE = "BUDGET_LINE";
    static final Map<String, Set<String>> FIELDS = Map.of(
            TASK, Set.of("title", "description", "plannedStart", "plannedFinish", "deadline", "estimatedEffort"),
            BUDGET_LINE, Set.of("plannedAmount"));
    /** Fields that move the plan: merging them asks the planning engine to recalculate the project. */
    static final Set<String> PLANNING_FIELDS = Set.of("plannedStart", "plannedFinish", "deadline", "estimatedEffort");
    private static final int MAX_EFFORT_MINUTES = 1_000_000;
    private static final double MAX_AMOUNT = 1e12;

    private final TaskRepository tasks;
    private final BudgetLineRepository lines;
    private final ProjectBudgetRepository budgets;
    private final ObjectMapper json;

    public BranchDomains(TaskRepository tasks, BudgetLineRepository lines, ProjectBudgetRepository budgets, ObjectMapper json) {
        this.tasks = tasks;
        this.lines = lines;
        this.budgets = budgets;
        this.json = json;
    }

    public static boolean supported(String entityType, String modificationType) {
        return entityType != null && FIELDS.containsKey(entityType) && "MODIFY".equals(modificationType);
    }

    public Task task(String projectId, String id) {
        if (id == null || id.isBlank()) throw new BadRequestException("Task ID required");
        return tasks.findByIdAndProjectId(id, projectId).orElseThrow(() -> new ResourceNotFoundException("Task not found in project"));
    }

    /** A budget line of the project, with its budget. */
    public Line line(String projectId, String id) {
        if (id == null || id.isBlank()) throw new BadRequestException("Budget line ID required");
        BudgetLine line = lines.findById(id).orElseThrow(() -> new ResourceNotFoundException("Budget line not found in project"));
        ProjectBudget budget = budgets.findById(line.getBudgetId()).filter(b -> projectId.equals(b.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Budget line not found in project"));
        return new Line(line, budget);
    }

    /** A line computed from quantity and unit cost cannot take a planned amount of its own. */
    public void requireProposable(Line line) {
        if (FinanceBudgetService.SUPERSEDED.equals(line.budget().getStatus())) {
            throw new ConflictException("A superseded budget is read only: propose changes to the budget in force");
        }
        if (line.line().getQuantity() != null && line.line().getUnitCost() != null) {
            throw new ConflictException("This line is computed from quantity and unit cost: change them in a revision");
        }
    }

    /** The proposed values, checked and put in normal form. */
    public ObjectNode values(String entityType, String value) {
        if (entityType == null || !FIELDS.containsKey(entityType)) throw new BadRequestException("Unsupported entity type: " + entityType);
        if (value == null || value.length() > 65536) throw new BadRequestException("Field JSON is required and must not exceed 64 KiB");
        ObjectNode object;
        try (JsonParser parser = json.getFactory().createParser(value)) {
            parser.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
            JsonNode parsed = json.readTree(parser);
            if (!(parsed instanceof ObjectNode o) || o.isEmpty() || parser.nextToken() != null) {
                throw new BadRequestException("Field JSON must be a non-empty object");
            }
            object = o;
        } catch (IOException error) {
            throw new BadRequestException("Invalid field JSON");
        }
        ObjectNode normal = json.createObjectNode();
        for (String name : names(object)) {
            if (!FIELDS.get(entityType).contains(name)) throw new BadRequestException("Unsupported field: " + name);
            normalize(normal, name, object.get(name));
        }
        return normal;
    }

    /**
     * The fields of a stored version of a record that a branch could propose, checked and put in normal form; other
     * fields of the version are left out.
     */
    public ObjectNode known(String entityType, String version) {
        ObjectNode all;
        try {
            if (!(json.readTree(version) instanceof ObjectNode parsed)) throw new BadRequestException("Version must be a JSON object");
            all = parsed;
        } catch (IOException error) {
            throw new BadRequestException("Version is not valid JSON");
        }
        ObjectNode normal = json.createObjectNode();
        for (String name : names(all)) {
            if (FIELDS.get(entityType).contains(name)) normalize(normal, name, all.get(name));
        }
        return normal;
    }

    private void normalize(ObjectNode out, String name, JsonNode field) {
        switch (name) {
            case "title" -> {
                if (!field.isTextual() || field.textValue().isBlank() || field.textValue().length() > 500) {
                    throw new BadRequestException("Task title must contain 1 to 500 characters");
                }
                out.put(name, field.textValue());
            }
            case "description" -> {
                if (field.isNull()) { out.putNull(name); return; }
                if (!field.isTextual()) throw new BadRequestException("Task field must be text: " + name);
                if (field.textValue().length() > 5000) throw new BadRequestException("Task description must not exceed 5000 characters");
                out.put(name, field.textValue());
            }
            case "plannedStart", "plannedFinish" -> {
                if (field.isNull()) { out.putNull(name); return; }
                LocalDateTime when = parse(field, name, LocalDateTime::parse);
                if (when.getYear() < 1900 || when.getYear() > 2200) throw new BadRequestException("Year out of range: " + name);
                out.put(name, when.toString());
            }
            case "deadline" -> {
                if (field.isNull()) { out.putNull(name); return; }
                LocalDate day = parse(field, name, LocalDate::parse);
                if (day.getYear() < 1900 || day.getYear() > 2200) throw new BadRequestException("Year out of range: " + name);
                out.put(name, day.toString());
            }
            case "estimatedEffort" -> {
                if (field.isNull()) { out.putNull(name); return; }
                if (!field.isIntegralNumber() || field.asDouble() < 0 || field.asDouble() > MAX_EFFORT_MINUTES) {
                    throw new BadRequestException("Estimated effort must be whole minutes from 0 to " + MAX_EFFORT_MINUTES);
                }
                out.put(name, field.asInt());
            }
            case "plannedAmount" -> {
                if (!field.isNumber() || !Double.isFinite(field.asDouble()) || field.asDouble() < 0 || field.asDouble() > MAX_AMOUNT) {
                    throw new BadRequestException("Planned amount must be a number from 0 to " + (long) MAX_AMOUNT);
                }
                out.put(name, Math.round(field.asDouble() * 100) / 100.0);
            }
            default -> throw new BadRequestException("Unsupported field: " + name);
        }
    }

    private interface Parser<T> { T parse(CharSequence text); }

    private static <T> T parse(JsonNode field, String name, Parser<T> parser) {
        if (!field.isTextual()) throw new BadRequestException("Field must be an ISO date: " + name);
        try {
            return parser.parse(field.textValue());
        } catch (DateTimeParseException error) {
            throw new BadRequestException("Field must be an ISO date: " + name);
        }
    }

    /** The current values of the fields named in {@code fields}, in the same normal form. */
    public ObjectNode current(Task task, ObjectNode fields) {
        ObjectNode out = json.createObjectNode();
        for (String name : names(fields)) {
            switch (name) {
                case "title" -> out.put(name, task.getTitle());
                case "description" -> out.put(name, task.getDescription());
                case "plannedStart" -> out.put(name, task.getPlannedStart() == null ? null : task.getPlannedStart().toString());
                case "plannedFinish" -> out.put(name, task.getPlannedFinish() == null ? null : task.getPlannedFinish().toString());
                case "deadline" -> out.put(name, task.getDeadline() == null ? null : task.getDeadline().toString());
                case "estimatedEffort" -> out.put(name, task.getEstimatedEffort());
                default -> { }
            }
        }
        return out;
    }

    public ObjectNode current(BudgetLine line, ObjectNode fields) {
        ObjectNode out = json.createObjectNode();
        if (fields.has("plannedAmount")) out.put("plannedAmount", Math.round(line.getPlannedAmount() * 100) / 100.0);
        return out;
    }

    /** Writes proposed task values; the caller validates and saves the task. */
    public void apply(Task task, ObjectNode after) {
        for (String name : names(after)) {
            JsonNode v = after.get(name);
            switch (name) {
                case "title" -> task.setTitle(v.textValue());
                case "description" -> task.setDescription(v.isNull() ? null : v.textValue());
                case "plannedStart" -> task.setPlannedStart(v.isNull() ? null : LocalDateTime.parse(v.textValue()));
                case "plannedFinish" -> task.setPlannedFinish(v.isNull() ? null : LocalDateTime.parse(v.textValue()));
                case "deadline" -> task.setDeadline(v.isNull() ? null : LocalDate.parse(v.textValue()));
                case "estimatedEffort" -> task.setEstimatedEffort(v.isNull() ? null : v.intValue());
                default -> { }
            }
        }
        if (task.getPlannedStart() != null && task.getPlannedFinish() != null && task.getPlannedFinish().isBefore(task.getPlannedStart())) {
            throw new BadRequestException("Proposed task values are invalid: the planned finish comes before the start");
        }
    }

    public static Set<String> names(ObjectNode object) {
        Set<String> names = new HashSet<>();
        object.fieldNames().forEachRemaining(names::add);
        return names;
    }

    public static boolean touchesPlan(List<ObjectNode> proposals) {
        return proposals.stream().anyMatch(p -> names(p).stream().anyMatch(PLANNING_FIELDS::contains));
    }

    public record Line(BudgetLine line, ProjectBudget budget) {}
}

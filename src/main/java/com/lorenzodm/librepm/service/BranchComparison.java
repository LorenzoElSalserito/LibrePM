package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.repository.BaselineRepository;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * What a branch would change, read without writing anything: each proposal with its starting, proposed and current
 * values, the impact on the project's end, effort and budget, an optional comparison with a baseline, and whether
 * the actor can merge it now. The merge itself checks the same values again.
 */
@Service
@Transactional(readOnly = true)
public class BranchComparison {

    private final ChangeControlService changes;
    private final BranchDomains domains;
    private final TaskRepository tasks;
    private final BudgetLineRepository lines;
    private final BaselineRepository baselines;

    public BranchComparison(ChangeControlService changes, BranchDomains domains, TaskRepository tasks,
                            BudgetLineRepository lines, BaselineRepository baselines) {
        this.changes = changes;
        this.domains = domains;
        this.tasks = tasks;
        this.lines = lines;
        this.baselines = baselines;
    }

    public Map<String, Object> compare(String actor, String projectId, String branchId, String baselineId) {
        changes.requireProject(actor, projectId, false);
        ProjectBranch branch = changes.branch(projectId, branchId);
        Baseline baseline = baselineId == null || baselineId.isBlank() ? null : baselines.findById(baselineId)
                .filter(b -> projectId.equals(b.getProject().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Baseline not found in project"));
        List<BranchModification> visible = changes.visibleModifications(actor, projectId, branchId);

        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, ObjectNode> taskAfter = new LinkedHashMap<>();
        Map<String, Double> lineAfter = new LinkedHashMap<>();
        boolean allReady = true;
        for (BranchModification change : visible) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("modificationId", change.getId());
            row.put("entityType", change.getEntityType());
            row.put("entityId", change.getEntityId());
            String state;
            boolean locked = false;
            try {
                if (!BranchDomains.supported(change.getEntityType(), change.getModificationType())) throw new BadRequestException("Unsupported");
                ObjectNode before = domains.values(change.getEntityType(), change.getOldValueJson());
                ObjectNode after = domains.values(change.getEntityType(), change.getNewValueJson());
                ObjectNode current;
                if (BranchDomains.TASK.equals(change.getEntityType())) {
                    Task task = domains.task(projectId, change.getEntityId());
                    row.put("label", task.getTitle());
                    current = domains.current(task, after);
                    if (current.equals(before)) taskAfter.computeIfAbsent(task.getId(), id -> after.objectNode()).setAll(after);
                } else {
                    BranchDomains.Line line = domains.line(projectId, change.getEntityId());
                    row.put("label", line.line().getName());
                    row.put("budgetName", line.budget().getName());
                    row.put("budgetVersion", line.budget().getVersion());
                    row.put("currency", line.line().getCurrency());
                    // The value the merge compares is the one of the line it would write (the revision copy, if any).
                    Optional<BranchDomains.Line> target = changes.mergeTargetIfAccepted(line);
                    locked = target.isEmpty();
                    current = domains.current(target.orElse(line).line(), after);
                    // Totals follow the budget the merge writes, so they are keyed by the target line.
                    if (!locked && current.equals(before)) lineAfter.put(target.get().line().getId(), after.get("plannedAmount").doubleValue());
                }
                state = locked ? "LOCKED" : current.equals(before) ? "READY" : "CHANGED";
                List<Map<String, Object>> fields = new ArrayList<>();
                for (String field : BranchDomains.names(after).stream().sorted().toList()) {
                    Map<String, Object> f = new LinkedHashMap<>();
                    f.put("field", field);
                    f.put("before", plain(before.get(field)));
                    f.put("proposed", plain(after.get(field)));
                    f.put("current", plain(current.get(field)));
                    fields.add(f);
                }
                row.put("fields", fields);
            } catch (ResourceNotFoundException missing) {
                state = "MISSING";
            } catch (BadRequestException unsupported) {
                state = "UNSUPPORTED";
            }
            if (!"READY".equals(state)) allReady = false;
            row.put("state", state);
            rows.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("branchId", branch.getId());
        result.put("rows", rows);
        Map<String, Object> impact = new LinkedHashMap<>();
        impact.put("schedule", schedule(projectId, taskAfter));
        if (changes.readsBudget(actor, projectId)) impact.put("budget", budget(projectId, lineAfter));
        result.put("impact", impact);
        if (baseline != null) result.put("baseline", baseline(baseline, taskAfter));
        // Proposals on budget lines the actor cannot see still count for the merge check.
        List<String> blockers = new ArrayList<>(changes.mergeBlockers(actor, projectId, branch));
        if (!allReady) blockers.add("CHANGED_SINCE_PROPOSAL");
        result.put("mergeBlockers", blockers);
        result.put("canMerge", blockers.isEmpty() && !"MERGED".equals(branch.getStatus()));
        return result;
    }

    /** End of the project (latest planned finish or deadline) and estimated hours, now and with the proposals. */
    private Map<String, Object> schedule(String projectId, Map<String, ObjectNode> taskAfter) {
        LocalDate endNow = null, endAfter = null;
        long effortNow = 0, effortAfter = 0;
        for (Task task : tasks.findByProjectId(projectId)) {
            if (task.isArchived()) continue;
            LocalDate end = end(task.getPlannedFinish(), task.getDeadline());
            Integer effort = task.getEstimatedEffort();
            ObjectNode after = taskAfter.get(task.getId());
            LocalDate endProposed = end;
            Integer effortProposed = effort;
            if (after != null) {
                LocalDateTime finish = after.has("plannedFinish") ? dateTime(after.get("plannedFinish")) : task.getPlannedFinish();
                LocalDate deadline = after.has("deadline") ? date(after.get("deadline")) : task.getDeadline();
                endProposed = end(finish, deadline);
                if (after.has("estimatedEffort")) effortProposed = after.get("estimatedEffort").isNull() ? null : after.get("estimatedEffort").intValue();
            }
            endNow = later(endNow, end);
            endAfter = later(endAfter, endProposed);
            effortNow += effort == null ? 0 : effort;
            effortAfter += effortProposed == null ? 0 : effortProposed;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("endNow", endNow);
        out.put("endAfter", endAfter);
        out.put("endShiftDays", endNow == null || endAfter == null ? null : ChronoUnit.DAYS.between(endNow, endAfter));
        out.put("effortHoursNow", Math.round(effortNow / 6.0) / 10.0);
        out.put("effortHoursAfter", Math.round(effortAfter / 6.0) / 10.0);
        out.put("tasksChanged", taskAfter.size());
        return out;
    }

    /** Planned totals of each budget the merge writes (the revision in progress, if any), by category, now and with the proposals. */
    private List<Map<String, Object>> budget(String projectId, Map<String, Double> lineAfter) {
        Map<String, BranchDomains.Line> touched = new LinkedHashMap<>();
        for (String lineId : lineAfter.keySet()) {
            BranchDomains.Line line = domains.line(projectId, lineId);
            touched.putIfAbsent(line.budget().getId(), line);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (BranchDomains.Line any : touched.values()) {
            ProjectBudget budget = any.budget();
            Map<String, double[]> byCategory = new TreeMap<>();
            double now = 0, after = 0;
            for (BudgetLine line : lines.findByBudgetIdOrderBySortOrderAsc(budget.getId())) {
                double planned = line.getPlannedAmount();
                double proposed = lineAfter.getOrDefault(line.getId(), planned);
                double[] sums = byCategory.computeIfAbsent(line.getCategory(), c -> new double[2]);
                sums[0] += planned;
                sums[1] += proposed;
                now += planned;
                after += proposed;
            }
            List<Map<String, Object>> categories = new ArrayList<>();
            byCategory.forEach((category, sums) -> {
                if (Math.abs(sums[1] - sums[0]) < 0.005) return;
                categories.add(Map.of("category", category, "plannedNow", round(sums[0]), "plannedAfter", round(sums[1])));
            });
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("budgetId", budget.getId());
            entry.put("name", budget.getName());
            entry.put("version", budget.getVersion());
            entry.put("status", budget.getStatus());
            entry.put("currency", budget.getCurrency());
            entry.put("plannedNow", round(now));
            entry.put("plannedAfter", round(after));
            entry.put("categories", categories);
            out.add(entry);
        }
        return out;
    }

    /** For each task the branch changes: the baseline's dates and effort against the proposal. */
    private Map<String, Object> baseline(Baseline baseline, Map<String, ObjectNode> taskAfter) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BaselineTaskSnapshot snapshot : baseline.getTaskSnapshots()) {
            Task task = snapshot.getTask();
            ObjectNode after = taskAfter.get(task.getId());
            if (after == null) continue;
            LocalDateTime finish = after.has("plannedFinish") ? dateTime(after.get("plannedFinish")) : task.getPlannedFinish();
            LocalDateTime start = after.has("plannedStart") ? dateTime(after.get("plannedStart")) : task.getPlannedStart();
            Integer effort = after.has("estimatedEffort") ? (after.get("estimatedEffort").isNull() ? null : after.get("estimatedEffort").intValue())
                    : task.getEstimatedEffort();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("taskId", task.getId());
            row.put("title", task.getTitle());
            row.put("baselineStart", snapshot.getPlannedStart());
            row.put("baselineFinish", snapshot.getPlannedFinish());
            row.put("baselineEffort", snapshot.getEstimatedEffort());
            row.put("proposedStart", start);
            row.put("proposedFinish", finish);
            row.put("proposedEffort", effort);
            row.put("finishVarianceDays", finish == null || snapshot.getPlannedFinish() == null ? null
                    : ChronoUnit.DAYS.between(snapshot.getPlannedFinish().toLocalDate(), finish.toLocalDate()));
            rows.add(row);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("baselineId", baseline.getId());
        out.put("name", baseline.getName());
        out.put("snapshotDate", baseline.getSnapshotDate());
        out.put("tasks", rows);
        return out;
    }

    private static LocalDate end(LocalDateTime finish, LocalDate deadline) {
        return later(finish == null ? null : finish.toLocalDate(), deadline);
    }

    private static LocalDate later(LocalDate a, LocalDate b) {
        if (a == null) return b;
        if (b == null) return a;
        return b.isAfter(a) ? b : a;
    }

    private static LocalDateTime dateTime(JsonNode node) {
        return node == null || node.isNull() ? null : LocalDateTime.parse(node.textValue());
    }

    private static LocalDate date(JsonNode node) {
        return node == null || node.isNull() ? null : LocalDate.parse(node.textValue());
    }

    private static Object plain(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isNumber()) return node.numberValue();
        return node.asText();
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}

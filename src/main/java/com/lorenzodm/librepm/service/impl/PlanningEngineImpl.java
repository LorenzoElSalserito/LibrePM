package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.dto.response.GanttTaskResponse;
import com.lorenzodm.librepm.core.entity.Dependency;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.repository.DependencyRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.WbsNodeRepository;
import com.lorenzodm.librepm.service.CapacityEngine;
import com.lorenzodm.librepm.service.PlanningEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Implementation of the planning engine (PRD-08).
 * Uses the Critical Path Method (CPM) with forward pass for leaves and bottom-up rollup for summaries.
 */
@Service
@Transactional
public class PlanningEngineImpl implements PlanningEngine {

    private static final Logger log = LoggerFactory.getLogger(PlanningEngineImpl.class);
    /** Ten years: a calendar with no working day cannot make a scan run forever. */
    private static final int MAX_SCAN_DAYS = 3660;

    private final TaskRepository taskRepository;
    private final DependencyRepository dependencyRepository;
    private final WbsNodeRepository wbsNodeRepository;
    private final CapacityEngine capacityEngine;

    public PlanningEngineImpl(TaskRepository taskRepository,
                              DependencyRepository dependencyRepository,
                              WbsNodeRepository wbsNodeRepository,
                              CapacityEngine capacityEngine) {
        this.taskRepository = taskRepository;
        this.dependencyRepository = dependencyRepository;
        this.wbsNodeRepository = wbsNodeRepository;
        this.capacityEngine = capacityEngine;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean wouldCreateCycle(String projectId, String predecessorId, String successorId) {
        List<Dependency> allDeps = dependencyRepository.findByProjectId(projectId);

        Map<String, List<String>> graph = new HashMap<>();
        for (Dependency dep : allDeps) {
            graph.computeIfAbsent(dep.getPredecessor().getId(), k -> new ArrayList<>())
                    .add(dep.getSuccessor().getId());
        }

        graph.computeIfAbsent(predecessorId, k -> new ArrayList<>()).add(successorId);

        Set<String> visited = new HashSet<>();
        return dfsReachable(successorId, predecessorId, graph, visited);
    }

    private boolean dfsReachable(String current, String target, Map<String, List<String>> graph, Set<String> visited) {
        if (current.equals(target)) return true;
        if (visited.contains(current)) return false;
        visited.add(current);
        List<String> successors = graph.getOrDefault(current, List.of());
        for (String successor : successors) {
            if (dfsReachable(successor, target, graph, visited)) return true;
        }
        return false;
    }

    /** Projects whose recalculation is held back on this thread until a batch ends. */
    private static final ThreadLocal<Set<String>> DEFERRED = ThreadLocal.withInitial(HashSet::new);

    @Override
    public <T> T recalculatingOnceAfter(String projectId, Supplier<T> work) {
        Set<String> deferred = DEFERRED.get();
        if (!deferred.add(projectId)) return work.get();
        T result;
        try {
            result = work.get();
        } finally {
            deferred.remove(projectId);
        }
        recalculatePlan(projectId);
        return result;
    }

    @Override
    public void recalculatePlan(String projectId) {
        if (DEFERRED.get().contains(projectId)) return;
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        List<Dependency> deps = dependencyRepository.findByProjectId(projectId);

        if (tasks.isEmpty()) return;

        Map<String, Task> taskMap = tasks.stream().collect(Collectors.toMap(Task::getId, t -> t));
        Map<String, List<Dependency>> incomingDeps = new HashMap<>();
        for (Dependency dep : deps) {
            incomingDeps.computeIfAbsent(dep.getSuccessor().getId(), k -> new ArrayList<>()).add(dep);
        }

        // 1. Filter only leaf tasks (non-summary) for CPM
        // Dependencies should ideally drive leaf tasks.
        List<Task> leafTasks = tasks.stream()
                .filter(t -> t.getType() != Task.Type.SUMMARY_TASK)
                .collect(Collectors.toList());

        // Topological sort setup
        Map<String, Integer> inDegree = new HashMap<>();
        Map<String, List<String>> adjacency = new HashMap<>();
        
        for (Task t : leafTasks) {
            inDegree.put(t.getId(), 0);
            adjacency.put(t.getId(), new ArrayList<>());
        }
        
        for (Dependency dep : deps) {
            if (taskMap.containsKey(dep.getPredecessor().getId()) && taskMap.containsKey(dep.getSuccessor().getId())) {
                 adjacency.computeIfAbsent(dep.getPredecessor().getId(), k -> new ArrayList<>()).add(dep.getSuccessor().getId());
                 inDegree.merge(dep.getSuccessor().getId(), 1, Integer::sum);
            }
        }

        Queue<String> queue = new LinkedList<>();
        for (Map.Entry<String, Integer> e : inDegree.entrySet()) {
            if (e.getValue() == 0) queue.add(e.getKey());
        }
        // Fallback for isolated tasks
        for (Task t : leafTasks) {
            if (!inDegree.containsKey(t.getId())) {
                queue.add(t.getId());
            }
        }

        List<Task> toUpdate = new ArrayList<>();
        Set<String> processed = new HashSet<>();
        Predicate<LocalDate> working = capacityEngine.workingDays();

        while (!queue.isEmpty()) {
            String taskId = queue.poll();
            if (processed.contains(taskId)) continue;
            processed.add(taskId);

            Task task = taskMap.get(taskId);
            if (task == null) continue;

            if (schedule(task, incomingDeps.getOrDefault(taskId, List.of()), taskMap, working)) toUpdate.add(task);

            // Propagate
            if (adjacency.containsKey(taskId)) {
                for (String successorId : adjacency.get(taskId)) {
                    inDegree.merge(successorId, -1, Integer::sum);
                    if (inDegree.get(successorId) == 0) queue.add(successorId);
                }
            }
        }

        // 2. Bottom-Up Rollup for Summary Tasks
        performRollup(tasks, toUpdate);
        
        if (!toUpdate.isEmpty()) {
            List<Task> uniqueUpdates = toUpdate.stream().distinct().collect(Collectors.toList());
            taskRepository.saveAll(uniqueUpdates);
            log.debug("Plan recalculated for project {}: {} tasks updated", projectId, uniqueUpdates.size());
        }
    }

    private void performRollup(List<Task> allTasks, List<Task> toUpdate) {
        // Build hierarchy map
        Map<String, List<Task>> childrenMap = new HashMap<>();
        for (Task t : allTasks) {
            if (t.getParentTask() != null) {
                childrenMap.computeIfAbsent(t.getParentTask().getId(), k -> new ArrayList<>()).add(t);
            }
        }

        List<Task> parents = allTasks.stream().filter(t -> childrenMap.containsKey(t.getId())).collect(Collectors.toList());
        
        // Multi-pass rollup to handle nested summaries
        for (int i = 0; i < 10; i++) {
            boolean passChanged = false;
            for (Task parent : parents) {
                List<Task> children = childrenMap.get(parent.getId());
                if (children == null || children.isEmpty()) continue;

                LocalDateTime minStart = null;
                LocalDateTime maxFinish = null;
                int totalEffort = 0;

                for (Task child : children) {
                    if (child.getPlannedStart() != null) {
                        if (minStart == null || child.getPlannedStart().isBefore(minStart)) {
                            minStart = child.getPlannedStart();
                        }
                    }
                    if (child.getPlannedFinish() != null) {
                        if (maxFinish == null || child.getPlannedFinish().isAfter(maxFinish)) {
                            maxFinish = child.getPlannedFinish();
                        }
                    }
                    if (child.getEstimatedEffort() != null) {
                        totalEffort += child.getEstimatedEffort();
                    }
                }

                if (!Objects.equals(minStart, parent.getPlannedStart())) {
                    parent.setPlannedStart(minStart);
                    passChanged = true;
                }
                if (!Objects.equals(maxFinish, parent.getPlannedFinish())) {
                    parent.setPlannedFinish(maxFinish);
                    passChanged = true;
                }
                if (parent.getEstimatedEffort() == null || parent.getEstimatedEffort() != totalEffort) {
                    parent.setEstimatedEffort(totalEffort);
                    passChanged = true;
                }
                
                if (passChanged) toUpdate.add(parent);
            }
            if (!passChanged) break;
        }
    }

    /**
     * Places one task after its predecessors and returns whether its dates changed. An AUTO task whose start is
     * earlier than its predecessors allow moves to the first working day they allow, keeping its length in working
     * days; it is never pulled earlier. A MANUAL task keeps its dates. A finish that is missing, or not after the
     * start, follows from the effort; a finish set after the start is kept.
     */
    private boolean schedule(Task task, List<Dependency> incoming, Map<String, Task> taskMap, Predicate<LocalDate> working) {
        LocalDateTime start = task.getPlannedStart();
        LocalDateTime finish = task.getPlannedFinish();
        boolean dated = start != null && finish != null && finish.isAfter(start);
        boolean fromEffort = task.getType() != Task.Type.SUMMARY_TASK
                && task.getEstimatedEffort() != null && task.getEstimatedEffort() > 0;
        int length = dated ? workingDaysBetween(start.toLocalDate(), finish.toLocalDate(), working) : 1;

        LocalDate earliest = null;
        if (task.getSchedulingMode() != Task.SchedulingMode.MANUAL) {
            for (Dependency dep : incoming) {
                LocalDate allowed = earliestStart(dep, taskMap.getOrDefault(dep.getPredecessor().getId(), dep.getPredecessor()), length, working);
                if (allowed != null && (earliest == null || allowed.isAfter(earliest))) earliest = allowed;
            }
        }

        if (earliest != null && (start == null || earliest.isAfter(start.toLocalDate()))) {
            LocalDateTime moved = earliest.atTime(start != null ? start.toLocalTime() : LocalTime.of(9, 0));
            if (dated) {
                finish = shift(earliest, length - 1, working).atTime(finish.toLocalTime());
            } else if (fromEffort) {
                finish = capacityEngine.addWorkingMinutes(moved, task.getEstimatedEffort());
            } else if (finish != null && finish.isBefore(moved)) {
                finish = moved;
            }
            start = moved;
        } else if (start != null && !dated && fromEffort) {
            finish = capacityEngine.addWorkingMinutes(start, task.getEstimatedEffort());
        }
        if (task.getType() == Task.Type.MILESTONE && start != null) finish = start;

        boolean changed = !Objects.equals(start, task.getPlannedStart()) || !Objects.equals(finish, task.getPlannedFinish());
        task.setPlannedStart(start);
        task.setPlannedFinish(finish);
        return changed;
    }

    /**
     * First day the successor may start because of one link. Lag and lead count in working days of eight hours.
     * Finish-to-start: the working day after the predecessor ends. Start-to-start: the day it starts.
     * Finish-to-finish and start-to-finish fix the successor's finish, so its start comes {@code length} working days earlier.
     */
    private static LocalDate earliestStart(Dependency dep, Task pred, int length, Predicate<LocalDate> working) {
        int lag = Math.round(((dep.getLag() != null ? dep.getLag() : 0) - (dep.getLead() != null ? dep.getLead() : 0)) / 480f);
        LocalDate predStart = pred.getPlannedStart() != null ? pred.getPlannedStart().toLocalDate() : null;
        LocalDate predFinish = pred.getPlannedFinish() != null ? pred.getPlannedFinish().toLocalDate() : predStart;
        return switch (dep.getType()) {
            case FINISH_TO_START -> predFinish == null ? null : shift(predFinish.plusDays(1), lag, working);
            case START_TO_START -> predStart == null ? null : shift(predStart, lag, working);
            case FINISH_TO_FINISH -> predFinish == null ? null : shift(shift(predFinish, lag, working), 1 - length, working);
            case START_TO_FINISH -> predStart == null ? null : shift(shift(predStart, lag, working), 1 - length, working);
        };
    }

    /** The first working day on or after {@code date}, then {@code days} working days later (earlier when negative). */
    static LocalDate shift(LocalDate date, int days, Predicate<LocalDate> working) {
        LocalDate day = date;
        int guard = 0;
        while (!working.test(day) && guard++ < MAX_SCAN_DAYS) day = day.plusDays(1);
        int step = days >= 0 ? 1 : -1;
        for (int left = Math.abs(days); left > 0 && guard++ < MAX_SCAN_DAYS; ) {
            day = day.plusDays(step);
            if (working.test(day)) left--;
        }
        return day;
    }

    /** Working days from {@code from} to {@code to}, both included; at least one. */
    static int workingDaysBetween(LocalDate from, LocalDate to, Predicate<LocalDate> working) {
        int days = 0;
        LocalDate day = from;
        for (int guard = 0; !day.isAfter(to) && guard < MAX_SCAN_DAYS; guard++, day = day.plusDays(1)) {
            if (working.test(day)) days++;
        }
        return Math.max(1, days);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> getCriticalPath(String projectId) {
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        List<Dependency> deps = dependencyRepository.findByProjectId(projectId);
        
        if (tasks.isEmpty()) return Set.of();

        // 1. Identify Project Finish
        LocalDateTime projectFinish = tasks.stream()
                .map(Task::getPlannedFinish)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        if (projectFinish == null) return Set.of();

        // 2. Build graph for backward pass
        Map<String, List<Task>> predecessors = new HashMap<>();
        Map<String, Task> taskMap = tasks.stream().collect(Collectors.toMap(Task::getId, t -> t));
        
        for (Dependency dep : deps) {
            predecessors.computeIfAbsent(dep.getSuccessor().getId(), k -> new ArrayList<>())
                    .add(dep.getPredecessor());
        }

        // 3. Simple Heuristic: A task is critical if it has zero float.
        // Float = Late Finish - Early Finish.
        // Calculating Late Finish involves backward pass from Project Finish.
        
        Map<String, LocalDateTime> lateFinish = new HashMap<>();
        Map<String, List<String>> successors = new HashMap<>(); // Reverse graph
        for (Dependency dep : deps) {
            successors.computeIfAbsent(dep.getPredecessor().getId(), k -> new ArrayList<>())
                    .add(dep.getSuccessor().getId());
        }

        // Init Late Finish to Project Finish for tasks with no successors
        for (Task t : tasks) {
            if (!successors.containsKey(t.getId()) || successors.get(t.getId()).isEmpty()) {
                lateFinish.put(t.getId(), projectFinish);
            }
        }

        // Topological sort reverse (or just iterative relaxation)
        // Since we don't have topo sort handy, let's use iterative relaxation
        boolean changed = true;
        int iterations = 0;
        while (changed && iterations < tasks.size() + 2) {
            changed = false;
            iterations++;
            for (Task t : tasks) {
                if (lateFinish.containsKey(t.getId())) {
                    LocalDateTime lf = lateFinish.get(t.getId());
                    // Calc LS = LF - Duration
                    // Duration approx:
                    long durationMins = (t.getEstimatedEffort() != null) ? t.getEstimatedEffort() : 0;
                    LocalDateTime ls = lf.minusMinutes(durationMins); // Simplified without calendar

                    // Propagate to predecessors
                    if (predecessors.containsKey(t.getId())) {
                        for (Task pred : predecessors.get(t.getId())) {
                            // Pred LF = min(Succ LS)
                            // Basic FS logic: Pred LF = Succ LS
                            LocalDateTime currentPredLF = lateFinish.get(pred.getId());
                            if (currentPredLF == null || ls.isBefore(currentPredLF)) {
                                lateFinish.put(pred.getId(), ls);
                                changed = true;
                            }
                        }
                    }
                }
            }
        }

        Set<String> criticalPath = new HashSet<>();
        for (Task t : tasks) {
            if (t.getPlannedFinish() == null) continue;
            LocalDateTime lf = lateFinish.get(t.getId());
            if (lf != null) {
                // Allow small tolerance (e.g. 1 minute)
                if (!lf.isAfter(t.getPlannedFinish().plusMinutes(1))) {
                    criticalPath.add(t.getId());
                }
            }
        }
        
        return criticalPath;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GanttTaskResponse> buildGanttData(String projectId) {
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        List<Dependency> deps = dependencyRepository.findByProjectId(projectId);
        Set<String> criticalIds = getCriticalPath(projectId);

        Map<String, String> wbsCodes = new HashMap<>();
        wbsNodeRepository.findByProjectIdOrderBySortOrderAsc(projectId)
                .forEach(node -> {
                    if (node.getTask() != null) {
                        wbsCodes.put(node.getTask().getId(), node.getWbsCode());
                    }
                });

        Map<String, List<GanttTaskResponse.DependencyRef>> depRefs = new HashMap<>();
        for (Dependency dep : deps) {
            String successorId = dep.getSuccessor().getId();
            depRefs.computeIfAbsent(successorId, k -> new ArrayList<>())
                    .add(new GanttTaskResponse.DependencyRef(
                            dep.getId(),
                            dep.getPredecessor().getId(),
                            dep.getType().name(),
                            dep.getLag(),
                            dep.getLead()
                    ));
        }

        return tasks.stream()
                .filter(t -> !t.isArchived())
                .sorted(Comparator.comparingInt(Task::getSortOrder))
                .map(t -> {
                        // The progress a person set wins; otherwise it is estimated from the checklist, else from effort.
                        int progress = 0;
                        if (t.getProgress() != null) {
                            progress = Math.max(0, Math.min(100, t.getProgress()));
                        } else if (t.getChecklistItems() != null && !t.getChecklistItems().isEmpty()) {
                            long done = t.getChecklistItems().stream()
                                    .filter(ci -> ci.isDone()).count();
                            progress = (int) (done * 100 / t.getChecklistItems().size());
                        } else if (t.getEstimatedEffort() != null && t.getEstimatedEffort() > 0
                                   && t.getActualEffort() != null && t.getActualEffort() > 0) {
                            progress = Math.min(100, t.getActualEffort() * 100 / t.getEstimatedEffort());
                        }
                        // Completed status → 100%
                        if (t.getStatus() != null && t.getStatus().isCompleted()) {
                            progress = 100;
                        }

                        return new GanttTaskResponse(
                                t.getId(),
                                t.getTitle(),
                                t.getType().name(),
                                t.getStatus() != null ? t.getStatus().getName() : null,
                                t.getStatus() != null ? t.getStatus().getColor() : null,
                                t.getPriority() != null ? t.getPriority().getName() : null,
                                t.getPriority() != null ? t.getPriority().getLevel() : 0,
                                t.getPlannedStart(),
                                t.getPlannedFinish(),
                                t.getDeadline(),
                                t.getCreatedAt(),
                                t.getEstimatedEffort(),
                                t.getActualEffort(),
                                progress,
                                t.getParentTask() != null ? t.getParentTask().getId() : null,
                                wbsCodes.get(t.getId()),
                                t.getSortOrder(),
                                t.isBlocked(),
                                criticalIds.contains(t.getId()),
                                depRefs.getOrDefault(t.getId(), List.of()),
                                t.getSchedulingMode().name()
                        );
                })
                .collect(Collectors.toList());
    }
}

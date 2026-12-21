package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.GrantVocabulary;
import com.lorenzodm.librepm.core.entity.ObligationRecord;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ReportingPeriod;
import com.lorenzodm.librepm.core.entity.RiskRegisterEntry;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.TaskStatus;
import com.lorenzodm.librepm.repository.ObligationRecordRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.ReportingPeriodRepository;
import com.lorenzodm.librepm.repository.RiskRegisterEntryRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The metrics dashboards and reports are built from, declared once. Every metric is an aggregate of a project or of
 * the projects a person may read: none has a person as its dimension, so nothing here ranks or scores people. A
 * metric needs a permission of its own (budget figures need BUDGET_READ, grant figures GRANT_READ) and is left out
 * for whoever lacks it.
 */
@Service
public class MetricRegistry {

    public enum Unit { COUNT, PERCENT, MONEY, DAYS, HOURS }

    /** Which way is good: a higher completion, a lower number of overdue tasks. */
    public enum Better { HIGHER, LOWER }

    public enum Level { OK, WARNING, CRITICAL, NONE }

    /**
     * One metric: its stable id (also the end of its translation key, {@code metric.<id>}), unit, good direction,
     * the permission it needs and the thresholds of warning and critical, compared in its good direction.
     */
    public record Definition(String id, Unit unit, Better better, String permission, Double warning, Double critical) {
    }

    /** A metric's value for a project or the portfolio; {@code value} null when there is nothing to measure yet. */
    public record Value(String id, Unit unit, Better better, Double value, String currency, Level level) {
    }

    /** One project's metrics, as the portfolio lists them. */
    public record ProjectMetrics(String projectId, String name, List<Value> metrics) {
    }

    /** What one project's metrics are computed from, read once. */
    record Facts(Project project, List<Task> tasks, LocalDate today, Map<String, Object> finance,
                 List<ObligationRecord> obligations, List<ReportingPeriod> periods, List<RiskRegisterEntry> risks) {
    }

    private record Metric(Definition definition, Function<Facts, Double> compute) {
    }

    private static final String PROJECT_READ = "PROJECT_READ";
    private static final String BUDGET_READ = "BUDGET_READ";
    private static final String GRANT_READ = "GRANT_READ";
    /** Obligations and reports falling due within this many days count as due soon. */
    static final int DUE_SOON_DAYS = 30;

    private final List<Metric> metrics = List.of(
            metric("completion", Unit.PERCENT, Better.HIGHER, PROJECT_READ, null, null, MetricRegistry::completion),
            metric("overdue_tasks", Unit.COUNT, Better.LOWER, PROJECT_READ, null, null, f -> (double) overdue(f).size()),
            metric("late_milestones", Unit.COUNT, Better.LOWER, PROJECT_READ, 1.0, 3.0, f -> (double) lateMilestones(f).size()),
            metric("milestone_slippage_days", Unit.DAYS, Better.LOWER, PROJECT_READ, 1.0, 15.0, MetricRegistry::slippage),
            metric("high_risks", Unit.COUNT, Better.LOWER, PROJECT_READ, 1.0, 3.0, MetricRegistry::highRisks),
            metric("budget_planned", Unit.MONEY, Better.HIGHER, BUDGET_READ, null, null, f -> money(f, "totalPlanned")),
            metric("budget_actual", Unit.MONEY, Better.LOWER, BUDGET_READ, null, null, f -> money(f, "totalActual")),
            metric("budget_variance", Unit.MONEY, Better.HIGHER, BUDGET_READ, null, null, f -> money(f, "variance")),
            metric("budget_burn", Unit.PERCENT, Better.LOWER, BUDGET_READ, 80.0, 100.0, f -> money(f, "burnRate")),
            metric("labour_hours", Unit.HOURS, Better.HIGHER, BUDGET_READ, null, null, f -> money(f, "laborHours")),
            metric("labour_cost", Unit.MONEY, Better.LOWER, BUDGET_READ, null, null, f -> money(f, "laborCost")),
            metric("funding_coverage", Unit.PERCENT, Better.HIGHER, BUDGET_READ, 100.0, 50.0, f -> money(f, "fundingCoverage")),
            metric("obligations_due_soon", Unit.COUNT, Better.LOWER, GRANT_READ, null, null, MetricRegistry::obligationsDueSoon),
            metric("obligations_overdue", Unit.COUNT, Better.LOWER, GRANT_READ, 1.0, 1.0, MetricRegistry::obligationsOverdue),
            metric("reports_overdue", Unit.COUNT, Better.LOWER, GRANT_READ, 1.0, 1.0, MetricRegistry::reportsOverdue));

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final ObligationRecordRepository obligations;
    private final ReportingPeriodRepository periods;
    private final RiskRegisterEntryRepository risks;
    private final FinanceReportService finance;
    private final ProjectAccess access;

    public MetricRegistry(ProjectRepository projects, TaskRepository tasks, ObligationRecordRepository obligations,
                          ReportingPeriodRepository periods, RiskRegisterEntryRepository risks, FinanceReportService finance,
                          ProjectAccess access) {
        this.projects = projects;
        this.tasks = tasks;
        this.obligations = obligations;
        this.periods = periods;
        this.risks = risks;
        this.finance = finance;
        this.access = access;
    }

    public List<Definition> definitions() {
        return metrics.stream().map(Metric::definition).toList();
    }

    /** The metrics of one project the actor may see; the caller has checked that the actor reads the project. */
    @Transactional(readOnly = true)
    public List<Value> project(String actor, String projectId) {
        Project project = projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        return values(actor, facts(actor, project, LocalDate.now()));
    }

    /**
     * The metrics of every active project the actor reads, by name: what portfolio views and reports add up. Money is
     * never summed across projects here, as budgets may be in different currencies.
     */
    @Transactional(readOnly = true)
    public List<ProjectMetrics> portfolio(String actor) {
        LocalDate today = LocalDate.now();
        return projects.findAllById(access.readableProjects(actor)).stream()
                .filter(project -> !project.isArchived())
                .sorted(Comparator.comparing(Project::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(Project::getId))
                .map(project -> new ProjectMetrics(project.getId(), project.getName(), values(actor, facts(actor, project, today))))
                .toList();
    }

    /** A task or milestone past its day, as the overdue and late-milestone metrics count it. */
    public record LateTask(String id, String title, String projectId, String projectName, LocalDate due, String priority) {
    }

    /** The overdue tasks and the late milestones of the projects the actor reads, earliest first, at most {@code limit} each. */
    public record Late(long overdueTotal, List<LateTask> overdue, long lateMilestonesTotal, List<LateTask> lateMilestones) {
    }

    @Transactional(readOnly = true)
    public Late late(String actor, int limit) {
        LocalDate today = LocalDate.now();
        List<LateTask> overdue = new ArrayList<>();
        List<LateTask> milestones = new ArrayList<>();
        for (Project project : projects.findAllById(access.readableProjects(actor))) {
            if (project.isArchived()) continue;
            Facts f = new Facts(project, tasks.findByProjectId(project.getId()), today, Map.of(), List.of(), List.of(), List.of());
            overdue(f).forEach(t -> overdue.add(late(t, project, t.getDeadline())));
            lateMilestones(f).forEach(t -> milestones.add(late(t, project, due(t))));
        }
        Comparator<LateTask> earliest = Comparator.comparing(LateTask::due).thenComparing(LateTask::title).thenComparing(LateTask::id);
        overdue.sort(earliest);
        milestones.sort(earliest);
        return new Late(overdue.size(), List.copyOf(overdue.subList(0, Math.min(limit, overdue.size()))),
                milestones.size(), List.copyOf(milestones.subList(0, Math.min(limit, milestones.size()))));
    }

    private static LateTask late(Task task, Project project, LocalDate due) {
        return new LateTask(task.getId(), task.getTitle(), project.getId(), project.getName(), due,
                task.getPriority() == null ? null : task.getPriority().getName());
    }

    Facts facts(String actor, Project project, LocalDate today) {
        String id = project.getId();
        boolean budget = access.has(actor, id, BUDGET_READ);
        boolean grants = access.has(actor, id, GRANT_READ);
        return new Facts(project, tasks.findByProjectId(id), today,
                budget ? finance.summary(id) : Map.of(),
                grants ? obligations.findByProjectIdOrderByDeadlineAsc(id) : List.of(),
                grants ? periods.findByProjectIdOrderByDueDateAsc(id) : List.of(),
                risks.findByProjectId(id));
    }

    private List<Value> values(String actor, Facts facts) {
        List<Value> values = new ArrayList<>();
        for (Metric metric : metrics) {
            Definition d = metric.definition();
            if (!PROJECT_READ.equals(d.permission()) && !access.has(actor, facts.project().getId(), d.permission())) continue;
            Double value = metric.compute().apply(facts);
            String currency = d.unit() == Unit.MONEY ? (String) facts.finance().get("currency") : null;
            values.add(new Value(d.id(), d.unit(), d.better(), value, currency, level(d, value, facts)));
        }
        return values;
    }

    /**
     * Overdue tasks follow the project's own threshold, as its health does, and budget burn the budget's alert share;
     * the rest their declared thresholds.
     */
    static Level level(Definition d, Double value, Facts facts) {
        if (value == null) return Level.NONE;
        if (d.id().equals("overdue_tasks")) {
            return Level.valueOf(Project.healthFor(value.longValue(), facts.project().getOverdueWarningThreshold()).name());
        }
        if (d.warning() == null) return Level.NONE;
        // Budget burn warns at the budget's own alert share, as its notification does.
        double warning = d.id().equals("budget_burn") && facts.finance().get("alertThreshold") instanceof Number n ? n.doubleValue() : d.warning();
        boolean lower = d.better() == Better.LOWER;
        if (lower ? value >= d.critical() : value < d.critical()) return Level.CRITICAL;
        if (lower ? value >= warning : value < warning) return Level.WARNING;
        return Level.OK;
    }

    private static Metric metric(String id, Unit unit, Better better, String permission, Double warning, Double critical,
                                 Function<Facts, Double> compute) {
        return new Metric(new Definition(id, unit, better, permission, warning, critical), compute);
    }

    static boolean open(Task task) {
        if (task.isArchived()) return false;
        TaskStatus status = task.getStatus();
        return status == null || (status.getCategory() != TaskStatus.Category.DONE && status.getCategory() != TaskStatus.Category.ARCHIVED);
    }

    private static Double completion(Facts f) {
        List<Task> counted = f.tasks().stream().filter(t -> !t.isArchived()).toList();
        if (counted.isEmpty()) return null;
        long done = counted.stream().filter(t -> !open(t)).count();
        return round(done * 100.0 / counted.size());
    }

    static List<Task> overdue(Facts f) {
        return f.tasks().stream().filter(t -> open(t) && t.getDeadline() != null && t.getDeadline().isBefore(f.today())).toList();
    }

    /** The day a milestone is due: its deadline, or else its planned finish. */
    static LocalDate due(Task task) {
        if (task.getDeadline() != null) return task.getDeadline();
        return task.getPlannedFinish() == null ? null : task.getPlannedFinish().toLocalDate();
    }

    /** Open milestones whose day has passed. */
    static List<Task> lateMilestones(Facts f) {
        return f.tasks().stream().filter(t -> t.getType() == Task.Type.MILESTONE && open(t))
                .filter(t -> due(t) != null && due(t).isBefore(f.today())).toList();
    }

    /** How many days the latest milestone is behind; 0 when none is late, nothing when the project has none. */
    private static Double slippage(Facts f) {
        if (f.tasks().stream().noneMatch(t -> t.getType() == Task.Type.MILESTONE && !t.isArchived())) return null;
        return (double) lateMilestones(f).stream().mapToLong(t -> ChronoUnit.DAYS.between(due(t), f.today())).max().orElse(0);
    }

    private static Double highRisks(Facts f) {
        return (double) f.risks().stream().filter(r -> r.getImpact() == RiskRegisterEntry.RiskLevel.HIGH
                || r.getImpact() == RiskRegisterEntry.RiskLevel.CRITICAL).count();
    }

    /** A budget figure, or nothing when the project has no budget in force. */
    private static Double money(Facts f, String key) {
        if (!Boolean.TRUE.equals(f.finance().get("hasBudget"))) return null;
        Object value = f.finance().get(key);
        return value instanceof Number n ? round(n.doubleValue()) : null;
    }

    public static boolean pending(ObligationRecord o) {
        return !GrantVocabulary.ObligationStatus.COMPLETED.name().equals(o.getStatus());
    }

    private static Double obligationsDueSoon(Facts f) {
        LocalDate limit = f.today().plusDays(DUE_SOON_DAYS);
        return (double) f.obligations().stream().filter(o -> pending(o) && o.getDeadline() != null
                && !o.getDeadline().isBefore(f.today()) && !o.getDeadline().isAfter(limit)).count();
    }

    private static Double obligationsOverdue(Facts f) {
        return (double) f.obligations().stream().filter(o -> pending(o) && o.getDeadline() != null && o.getDeadline().isBefore(f.today())).count();
    }

    public static boolean submitted(ReportingPeriod p) {
        return GrantVocabulary.ReportingStatus.SUBMITTED.name().equals(p.getStatus())
                || GrantVocabulary.ReportingStatus.ACCEPTED.name().equals(p.getStatus());
    }

    private static Double reportsOverdue(Facts f) {
        return (double) f.periods().stream().filter(p -> !submitted(p) && p.getDueDate() != null && p.getDueDate().isBefore(f.today())).count();
    }

    static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}

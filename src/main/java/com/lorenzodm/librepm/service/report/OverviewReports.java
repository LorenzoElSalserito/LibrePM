package com.lorenzodm.librepm.service.report;

import com.lorenzodm.librepm.api.dto.response.WorkloadSliceResponse;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.FundingSource;
import com.lorenzodm.librepm.core.entity.GrantVocabulary;
import com.lorenzodm.librepm.core.entity.ObligationRecord;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ReportingPeriod;
import com.lorenzodm.librepm.repository.FundingSourceRepository;
import com.lorenzodm.librepm.repository.ObligationRecordRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.ReportingPeriodRepository;
import com.lorenzodm.librepm.service.FinanceReportService;
import com.lorenzodm.librepm.service.MetricRegistry;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.WorkloadService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The grant health of a project and the light portfolio of the projects a person reads, from the same rules as the
 * metric registry. Only aggregates: the load of a project's team is summed, never per person and never as a count of
 * people over capacity (PRD-08), and shown only when the team is large enough not to point at anyone.
 */
@Service
@Transactional(readOnly = true)
public class OverviewReports {

    /** Below this many people a team's summed load would describe someone in particular, so it is left out. */
    static final int MIN_TEAM_FOR_LOAD = 3;

    private final ProjectRepository projects;
    private final ObligationRecordRepository obligations;
    private final ReportingPeriodRepository periods;
    private final FundingSourceRepository funding;
    private final FinanceReportService finance;
    private final MetricRegistry metrics;
    private final WorkloadService workload;
    private final ProjectAccess access;

    public OverviewReports(ProjectRepository projects, ObligationRecordRepository obligations, ReportingPeriodRepository periods,
                           FundingSourceRepository funding, FinanceReportService finance, MetricRegistry metrics,
                           WorkloadService workload, ProjectAccess access) {
        this.projects = projects;
        this.obligations = obligations;
        this.periods = periods;
        this.funding = funding;
        this.finance = finance;
        this.metrics = metrics;
        this.workload = workload;
        this.access = access;
    }

    /** Grant health; the caller has checked GRANT_READ. Funding figures appear only with BUDGET_READ as well. */
    public Report grants(String actor, String projectId, ReportLabels l, LocalDate today) {
        Project project = projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        List<Report.Section> sections = new ArrayList<>();
        if (access.has(actor, projectId, "BUDGET_READ")) {
            Map<String, Object> summary = finance.summary(projectId);
            if (Boolean.TRUE.equals(summary.get("hasBudget"))) {
                String currency = (String) summary.get("currency");
                sections.add(new Report.Section(l.get("grants.coverage"), List.of(Report.Column.money(l.get("col.budgetPlanned"), currency),
                        Report.Column.money(l.get("col.funding"), currency), Report.Column.of(l.get("col.coverage"), Report.Kind.PERCENT),
                        Report.Column.money(l.get("col.gap"), currency), Report.Column.of(l.get("col.otherCurrencies"), Report.Kind.INTEGER)),
                        List.of(List.of(summary.get("totalPlanned"), summary.get("totalFunding"), ProjectReports.round(((Number) summary.get("fundingCoverage")).doubleValue()),
                                summary.get("fundingGap"), summary.get("fundingInOtherCurrencies")))));
            }
            List<List<Object>> sources = new ArrayList<>();
            for (FundingSource source : funding.findByProjectIdOrderByNameAsc(projectId)) {
                List<Object> row = new ArrayList<>();
                row.add(source.getName());
                row.add(l.get("fundingType." + source.getType()));
                row.add(l.get("fundingStatus." + source.getStatus()));
                row.add(source.getCurrency());
                row.add(source.getTotalAmount());
                sources.add(row);
            }
            sections.add(new Report.Section(l.get("grants.sources"), List.of(Report.Column.text(l.get("col.source")), Report.Column.text(l.get("col.type")),
                    Report.Column.text(l.get("col.status")), Report.Column.text(l.get("currency")), Report.Column.of(l.get("col.amount"), Report.Kind.DECIMAL)), sources));
        }

        List<ObligationRecord> obligationList = obligations.findByProjectIdOrderByDeadlineAsc(projectId);
        List<List<Object>> byStatus = new ArrayList<>();
        for (GrantVocabulary.ObligationStatus status : GrantVocabulary.ObligationStatus.values()) {
            List<ObligationRecord> with = obligationList.stream().filter(o -> status.name().equals(o.getStatus())).toList();
            byStatus.add(List.of(l.get("obligationStatus." + status.name()), with.size(), with.stream().filter(o -> late(o, today)).count()));
        }
        sections.add(new Report.Section(l.get("grants.obligationsByStatus"), List.of(Report.Column.text(l.get("col.status")),
                Report.Column.of(l.get("col.count"), Report.Kind.INTEGER), Report.Column.of(l.get("col.overdue"), Report.Kind.INTEGER)), byStatus));

        List<ReportingPeriod> periodList = periods.findByProjectIdOrderByDueDateAsc(projectId);
        List<List<Object>> periodRows = new ArrayList<>();
        for (ReportingPeriod period : periodList) {
            periodRows.add(Arrays.asList(period.getName(), period.getPeriodStart(), period.getPeriodEnd(), period.getDueDate(),
                    l.get("reportingStatus." + period.getStatus()), l.get(late(period, today) ? "yes" : "no")));
        }
        sections.add(new Report.Section(l.get("grants.periods"), List.of(Report.Column.text(l.get("col.name")), Report.Column.of(l.get("col.start"), Report.Kind.DATE),
                Report.Column.of(l.get("col.end"), Report.Kind.DATE), Report.Column.of(l.get("col.due"), Report.Kind.DATE),
                Report.Column.text(l.get("col.status")), Report.Column.text(l.get("col.overdue"))), periodRows));

        // What is still to be done, by day: obligations not completed and reports not yet sent, both with a day.
        List<List<Object>> deadlines = new ArrayList<>();
        obligationList.stream().filter(o -> MetricRegistry.pending(o) && o.getDeadline() != null).forEach(o -> deadlines.add(List.of(
                l.get("kind.OBLIGATION"), o.getTitle(), o.getDeadline(), l.get("obligationStatus." + o.getStatus()), l.get(late(o, today) ? "yes" : "no"))));
        periodList.stream().filter(p -> !MetricRegistry.submitted(p) && p.getDueDate() != null).forEach(p -> deadlines.add(List.of(
                l.get("kind.REPORT"), p.getName(), p.getDueDate(), l.get("reportingStatus." + p.getStatus()), l.get(late(p, today) ? "yes" : "no"))));
        deadlines.sort(Comparator.comparing((List<Object> row) -> (LocalDate) row.get(2)).thenComparing(row -> (String) row.get(1)));
        sections.add(new Report.Section(l.get("grants.deadlines"), List.of(Report.Column.text(l.get("col.kind")), Report.Column.text(l.get("col.title")),
                Report.Column.of(l.get("col.date"), Report.Kind.DATE), Report.Column.text(l.get("col.status")), Report.Column.text(l.get("col.overdue"))), deadlines));

        return new Report(l.get("grants.title") + " — " + project.getName(),
                List.of(new Report.Fact(l.get("project"), project.getName()), new Report.Fact(l.get("generated"), l.day(today))), sections);
    }

    /**
     * Every active project the person reads, by name: health (the worst level of overdue tasks, late milestones and
     * high risks, as the dashboard shows it), the metrics they may see and the team's summed load this month.
     */
    public Report portfolio(String actor, ReportLabels l, LocalDate today) {
        List<MetricRegistry.ProjectMetrics> all = metrics.portfolio(actor);
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        List<List<Object>> rows = new ArrayList<>();
        for (MetricRegistry.ProjectMetrics project : all) {
            Map<String, MetricRegistry.Value> m = new HashMap<>();
            project.metrics().forEach(v -> m.put(v.id(), v));
            MetricRegistry.Level worst = MetricRegistry.Level.NONE;
            for (String id : List.of("overdue_tasks", "late_milestones", "high_risks")) {
                MetricRegistry.Value v = m.get(id);
                if (v != null && severity(v.level()) > severity(worst)) worst = v.level();
            }
            List<WorkloadSliceResponse> team = workload.getProjectWorkload(actor, project.projectId(), monthStart, monthEnd);
            Double capacity = null, assigned = null, load = null;
            if (team.size() >= MIN_TEAM_FOR_LOAD) {
                capacity = ProjectReports.round(team.stream().mapToInt(WorkloadSliceResponse::availableMinutes).sum() / 60.0);
                assigned = ProjectReports.round(team.stream().mapToInt(WorkloadSliceResponse::assignedEffortMinutes).sum() / 60.0);
                load = capacity > 0 ? ProjectReports.round(assigned / capacity * 100) : null;
            }
            rows.add(Arrays.asList(project.name(), l.get("level." + worst.name()), value(m, "completion"), value(m, "overdue_tasks"),
                    value(m, "late_milestones"), value(m, "milestone_slippage_days"), value(m, "high_risks"),
                    m.containsKey("budget_planned") ? m.get("budget_planned").currency() : null,
                    value(m, "budget_planned"), value(m, "budget_actual"), value(m, "funding_coverage"),
                    value(m, "obligations_overdue"), value(m, "reports_overdue"), capacity, assigned, load));
        }
        List<Report.Column> columns = List.of(Report.Column.text(l.get("project")), Report.Column.text(l.get("col.health")),
                Report.Column.of(l.get("col.completion"), Report.Kind.PERCENT), Report.Column.of(l.get("col.overdueTasks"), Report.Kind.INTEGER),
                Report.Column.of(l.get("col.lateMilestones"), Report.Kind.INTEGER), Report.Column.of(l.get("col.slippage"), Report.Kind.INTEGER),
                Report.Column.of(l.get("col.highRisks"), Report.Kind.INTEGER), Report.Column.text(l.get("currency")),
                Report.Column.of(l.get("col.budgetPlanned"), Report.Kind.DECIMAL), Report.Column.of(l.get("col.budgetActual"), Report.Kind.DECIMAL),
                Report.Column.of(l.get("col.coverage"), Report.Kind.PERCENT), Report.Column.of(l.get("col.obligationsOverdue"), Report.Kind.INTEGER),
                Report.Column.of(l.get("col.reportsOverdue"), Report.Kind.INTEGER), Report.Column.of(l.get("col.teamCapacity"), Report.Kind.HOURS),
                Report.Column.of(l.get("col.teamAssigned"), Report.Kind.HOURS), Report.Column.of(l.get("col.teamLoad"), Report.Kind.PERCENT));
        return new Report(l.get("portfolio.title"), List.of(new Report.Fact(l.get("portfolio.projects"), String.valueOf(all.size())),
                new Report.Fact(l.get("generated"), l.day(today))), List.of(new Report.Section(l.get("portfolio.projects"), columns, rows)));
    }

    private static Double value(Map<String, MetricRegistry.Value> metrics, String id) {
        MetricRegistry.Value v = metrics.get(id);
        return v == null ? null : v.value();
    }

    private static int severity(MetricRegistry.Level level) {
        return switch (level) { case NONE -> 0; case OK -> 1; case WARNING -> 2; case CRITICAL -> 3; };
    }

    private static boolean late(ObligationRecord o, LocalDate today) {
        return MetricRegistry.pending(o) && o.getDeadline() != null && o.getDeadline().isBefore(today);
    }

    private static boolean late(ReportingPeriod p, LocalDate today) {
        return !MetricRegistry.submitted(p) && p.getDueDate() != null && p.getDueDate().isBefore(today);
    }
}

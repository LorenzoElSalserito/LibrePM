package com.lorenzodm.librepm.service.report;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.BudgetLine;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ProjectBudget;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.TimeEntryRepository;
import com.lorenzodm.librepm.service.FinanceBudgetService;
import com.lorenzodm.librepm.service.FinanceReportService;
import com.lorenzodm.librepm.service.ProjectRateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The reports of one project built from the same figures as its screens: the budget in force (by category and by
 * line) and time and costs over a period (by month and kind of work). Only aggregates: no row is about a person.
 * The caller has checked that the actor reads the project's budget.
 */
@Service
@Transactional(readOnly = true)
public class ProjectReports {

    private final ProjectRepository projects;
    private final FinanceBudgetService budgets;
    private final BudgetLineRepository lines;
    private final FinanceReportService finance;
    private final TimeEntryRepository timeEntries;
    private final ProjectRateService rates;

    public ProjectReports(ProjectRepository projects, FinanceBudgetService budgets, BudgetLineRepository lines,
                          FinanceReportService finance, TimeEntryRepository timeEntries, ProjectRateService rates) {
        this.projects = projects;
        this.budgets = budgets;
        this.lines = lines;
        this.finance = finance;
        this.timeEntries = timeEntries;
        this.rates = rates;
    }

    public Report budget(String projectId, ReportLabels l, LocalDate today) {
        Project project = project(projectId);
        List<Report.Fact> facts = new ArrayList<>();
        facts.add(new Report.Fact(l.get("project"), project.getName()));
        Optional<ProjectBudget> reference = budgets.reference(projectId);
        if (reference.isEmpty()) {
            facts.add(new Report.Fact(l.get("budget.name"), l.get("budget.none")));
            facts.add(new Report.Fact(l.get("generated"), l.day(today)));
            return new Report(l.get("budget.title") + " — " + project.getName(), facts, List.of());
        }
        ProjectBudget budget = reference.get();
        String currency = budget.getCurrency();
        facts.add(new Report.Fact(l.get("budget.name"), budget.getName()));
        facts.add(new Report.Fact(l.get("budget.version"), String.valueOf(budget.getVersion())));
        facts.add(new Report.Fact(l.get("budget.status"), l.get("budgetStatus." + budget.getStatus())));
        facts.add(new Report.Fact(l.get("currency"), currency));
        facts.add(new Report.Fact(l.get("generated"), l.day(today)));

        List<BudgetLine> budgetLines = lines.findByBudgetIdOrderBySortOrderAsc(budget.getId());
        List<Report.Column> amounts = List.of(Report.Column.money(l.get("col.planned"), currency), Report.Column.money(l.get("col.actual"), currency),
                Report.Column.money(l.get("col.committed"), currency), Report.Column.money(l.get("col.forecast"), currency),
                Report.Column.money(l.get("col.variance"), currency), Report.Column.of(l.get("col.used"), Report.Kind.PERCENT));

        List<List<Object>> totals = List.of(amounts(budgetLines));
        Map<String, List<BudgetLine>> byCategory = new TreeMap<>();
        budgetLines.forEach(line -> byCategory.computeIfAbsent(line.getCategory(), c -> new ArrayList<>()).add(line));
        List<List<Object>> categories = new ArrayList<>();
        byCategory.forEach((category, group) -> {
            List<Object> row = new ArrayList<>();
            row.add(l.get("category." + category));
            row.addAll(amounts(group));
            categories.add(row);
        });
        categories.sort(Comparator.comparing(row -> ((String) row.get(0)).toLowerCase(l.locale())));
        List<List<Object>> rows = new ArrayList<>();
        for (BudgetLine line : budgetLines) {
            List<Object> row = new ArrayList<>();
            row.add(line.getName());
            row.add(l.get("category." + line.getCategory()));
            row.addAll(amounts(List.of(line)));
            rows.add(row);
        }
        return new Report(l.get("budget.title") + " — " + project.getName(), facts, List.of(
                new Report.Section(l.get("budget.totals"), amounts, totals),
                new Report.Section(l.get("budget.byCategory"), with(Report.Column.text(l.get("col.category")), amounts), categories),
                new Report.Section(l.get("budget.lines"), with(List.of(Report.Column.text(l.get("col.line")), Report.Column.text(l.get("col.category"))), amounts), rows)));
    }

    /**
     * Time and costs from {@code from} to {@code to} included: the totals of each month as the finance report counts
     * them, the hours and labour cost by kind of work, and the recorded costs by category.
     */
    @SuppressWarnings("unchecked")
    public Report timeAndCost(String projectId, LocalDate from, LocalDate to, ReportLabels l, LocalDate today) {
        Project project = project(projectId);
        Map<String, Object> period = finance.report(projectId, from, to);
        String currency = (String) period.get("currency");

        Map<YearMonth, Map<TimeEntry.Activity, double[]>> work = new TreeMap<>();
        ProjectRateService.Rates projectRates = rates.ratesOf(projectId);
        for (TimeEntry entry : timeEntries.findByProjectBetween(projectId, from, to)) {
            int minutes = entry.getDurationMinutes() == null ? 0 : entry.getDurationMinutes();
            if (minutes == 0) continue;
            TimeEntry.Activity activity = entry.getActivity() == null ? TimeEntry.Activity.OTHER : entry.getActivity();
            double[] sums = work.computeIfAbsent(YearMonth.from(entry.getEntryDate()), m -> new EnumMap<>(TimeEntry.Activity.class))
                    .computeIfAbsent(activity, a -> new double[3]);
            sums[0] += minutes;
            Optional<Double> hourly = projectRates.hourly(entry);
            if (hourly.isPresent()) sums[2] += minutes / 60.0 * hourly.get();
            else sums[1] += minutes;
        }

        List<List<Object>> months = new ArrayList<>();
        List<List<Object>> byActivity = new ArrayList<>();
        List<List<Object>> byCategory = new ArrayList<>();
        for (Map<String, Object> month : (List<Map<String, Object>>) period.get("months")) {
            String name = (String) month.get("month");
            Map<TimeEntry.Activity, double[]> kinds = work.getOrDefault(YearMonth.parse(name), Map.of());
            double minutes = kinds.values().stream().mapToDouble(s -> s[0]).sum();
            months.add(List.of(name, round(minutes / 60.0), month.get("labor"), month.get("costs"), month.get("total")));
            kinds.forEach((activity, sums) -> byActivity.add(List.of(name, l.get("activity." + activity.name()),
                    round(sums[0] / 60.0), round(sums[1] / 60.0), round(sums[2]))));
            ((Map<String, Double>) month.get("byCategory")).forEach((category, amount) -> {
                if (amount != 0) byCategory.add(List.of(name, l.get("category." + category), amount));
            });
        }
        String title = l.get("timecost.title") + " — " + project.getName();
        List<Report.Fact> facts = List.of(new Report.Fact(l.get("project"), project.getName()),
                new Report.Fact(l.get("period"), l.day(from) + " – " + l.day(to)),
                new Report.Fact(l.get("currency"), currency),
                new Report.Fact(l.get("generated"), l.day(today)));
        Report.Column month = Report.Column.text(l.get("month"));
        return new Report(title, facts, List.of(
                new Report.Section(l.get("timecost.months"), List.of(month, Report.Column.of(l.get("col.hours"), Report.Kind.HOURS),
                        Report.Column.money(l.get("col.labourCost"), currency), Report.Column.money(l.get("col.recorded"), currency),
                        Report.Column.money(l.get("total"), currency)), months),
                new Report.Section(l.get("timecost.byActivity"), List.of(month, Report.Column.text(l.get("col.activity")),
                        Report.Column.of(l.get("col.hours"), Report.Kind.HOURS), Report.Column.of(l.get("col.unratedHours"), Report.Kind.HOURS),
                        Report.Column.money(l.get("col.labourCost"), currency)), byActivity),
                new Report.Section(l.get("timecost.costs"), List.of(month, Report.Column.text(l.get("col.category")),
                        Report.Column.money(l.get("col.amount"), currency)), byCategory)));
    }

    private Project project(String projectId) {
        return projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private static List<Object> amounts(List<BudgetLine> group) {
        double planned = group.stream().mapToDouble(BudgetLine::getPlannedAmount).sum();
        double actual = group.stream().mapToDouble(BudgetLine::getActualAmount).sum();
        double committed = group.stream().mapToDouble(BudgetLine::getCommittedAmount).sum();
        double forecast = group.stream().mapToDouble(BudgetLine::getForecastAmount).sum();
        List<Object> row = new ArrayList<>();
        row.add(round(planned));
        row.add(round(actual));
        row.add(round(committed));
        row.add(round(forecast));
        row.add(round(planned - actual));
        row.add(planned > 0 ? round(actual * 100 / planned) : null);
        return row;
    }

    private static List<Report.Column> with(Report.Column first, List<Report.Column> rest) {
        return with(List.of(first), rest);
    }

    private static List<Report.Column> with(List<Report.Column> first, List<Report.Column> rest) {
        List<Report.Column> all = new ArrayList<>(first);
        all.addAll(rest);
        return all;
    }

    static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }

    /** A period given by the request, both days required, the end not before the start. */
    public static void requirePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new BadRequestException("REPORT_PERIOD_REQUIRED");
        if (to.isBefore(from)) throw new BadRequestException("REPORT_PERIOD_REVERSED");
    }
}

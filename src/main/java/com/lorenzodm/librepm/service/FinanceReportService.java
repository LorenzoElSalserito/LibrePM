package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.ActualCostRecord;
import com.lorenzodm.librepm.core.entity.BudgetLine;
import com.lorenzodm.librepm.core.entity.FundingSource;
import com.lorenzodm.librepm.core.entity.ProjectBudget;
import com.lorenzodm.librepm.core.entity.TimeEntry;
import com.lorenzodm.librepm.repository.ActualCostRecordRepository;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.FundingSourceRepository;
import com.lorenzodm.librepm.repository.ProjectBudgetRepository;
import com.lorenzodm.librepm.repository.TimeEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The figures of a project's finance: the summary of the budget in force (planned, committed, spent, available), the
 * cost of the time recorded at the project's rates, and the costs of a period month by month.
 */
@Service
@Transactional(readOnly = true)
public class FinanceReportService {

    /** Longest period a report covers. */
    private static final long MAX_MONTHS = 60;

    private final FinanceBudgetService budgetRules;
    private final ProjectBudgetRepository budgets;
    private final BudgetLineRepository lines;
    private final ActualCostRecordRepository costs;
    private final FundingSourceRepository funding;
    private final TimeEntryRepository timeEntries;
    private final ProjectRateService rates;

    public FinanceReportService(FinanceBudgetService budgetRules, ProjectBudgetRepository budgets, BudgetLineRepository lines,
                                ActualCostRecordRepository costs, FundingSourceRepository funding,
                                TimeEntryRepository timeEntries, ProjectRateService rates) {
        this.budgetRules = budgetRules;
        this.budgets = budgets;
        this.lines = lines;
        this.costs = costs;
        this.funding = funding;
        this.timeEntries = timeEntries;
        this.rates = rates;
    }

    /** The analytics of the budget in force; {@code hasBudget} false when the project has none. */
    public Map<String, Object> summary(String projectId) {
        Map<String, Object> result = new LinkedHashMap<>();
        Optional<ProjectBudget> reference = budgetRules.reference(projectId);
        if (reference.isEmpty()) {
            result.put("hasBudget", false);
            return result;
        }
        ProjectBudget budget = reference.get();
        result.put("hasBudget", true);
        result.put("budgetId", budget.getId());
        result.put("budgetName", budget.getName());
        result.put("budgetStatus", budget.getStatus());
        result.put("budgetVersion", budget.getVersion());
        result.put("currency", budget.getCurrency());
        result.put("alertThreshold", BudgetAlerts.threshold(budget));

        List<BudgetLine> budgetLines = lines.findByBudgetIdOrderBySortOrderAsc(budget.getId());
        double planned = round(budgetLines.stream().mapToDouble(BudgetLine::getPlannedAmount).sum());
        double actual = round(budgetLines.stream().mapToDouble(BudgetLine::getActualAmount).sum());
        double committed = round(budgetLines.stream().mapToDouble(BudgetLine::getCommittedAmount).sum());
        double forecast = round(budgetLines.stream().mapToDouble(BudgetLine::getForecastAmount).sum());
        result.put("totalPlanned", planned);
        result.put("totalActual", actual);
        result.put("totalCommitted", committed);
        result.put("totalForecast", forecast);
        result.put("totalAvailable", round(planned - actual - committed));
        result.put("variance", round(planned - actual));
        result.put("variancePercentage", planned > 0 ? ((planned - actual) / planned) * 100 : 0);
        result.put("burnRate", planned > 0 ? (actual / planned) * 100 : 0);
        result.put("actualByCategory", budgetLines.stream()
                .collect(Collectors.groupingBy(BudgetLine::getCategory, TreeMap::new, Collectors.summingDouble(BudgetLine::getActualAmount))));

        Labor labor = labor(projectId, timeEntries.findByProjectId(projectId));
        result.put("laborCost", round(labor.cost()));
        result.put("laborHours", round(labor.minutes() / 60.0));
        result.put("unratedHours", round(labor.unratedMinutes() / 60.0));
        result.put("personnelPlanned", round(budgetLines.stream()
                .filter(line -> "PERSONNEL".equals(line.getCategory())).mapToDouble(BudgetLine::getPlannedAmount).sum()));

        // Cancelled funding no longer covers anything; funding in another currency is counted apart, never added.
        List<FundingSource> active = funding.findByProjectIdOrderByNameAsc(projectId).stream()
                .filter(source -> source.getTotalAmount() != null && !"CANCELLED".equals(source.getStatus())).toList();
        double totalFunding = active.stream().filter(source -> budget.getCurrency().equals(source.getCurrency()))
                .mapToDouble(FundingSource::getTotalAmount).sum();
        result.put("fundingInOtherCurrencies", active.stream().filter(source -> !budget.getCurrency().equals(source.getCurrency())).count());
        result.put("totalFunding", round(totalFunding));
        result.put("fundingCoverage", planned > 0 ? (totalFunding / planned) * 100 : 0);
        result.put("fundingGap", round(Math.max(0, planned - totalFunding)));
        return result;
    }

    /** Recorded costs by month and category, and the cost of recorded time, from {@code from} to {@code to} included. */
    public Map<String, Object> report(String projectId, LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new BadRequestException("A period is required: from and to");
        if (to.isBefore(from)) throw new BadRequestException("The end date is before the start date");
        if (ChronoUnit.MONTHS.between(YearMonth.from(from), YearMonth.from(to)) >= MAX_MONTHS) {
            throw new BadRequestException("The period is too long: at most " + MAX_MONTHS + " months");
        }
        Map<String, BudgetLine> lineById = budgets.findByProjectIdOrderByVersionDesc(projectId).stream()
                .flatMap(budget -> lines.findByBudgetIdOrderBySortOrderAsc(budget.getId()).stream())
                .collect(Collectors.toMap(BudgetLine::getId, Function.identity()));
        Map<YearMonth, Map<String, Double>> byMonth = new TreeMap<>();
        for (YearMonth month = YearMonth.from(from); !month.isAfter(YearMonth.from(to)); month = month.plusMonths(1)) {
            byMonth.put(month, new TreeMap<>());
        }
        Map<YearMonth, Double> laborByMonth = new TreeMap<>();
        if (!lineById.isEmpty()) {
            for (ActualCostRecord cost : costs.findByBudgetLineIdInOrderByCostDateDesc(lineById.keySet())) {
                if (cost.getCostDate() == null || cost.getCostDate().isBefore(from) || cost.getCostDate().isAfter(to)) continue;
                String category = lineById.get(cost.getBudgetLineId()).getCategory();
                byMonth.get(YearMonth.from(cost.getCostDate())).merge(category, cost.getAmount(), Double::sum);
            }
        }
        List<TimeEntry> entries = timeEntries.findByProjectBetween(projectId, from, to);
        ProjectRateService.Rates projectRates = rates.ratesOf(projectId);
        long unrated = 0;
        for (TimeEntry entry : entries) {
            Optional<Double> hourly = projectRates.hourly(entry);
            int minutes = entry.getDurationMinutes() == null ? 0 : entry.getDurationMinutes();
            if (hourly.isEmpty()) {
                unrated += minutes;
                continue;
            }
            laborByMonth.merge(YearMonth.from(entry.getEntryDate()), minutes / 60.0 * hourly.get(), Double::sum);
        }

        List<Map<String, Object>> months = byMonth.entrySet().stream().map(month -> {
            double recorded = month.getValue().values().stream().mapToDouble(Double::doubleValue).sum();
            double laborCost = laborByMonth.getOrDefault(month.getKey(), 0.0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", month.getKey().toString());
            row.put("byCategory", month.getValue().entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, e -> round(e.getValue()), (a, b) -> a, TreeMap::new)));
            row.put("costs", round(recorded));
            row.put("labor", round(laborCost));
            row.put("total", round(recorded + laborCost));
            return row;
        }).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", from);
        result.put("to", to);
        result.put("currency", budgetRules.reference(projectId).map(ProjectBudget::getCurrency).orElse("EUR"));
        result.put("months", months);
        result.put("totalCosts", round(months.stream().mapToDouble(m -> (double) m.get("costs")).sum()));
        result.put("totalLabor", round(months.stream().mapToDouble(m -> (double) m.get("labor")).sum()));
        result.put("total", round(months.stream().mapToDouble(m -> (double) m.get("total")).sum()));
        result.put("unratedHours", round(unrated / 60.0));
        return result;
    }

    private Labor labor(String projectId, List<TimeEntry> entries) {
        ProjectRateService.Rates projectRates = rates.ratesOf(projectId);
        double cost = 0;
        long minutes = 0;
        long unrated = 0;
        for (TimeEntry entry : entries) {
            int duration = entry.getDurationMinutes() == null ? 0 : entry.getDurationMinutes();
            minutes += duration;
            Optional<Double> hourly = projectRates.hourly(entry);
            if (hourly.isPresent()) cost += duration / 60.0 * hourly.get();
            else unrated += duration;
        }
        return new Labor(cost, minutes, unrated);
    }

    private record Labor(double cost, long minutes, long unratedMinutes) {
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}

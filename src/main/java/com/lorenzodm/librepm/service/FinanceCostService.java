package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.ActualCostRecord;
import com.lorenzodm.librepm.core.entity.BudgetLine;
import com.lorenzodm.librepm.core.entity.FundingSource;
import com.lorenzodm.librepm.core.entity.ProjectBudget;
import com.lorenzodm.librepm.repository.ActualCostRecordRepository;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.FinancialBaselineRepository;
import com.lorenzodm.librepm.repository.FundAllocationRepository;
import com.lorenzodm.librepm.repository.FundingSourceRepository;
import com.lorenzodm.librepm.repository.ProjectBudgetRepository;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Actual costs and the budget line total they roll up into, kept in step inside one transaction; and the removal of
 * budgets, lines and funding with what hangs on them. SQLite runs without foreign keys and MariaDB has them without
 * cascade, so nothing is left behind and no delete is refused.
 */
@Service
public class FinanceCostService {

    private final ActualCostRecordRepository costs;
    private final BudgetLineRepository lines;
    private final ProjectBudgetRepository budgets;
    private final FundAllocationRepository allocations;
    private final FundingSourceRepository funding;
    private final FinancialBaselineRepository baselines;

    public FinanceCostService(ActualCostRecordRepository costs, BudgetLineRepository lines, ProjectBudgetRepository budgets,
                              FundAllocationRepository allocations, FundingSourceRepository funding,
                              FinancialBaselineRepository baselines) {
        this.costs = costs;
        this.lines = lines;
        this.budgets = budgets;
        this.allocations = allocations;
        this.funding = funding;
        this.baselines = baselines;
    }

    @Transactional
    public ActualCostRecord record(String lineId, String actor, Object amount, Object costDate, String description, String evidenceAssetId) {
        ActualCostRecord cost = new ActualCostRecord();
        cost.setBudgetLineId(lineId);
        lines.findById(lineId).map(BudgetLine::getCurrency).ifPresent(cost::setCurrency);
        cost.setAmount(RequestValues.amount(amount));
        cost.setCostDate(RequestValues.date(costDate));
        cost.setDescription(RequestValues.text(description, "description"));
        cost.setEvidenceAssetId(evidenceAssetId);
        cost.setRecordedBy(actor);
        ActualCostRecord saved = costs.save(cost);
        lines.addActual(lineId, saved.getAmount());
        return saved;
    }

    /**
     * Changes a cost: the fields present in {@code body} are replaced (an empty evidence clears it), and the actual
     * totals of the old and the new line follow.
     */
    @Transactional
    public ActualCostRecord update(ActualCostRecord cost, String lineId, Map<String, Object> body, String evidenceAssetId) {
        lines.addActual(cost.getBudgetLineId(), -cost.getAmount());
        cost.setBudgetLineId(lineId);
        lines.findById(lineId).map(BudgetLine::getCurrency).ifPresent(cost::setCurrency);
        if (body.containsKey("amount")) cost.setAmount(RequestValues.amount(body.get("amount")));
        if (body.containsKey("costDate")) cost.setCostDate(RequestValues.date(body.get("costDate")));
        if (body.containsKey("description")) cost.setDescription(RequestValues.text(body.get("description"), "description"));
        if (body.containsKey("evidenceAssetId")) cost.setEvidenceAssetId(evidenceAssetId);
        ActualCostRecord saved = costs.save(cost);
        lines.addActual(lineId, saved.getAmount());
        return saved;
    }

    @Transactional
    public void delete(ActualCostRecord cost) {
        costs.delete(cost);
        lines.addActual(cost.getBudgetLineId(), -cost.getAmount());
    }

    /** A line with its costs and the funding allocated to it. */
    @Transactional
    public void deleteLine(BudgetLine line) {
        costs.deleteAll(costs.findByBudgetLineIdOrderByCostDateDesc(line.getId()));
        allocations.deleteAll(allocations.findByBudgetLineId(line.getId()));
        lines.delete(line);
    }

    /** A budget with its lines and baselines. */
    @Transactional
    public void deleteBudget(ProjectBudget budget) {
        lines.findByBudgetIdOrderBySortOrderAsc(budget.getId()).forEach(this::deleteLine);
        baselines.deleteAll(baselines.findByBudgetId(budget.getId()));
        budgets.delete(budget);
    }

    /** A funding source with its allocations. */
    @Transactional
    public void deleteFunding(FundingSource source) {
        allocations.deleteAll(allocations.findByFundingSourceId(source.getId()));
        funding.delete(source);
    }

    /** Everything financial of a project, before the project itself goes. */
    @Transactional
    public void deleteProjectFinance(String projectId) {
        budgets.findByProjectIdOrderByVersionDesc(projectId).forEach(this::deleteBudget);
        funding.findByProjectIdOrderByNameAsc(projectId).forEach(this::deleteFunding);
    }
}

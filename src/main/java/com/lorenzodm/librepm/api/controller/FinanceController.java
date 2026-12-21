package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.BudgetAlerts;
import com.lorenzodm.librepm.service.FinanceBudgetService;
import com.lorenzodm.librepm.service.FinanceCostService;
import com.lorenzodm.librepm.service.FinanceReportService;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.ProjectRateService;
import com.lorenzodm.librepm.service.WatcherService;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Project finance: budgets with their revisions and history, budget lines, funding sources, fund allocations, actual
 * costs, hourly rates, analytics and the report of a period. Every route requires the caller's identity and BUDGET_*
 * or COST_* permission on the project, and every child resource must belong to the project in the URL. The rules of
 * budget states live in {@link FinanceBudgetService}.
 */
@RestController
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}/finance")
public class FinanceController {

    private static final String BUDGET_READ = "BUDGET_READ";
    private static final String BUDGET_WRITE = "BUDGET_WRITE";
    private static final String COST_READ = "COST_READ";
    private static final String COST_WRITE = "COST_WRITE";

    private final ProjectBudgetRepository budgetRepo;
    private final BudgetLineRepository lineRepo;
    private final FundingSourceRepository fundingRepo;
    private final FundAllocationRepository allocationRepo;
    private final ActualCostRecordRepository costRepo;
    private final FinanceCostService costs;
    private final FinanceBudgetService budgets;
    private final FinanceReportService reports;
    private final ProjectRateService rates;
    private final ProjectAccess access;
    private final WatcherService watchers;
    private final BudgetAlerts alerts;

    public FinanceController(ProjectBudgetRepository budgetRepo,
                             BudgetLineRepository lineRepo,
                             FundingSourceRepository fundingRepo,
                             FundAllocationRepository allocationRepo,
                             ActualCostRecordRepository costRepo,
                             FinanceCostService costs,
                             FinanceBudgetService budgets,
                             FinanceReportService reports,
                             ProjectRateService rates,
                             ProjectAccess access,
                             WatcherService watchers,
                             BudgetAlerts alerts) {
        this.watchers = watchers;
        this.alerts = alerts;
        this.budgetRepo = budgetRepo;
        this.lineRepo = lineRepo;
        this.fundingRepo = fundingRepo;
        this.allocationRepo = allocationRepo;
        this.costRepo = costRepo;
        this.costs = costs;
        this.budgets = budgets;
        this.reports = reports;
        this.rates = rates;
        this.access = access;
    }

    // =========== OWNERSHIP ===========

    private ProjectBudget budget(String projectId, String budgetId) {
        return access.owned(budgetRepo.findById(budgetId), ProjectBudget::getProjectId, projectId, "Budget");
    }

    private BudgetLine line(String projectId, String lineId) {
        return access.owned(lineRepo.findById(lineId),
                l -> budgetRepo.findById(l.getBudgetId()).map(ProjectBudget::getProjectId).orElse(null), projectId, "Budget line");
    }

    private FundingSource fund(String projectId, String fundId) {
        return access.owned(fundingRepo.findById(fundId), FundingSource::getProjectId, projectId, "Funding source");
    }

    /** Who follows the budget hears of a change to it or to its lines; the spending alert is checked again. */
    private ProjectBudget budgetChanged(String actor, ProjectBudget budget) {
        watchers.changed(actor, budget.getProjectId(), Watcher.Kind.BUDGET, budget.getId(), budget.getName());
        alerts.check(budget.getProjectId());
        return budget;
    }

    private ProjectBudget budgetOf(BudgetLine line) {
        return budgetRepo.findById(line.getBudgetId()).orElseThrow();
    }

    // =========== BUDGETS ===========

    @GetMapping("/budgets")
    public ResponseEntity<List<Map<String, Object>>> listBudgets(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(budgetRepo.findByProjectIdOrderByVersionDesc(projectId)
                .stream().map(this::budgetToMap).toList());
    }

    @PostMapping("/budgets")
    public ResponseEntity<Map<String, Object>> createBudget(
            @CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        return ResponseEntity.ok(budgetToMap(budgets.create(actor, projectId, body)));
    }

    @PutMapping("/budgets/{budgetId}")
    public ResponseEntity<Map<String, Object>> updateBudget(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String budgetId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        return ResponseEntity.ok(budgetToMap(budgetChanged(actor, budgets.update(actor, budget(projectId, budgetId), body))));
    }

    @PostMapping("/budgets/{budgetId}/approve")
    public ResponseEntity<Map<String, Object>> approveBudget(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String budgetId) {
        access.require(actor, projectId, BUDGET_WRITE);
        return ResponseEntity.ok(budgetToMap(budgetChanged(actor, budgets.approve(actor, budget(projectId, budgetId)))));
    }

    /** The spending share, 1–100 %, at which the person responsible for the project is warned; any budget state. */
    @PutMapping("/budgets/{budgetId}/threshold")
    public ResponseEntity<Map<String, Object>> setThreshold(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String budgetId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        return ResponseEntity.ok(budgetToMap(alerts.setThreshold(budget(projectId, budgetId), body.get("threshold"))));
    }

    /** A draft revision of the approved budget. */
    @PostMapping("/budgets/{budgetId}/new-version")
    public ResponseEntity<Map<String, Object>> newBudgetVersion(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String budgetId) {
        access.require(actor, projectId, BUDGET_WRITE);
        ProjectBudget approved = budget(projectId, budgetId);
        ProjectBudget draft = budgets.revise(actor, approved);
        budgetChanged(actor, approved);
        return ResponseEntity.ok(budgetToMap(draft));
    }

    @DeleteMapping("/budgets/{budgetId}")
    public ResponseEntity<Void> deleteBudget(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String budgetId) {
        access.require(actor, projectId, BUDGET_WRITE);
        budgets.delete(actor, budget(projectId, budgetId));
        watchers.deleted(Watcher.Kind.BUDGET, budgetId);
        return ResponseEntity.noContent().build();
    }

    /** What changed in the budget and in the versions it revises, newest first. */
    @GetMapping("/budgets/{budgetId}/history")
    public ResponseEntity<List<Map<String, Object>>> budgetHistory(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String budgetId) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(budgets.history(budget(projectId, budgetId)));
    }

    // =========== BUDGET LINES ===========

    @GetMapping("/budgets/{budgetId}/lines")
    public ResponseEntity<List<Map<String, Object>>> listLines(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String budgetId) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(lineRepo.findByBudgetIdOrderBySortOrderAsc(budget(projectId, budgetId).getId())
                .stream().map(this::lineToMap).toList());
    }

    @PostMapping("/budgets/{budgetId}/lines")
    public ResponseEntity<Map<String, Object>> createLine(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String budgetId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        ProjectBudget budget = budget(projectId, budgetId);
        BudgetLine created = budgets.createLine(actor, budget, body,
                access.phaseId(body.get("phaseId"), projectId), access.deliverableId(body.get("deliverableId"), projectId));
        budgetChanged(actor, budget);
        return ResponseEntity.ok(lineToMap(created));
    }

    @PutMapping("/lines/{lineId}")
    public ResponseEntity<Map<String, Object>> updateLine(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String lineId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        BudgetLine line = line(projectId, lineId);
        BudgetLine updated = budgets.updateLine(actor, budgetOf(line), line, body);
        budgetChanged(actor, budgetOf(line));
        return ResponseEntity.ok(lineToMap(updated));
    }

    @DeleteMapping("/lines/{lineId}")
    public ResponseEntity<Void> deleteLine(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String lineId) {
        access.require(actor, projectId, BUDGET_WRITE);
        BudgetLine line = line(projectId, lineId);
        ProjectBudget budget = budgetOf(line);
        budgets.deleteLine(actor, budget, line);
        budgetChanged(actor, budget);
        return ResponseEntity.noContent().build();
    }

    // =========== FUNDING SOURCES ===========

    @GetMapping("/funding")
    public ResponseEntity<List<Map<String, Object>>> listFunding(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(fundingRepo.findByProjectIdOrderByNameAsc(projectId)
                .stream().map(this::fundingToMap).toList());
    }

    @PostMapping("/funding")
    public ResponseEntity<Map<String, Object>> createFunding(
            @CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        FundingSource f = new FundingSource();
        f.setProjectId(projectId);
        f.setName((String) body.getOrDefault("name", "New Fund"));
        f.setType((String) body.getOrDefault("type", "INTERNAL"));
        if (body.get("totalAmount") != null) f.setTotalAmount(RequestValues.amount(body.get("totalAmount")));
        if (body.get("restricted") != null) f.setRestricted((Boolean) body.get("restricted"));
        if (body.get("restrictionDescription") != null) f.setRestrictionDescription((String) body.get("restrictionDescription"));
        if (body.get("contactName") != null) f.setContactName((String) body.get("contactName"));
        if (body.get("contactEmail") != null) f.setContactEmail((String) body.get("contactEmail"));
        if (body.get("currency") != null) f.setCurrency(RequestValues.currency(body.get("currency")));
        return ResponseEntity.ok(fundingToMap(fundingRepo.save(f)));
    }

    @PutMapping("/funding/{fundId}")
    public ResponseEntity<Map<String, Object>> updateFunding(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String fundId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        FundingSource f = fund(projectId, fundId);
        if (body.containsKey("name")) f.setName((String) body.get("name"));
        if (body.containsKey("type")) f.setType((String) body.get("type"));
        if (body.get("totalAmount") != null) f.setTotalAmount(RequestValues.amount(body.get("totalAmount")));
        if (body.containsKey("status")) f.setStatus((String) body.get("status"));
        if (body.containsKey("contactName")) f.setContactName((String) body.get("contactName"));
        if (body.containsKey("contactEmail")) f.setContactEmail((String) body.get("contactEmail"));
        if (body.containsKey("currency")) f.setCurrency(RequestValues.currency(body.get("currency")));
        if (body.containsKey("restricted")) f.setRestricted(body.get("restricted") != null && (Boolean) body.get("restricted"));
        if (body.containsKey("restrictionDescription")) f.setRestrictionDescription((String) body.get("restrictionDescription"));
        return ResponseEntity.ok(fundingToMap(fundingRepo.save(f)));
    }

    @DeleteMapping("/funding/{fundId}")
    public ResponseEntity<Void> deleteFunding(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String fundId) {
        access.require(actor, projectId, BUDGET_WRITE);
        costs.deleteFunding(fund(projectId, fundId));
        return ResponseEntity.noContent().build();
    }

    // =========== FUND ALLOCATIONS ===========

    @GetMapping("/funding/{fundId}/allocations")
    public ResponseEntity<List<Map<String, Object>>> listAllocations(@CurrentUser String actor,
            @PathVariable String projectId, @PathVariable String fundId) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(allocationRepo.findByFundingSourceId(fund(projectId, fundId).getId())
                .stream().map(this::allocationToMap).toList());
    }

    @PostMapping("/allocations")
    public ResponseEntity<Map<String, Object>> createAllocation(
            @CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        FundAllocation a = new FundAllocation();
        a.setFundingSourceId(fund(projectId, RequestValues.text(body.get("fundingSourceId"), "fundingSourceId")).getId());
        BudgetLine line = line(projectId, RequestValues.text(body.get("budgetLineId"), "budgetLineId"));
        budgets.requireOpen(budgetOf(line));
        a.setBudgetLineId(line.getId());
        a.setAllocatedAmount(RequestValues.amount(body.get("allocatedAmount")));
        if (body.get("notes") != null) a.setNotes((String) body.get("notes"));
        a.setAllocationDate(RequestValues.optionalDate(body.get("allocationDate")));
        return ResponseEntity.ok(allocationToMap(allocationRepo.save(a)));
    }

    @DeleteMapping("/allocations/{allocId}")
    public ResponseEntity<Void> deleteAllocation(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String allocId) {
        access.require(actor, projectId, BUDGET_WRITE);
        FundAllocation allocation = access.owned(allocationRepo.findById(allocId),
                a -> fundingRepo.findById(a.getFundingSourceId()).map(FundingSource::getProjectId).orElse(null), projectId, "Allocation");
        budgets.requireOpen(budgetOf(line(projectId, allocation.getBudgetLineId())));
        allocationRepo.delete(allocation);
        return ResponseEntity.noContent().build();
    }

    // =========== ACTUAL COSTS ===========

    /** The costs of one line, or of every line of the project's budgets when no line is given. */
    @GetMapping("/costs")
    public ResponseEntity<List<Map<String, Object>>> listCosts(@CurrentUser String actor,
            @PathVariable String projectId, @RequestParam(required = false) String budgetLineId) {
        access.require(actor, projectId, COST_READ);
        List<String> lineIds = budgetLineId != null && !budgetLineId.isBlank()
                ? List.of(line(projectId, budgetLineId).getId())
                : budgetRepo.findByProjectIdOrderByVersionDesc(projectId).stream()
                        .flatMap(b -> lineRepo.findByBudgetIdOrderBySortOrderAsc(b.getId()).stream())
                        .map(BudgetLine::getId).toList();
        if (lineIds.isEmpty()) return ResponseEntity.ok(List.of());
        return ResponseEntity.ok(costRepo.findByBudgetLineIdInOrderByCostDateDesc(lineIds)
                .stream().map(this::costToMap).toList());
    }

    @PostMapping("/costs")
    public ResponseEntity<Map<String, Object>> recordCost(
            @CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, COST_WRITE);
        BudgetLine line = line(projectId, RequestValues.text(body.get("budgetLineId"), "budgetLineId"));
        budgets.requireOpen(budgetOf(line));
        ActualCostRecord recorded = costs.record(line.getId(), actor, body.get("amount"), body.get("costDate"),
                (String) body.get("description"), access.assetId(body.get("evidenceAssetId"), projectId));
        alerts.check(projectId);
        return ResponseEntity.ok(costToMap(recorded));
    }

    @PutMapping("/costs/{costId}")
    public ResponseEntity<Map<String, Object>> updateCost(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String costId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, COST_WRITE);
        ActualCostRecord cost = cost(projectId, costId);
        budgets.requireOpen(budgetOf(lineRepo.findById(cost.getBudgetLineId()).orElseThrow()));
        BudgetLine target = body.containsKey("budgetLineId")
                ? line(projectId, RequestValues.text(body.get("budgetLineId"), "budgetLineId"))
                : lineRepo.findById(cost.getBudgetLineId()).orElseThrow();
        budgets.requireOpen(budgetOf(target));
        String lineId = target.getId();
        ActualCostRecord updated = costs.update(cost, lineId, body, access.assetId(body.get("evidenceAssetId"), projectId));
        alerts.check(projectId);
        return ResponseEntity.ok(costToMap(updated));
    }

    @DeleteMapping("/costs/{costId}")
    public ResponseEntity<Void> deleteCost(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String costId) {
        access.require(actor, projectId, COST_WRITE);
        ActualCostRecord cost = cost(projectId, costId);
        budgets.requireOpen(budgetOf(lineRepo.findById(cost.getBudgetLineId()).orElseThrow()));
        costs.delete(cost);
        alerts.check(projectId);
        return ResponseEntity.noContent().build();
    }

    private ActualCostRecord cost(String projectId, String costId) {
        return access.owned(costRepo.findById(costId),
                c -> lineRepo.findById(c.getBudgetLineId()).flatMap(l -> budgetRepo.findById(l.getBudgetId()))
                        .map(ProjectBudget::getProjectId).orElse(null), projectId, "Cost");
    }

    // =========== ANALYTICS ===========

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> analytics(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(reports.summary(projectId));
    }

    /** Costs and the cost of recorded time, month by month, from one day to another (both included). */
    @GetMapping("/report")
    public ResponseEntity<Map<String, Object>> report(@CurrentUser String actor, @PathVariable String projectId,
            @RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(reports.report(projectId, RequestValues.optionalDate(from), RequestValues.optionalDate(to)));
    }

    // =========== HOURLY RATES ===========

    @GetMapping("/rates")
    public ResponseEntity<List<Map<String, Object>>> listRates(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, BUDGET_READ);
        return ResponseEntity.ok(rates.list(projectId).stream().map(this::rateToMap).toList());
    }

    @PostMapping("/rates")
    public ResponseEntity<Map<String, Object>> createRate(@CurrentUser String actor, @PathVariable String projectId,
            @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        return ResponseEntity.ok(rateToMap(rates.create(projectId, body)));
    }

    @PutMapping("/rates/{rateId}")
    public ResponseEntity<Map<String, Object>> updateRate(@CurrentUser String actor, @PathVariable String projectId,
            @PathVariable String rateId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, BUDGET_WRITE);
        return ResponseEntity.ok(rateToMap(rates.update(rate(projectId, rateId), body)));
    }

    @DeleteMapping("/rates/{rateId}")
    public ResponseEntity<Void> deleteRate(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String rateId) {
        access.require(actor, projectId, BUDGET_WRITE);
        rates.delete(rate(projectId, rateId));
        return ResponseEntity.noContent().build();
    }

    private RateCard rate(String projectId, String rateId) {
        return access.owned(rates.find(projectId, rateId), RateCard::getProjectId, projectId, "Rate");
    }

    // =========== MAPPERS ===========

    private Map<String, Object> budgetToMap(ProjectBudget b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("projectId", b.getProjectId());
        m.put("name", b.getName());
        m.put("version", b.getVersion());
        m.put("status", b.getStatus());
        m.put("currency", b.getCurrency());
        m.put("totalAmount", b.getTotalAmount());
        m.put("approvedBy", b.getApprovedBy());
        m.put("approvedAt", b.getApprovedAt());
        m.put("previousVersionId", b.getPreviousVersionId());
        m.put("alertThreshold", BudgetAlerts.threshold(b));
        m.put("createdAt", b.getCreatedAt());
        m.put("updatedAt", b.getUpdatedAt());
        return m;
    }

    private Map<String, Object> lineToMap(BudgetLine l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("budgetId", l.getBudgetId());
        m.put("name", l.getName());
        m.put("description", l.getDescription());
        m.put("category", l.getCategory());
        m.put("phaseId", l.getPhaseId());
        m.put("deliverableId", l.getDeliverableId());
        m.put("plannedAmount", l.getPlannedAmount());
        m.put("committedAmount", l.getCommittedAmount());
        m.put("reservedAmount", l.getReservedAmount());
        m.put("actualAmount", l.getActualAmount());
        m.put("forecastAmount", l.getForecastAmount());
        m.put("currency", l.getCurrency());
        m.put("sortOrder", l.getSortOrder());
        m.put("sourceLineId", l.getSourceLineId());
        m.put("quantity", l.getQuantity());
        m.put("unitCost", l.getUnitCost());
        return m;
    }

    private Map<String, Object> fundingToMap(FundingSource f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("projectId", f.getProjectId());
        m.put("name", f.getName());
        m.put("type", f.getType());
        m.put("totalAmount", f.getTotalAmount());
        m.put("currency", f.getCurrency());
        m.put("restricted", f.isRestricted());
        m.put("restrictionDescription", f.getRestrictionDescription());
        m.put("contactName", f.getContactName());
        m.put("contactEmail", f.getContactEmail());
        m.put("status", f.getStatus());
        m.put("createdAt", f.getCreatedAt());
        return m;
    }

    private Map<String, Object> allocationToMap(FundAllocation a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("fundingSourceId", a.getFundingSourceId());
        m.put("budgetLineId", a.getBudgetLineId());
        m.put("allocatedAmount", a.getAllocatedAmount());
        m.put("allocationDate", a.getAllocationDate());
        m.put("notes", a.getNotes());
        return m;
    }

    private Map<String, Object> rateToMap(RateCard r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("userId", r.getScope() == RateCard.Scope.USER ? r.getScopeEntityId() : null);
        m.put("hourlyRate", r.getHourlyRate());
        m.put("currency", r.getCurrency());
        m.put("effectiveFrom", r.getEffectiveFrom());
        m.put("effectiveTo", r.getEffectiveTo());
        return m;
    }

    private Map<String, Object> costToMap(ActualCostRecord c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("budgetLineId", c.getBudgetLineId());
        m.put("description", c.getDescription());
        m.put("amount", c.getAmount());
        m.put("currency", c.getCurrency());
        m.put("costDate", c.getCostDate());
        m.put("evidenceAssetId", c.getEvidenceAssetId());
        m.put("recordedBy", c.getRecordedBy());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }
}

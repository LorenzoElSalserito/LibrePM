package com.lorenzodm.librepm.service;

import static com.lorenzodm.librepm.service.TransferValues.instant;
import static com.lorenzodm.librepm.service.TransferValues.date;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.core.entity.ActualCostRecord;
import com.lorenzodm.librepm.core.entity.BudgetLine;
import com.lorenzodm.librepm.core.entity.FundAllocation;
import com.lorenzodm.librepm.core.entity.FundingSource;
import com.lorenzodm.librepm.core.entity.ProjectBudget;
import com.lorenzodm.librepm.core.entity.RateCard;
import com.lorenzodm.librepm.repository.ActualCostRecordRepository;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.FundAllocationRepository;
import com.lorenzodm.librepm.repository.FundingSourceRepository;
import com.lorenzodm.librepm.repository.ProjectBudgetRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A project's finance in the workspace export: budgets with their lines and costs, funding with its allocations and
 * the project's hourly rate. Members' own rates stay behind, because the people of another workspace are not the same.
 * The import is tolerant: what cannot be read is skipped with a warning, and line actuals are rebuilt from the costs.
 */
@Service
public class FinanceTransfer {

    private final ProjectBudgetRepository budgets;
    private final BudgetLineRepository lines;
    private final ActualCostRecordRepository costs;
    private final FundingSourceRepository funding;
    private final FundAllocationRepository allocations;
    private final ProjectRateService rates;

    public FinanceTransfer(ProjectBudgetRepository budgets, BudgetLineRepository lines, ActualCostRecordRepository costs,
                           FundingSourceRepository funding, FundAllocationRepository allocations, ProjectRateService rates) {
        this.budgets = budgets;
        this.lines = lines;
        this.costs = costs;
        this.funding = funding;
        this.allocations = allocations;
        this.rates = rates;
    }

    /** The finance of a project, or an empty map when it has none. */
    public Map<String, Object> export(String projectId) {
        Map<String, Object> finance = new LinkedHashMap<>();
        List<Map<String, Object>> budgetList = new ArrayList<>();
        for (ProjectBudget b : budgets.findByProjectIdOrderByVersionDesc(projectId)) {
            Map<String, Object> bm = new LinkedHashMap<>();
            bm.put("ref", b.getId());
            bm.put("name", b.getName());
            bm.put("version", b.getVersion());
            bm.put("status", b.getStatus());
            bm.put("currency", b.getCurrency());
            bm.put("totalAmount", b.getTotalAmount());
            bm.put("approvedAt", b.getApprovedAt() == null ? null : b.getApprovedAt().toString());
            bm.put("previousRef", b.getPreviousVersionId());
            bm.put("alertThreshold", b.getAlertThreshold());
            List<Map<String, Object>> lineList = new ArrayList<>();
            for (BudgetLine l : lines.findByBudgetIdOrderBySortOrderAsc(b.getId())) {
                Map<String, Object> lm = new LinkedHashMap<>();
                lm.put("ref", l.getId());
                lm.put("sourceRef", l.getSourceLineId());
                lm.put("name", l.getName());
                lm.put("description", l.getDescription());
                lm.put("category", l.getCategory());
                lm.put("quantity", l.getQuantity());
                lm.put("unitCost", l.getUnitCost());
                lm.put("plannedAmount", l.getPlannedAmount());
                lm.put("committedAmount", l.getCommittedAmount());
                lm.put("reservedAmount", l.getReservedAmount());
                lm.put("forecastAmount", l.getForecastAmount());
                lm.put("sortOrder", l.getSortOrder());
                List<Map<String, Object>> costList = new ArrayList<>();
                for (ActualCostRecord c : costs.findByBudgetLineIdOrderByCostDateDesc(l.getId())) {
                    Map<String, Object> cm = new LinkedHashMap<>();
                    cm.put("date", c.getCostDate() == null ? null : c.getCostDate().toString());
                    cm.put("amount", c.getAmount());
                    cm.put("description", c.getDescription());
                    costList.add(cm);
                }
                if (!costList.isEmpty()) lm.put("costs", costList);
                lineList.add(lm);
            }
            bm.put("lines", lineList);
            budgetList.add(bm);
        }
        if (!budgetList.isEmpty()) finance.put("budgets", budgetList);

        List<Map<String, Object>> fundList = new ArrayList<>();
        for (FundingSource f : funding.findByProjectIdOrderByNameAsc(projectId)) {
            Map<String, Object> fm = new LinkedHashMap<>();
            fm.put("name", f.getName());
            fm.put("type", f.getType());
            fm.put("totalAmount", f.getTotalAmount());
            fm.put("currency", f.getCurrency());
            fm.put("status", f.getStatus());
            fm.put("restricted", f.isRestricted());
            fm.put("restrictionDescription", f.getRestrictionDescription());
            fm.put("contactName", f.getContactName());
            fm.put("contactEmail", f.getContactEmail());
            List<Map<String, Object>> allocationList = new ArrayList<>();
            for (FundAllocation a : allocations.findByFundingSourceId(f.getId())) {
                Map<String, Object> am = new LinkedHashMap<>();
                am.put("lineRef", a.getBudgetLineId());
                am.put("amount", a.getAllocatedAmount());
                am.put("date", a.getAllocationDate() == null ? null : a.getAllocationDate().toString());
                am.put("notes", a.getNotes());
                allocationList.add(am);
            }
            if (!allocationList.isEmpty()) fm.put("allocations", allocationList);
            fundList.add(fm);
        }
        if (!fundList.isEmpty()) finance.put("funding", fundList);

        List<Map<String, Object>> rateList = new ArrayList<>();
        for (RateCard r : rates.list(projectId)) {
            if (r.getScope() != RateCard.Scope.PROJECT) continue;
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("hourlyRate", r.getHourlyRate());
            rm.put("currency", r.getCurrency());
            rm.put("effectiveFrom", r.getEffectiveFrom().toString());
            rm.put("effectiveTo", r.getEffectiveTo() == null ? null : r.getEffectiveTo().toString());
            rateList.add(rm);
        }
        if (!rateList.isEmpty()) finance.put("rates", rateList);
        return finance;
    }

    /** Recreates the exported finance in {@code projectId}; the importer is recorded as approver and author of the costs. */
    public void importInto(String userId, String projectId, String projectName, JsonNode finance, List<String> warnings) {
        if (finance == null || !finance.isObject()) return;
        Map<String, String> budgetIds = new HashMap<>();
        Map<String, String> lineIds = new HashMap<>();
        Map<ProjectBudget, String> previousRefs = new HashMap<>();
        Map<BudgetLine, String> sourceRefs = new HashMap<>();
        boolean inForce = false;
        for (JsonNode bn : iterable(finance.get("budgets"))) {
            String name = text(bn, "name");
            if (name == null || name.isBlank()) {
                warnings.add("A budget without a name was skipped in project '" + projectName + "'");
                continue;
            }
            ProjectBudget b = new ProjectBudget();
            b.setProjectId(projectId);
            b.setName(name.trim());
            b.setVersion(Math.max(1, bn.path("version").asInt(1)));
            String status = text(bn, "status");
            b.setStatus(status == null ? FinanceBudgetService.DRAFT : switch (status) {
                case FinanceBudgetService.APPROVED, FinanceBudgetService.SUPERSEDED -> status;
                default -> FinanceBudgetService.DRAFT;
            });
            // One budget is in force per project: a file with more keeps the first and reads the others as replaced.
            if (FinanceBudgetService.APPROVED.equals(b.getStatus())) {
                if (inForce) {
                    b.setStatus(FinanceBudgetService.SUPERSEDED);
                    warnings.add("Budget '" + b.getName() + "' of project '" + projectName + "' was imported as replaced: another budget is in force");
                }
                inForce = true;
            }
            String currency = text(bn, "currency");
            b.setCurrency(currency != null && currency.matches("[A-Z]{3}") ? currency : "EUR");
            if (bn.hasNonNull("totalAmount") && bn.get("totalAmount").asDouble() >= 0) b.setTotalAmount(bn.get("totalAmount").asDouble());
            // The alert share is kept when it is a whole percent from 1 to 100; spending reported before is not carried.
            if (bn.path("alertThreshold").isIntegralNumber()) b.setAlertThreshold(BudgetAlerts.share(bn.get("alertThreshold").asDouble()));
            if (!FinanceBudgetService.DRAFT.equals(b.getStatus())) {
                b.setApprovedBy(userId);
                b.setApprovedAt(instant(text(bn, "approvedAt")));
            }
            b.setUpdatedAt(Instant.now());
            b = budgets.save(b);
            if (text(bn, "ref") != null) budgetIds.put(text(bn, "ref"), b.getId());
            if (text(bn, "previousRef") != null) previousRefs.put(b, text(bn, "previousRef"));

            for (JsonNode ln : iterable(bn.get("lines"))) {
                String lineName = text(ln, "name");
                if (lineName == null || lineName.isBlank()) continue;
                BudgetLine l = new BudgetLine();
                l.setBudgetId(b.getId());
                l.setCurrency(b.getCurrency());
                l.setName(lineName.trim());
                l.setDescription(text(ln, "description"));
                String category = text(ln, "category");
                l.setCategory(category != null && FinanceBudgetService.CATEGORIES.contains(category.toUpperCase(Locale.ROOT))
                        ? category.toUpperCase(Locale.ROOT) : "MISC");
                l.setQuantity(positive(ln, "quantity"));
                l.setUnitCost(positive(ln, "unitCost"));
                l.setPlannedAmount(amount(ln, "plannedAmount"));
                l.setCommittedAmount(amount(ln, "committedAmount"));
                l.setReservedAmount(amount(ln, "reservedAmount"));
                l.setForecastAmount(amount(ln, "forecastAmount"));
                l.setSortOrder(ln.path("sortOrder").asInt(0));
                double actual = 0;
                l = lines.save(l);
                for (JsonNode cn : iterable(ln.get("costs"))) {
                    LocalDate day = date(text(cn, "date"));
                    double value = cn.path("amount").asDouble(-1);
                    if (day == null || value < 0) {
                        warnings.add("A cost of line '" + l.getName() + "' was skipped: date or amount missing");
                        continue;
                    }
                    ActualCostRecord c = new ActualCostRecord();
                    c.setBudgetLineId(l.getId());
                    c.setCurrency(l.getCurrency());
                    c.setCostDate(day);
                    c.setAmount(value);
                    String description = text(cn, "description");
                    c.setDescription(description == null || description.isBlank() ? "-" : description);
                    c.setRecordedBy(userId);
                    costs.save(c);
                    actual += value;
                }
                l.setActualAmount(actual);
                lines.save(l);
                if (text(ln, "ref") != null) lineIds.put(text(ln, "ref"), l.getId());
                if (text(ln, "sourceRef") != null) sourceRefs.put(l, text(ln, "sourceRef"));
            }
        }
        // Revisions point at budgets and lines that may come later in the file.
        sourceRefs.forEach((line, ref) -> {
            if (lineIds.containsKey(ref)) {
                line.setSourceLineId(lineIds.get(ref));
                lines.save(line);
            }
        });
        previousRefs.forEach((budget, ref) -> {
            if (budgetIds.containsKey(ref)) {
                budget.setPreviousVersionId(budgetIds.get(ref));
                budgets.save(budget);
            }
        });

        for (JsonNode fn : iterable(finance.get("funding"))) {
            String name = text(fn, "name");
            if (name == null || name.isBlank()) continue;
            FundingSource f = new FundingSource();
            f.setProjectId(projectId);
            f.setName(name.trim());
            if (text(fn, "type") != null) f.setType(text(fn, "type"));
            if (fn.hasNonNull("totalAmount") && fn.get("totalAmount").asDouble() >= 0) f.setTotalAmount(fn.get("totalAmount").asDouble());
            String currency = text(fn, "currency");
            if (currency != null && currency.matches("[A-Z]{3}")) f.setCurrency(currency);
            if (text(fn, "status") != null) f.setStatus(text(fn, "status"));
            f.setRestricted(fn.path("restricted").asBoolean(false));
            f.setRestrictionDescription(text(fn, "restrictionDescription"));
            f.setContactName(text(fn, "contactName"));
            f.setContactEmail(text(fn, "contactEmail"));
            f = funding.save(f);
            for (JsonNode an : iterable(fn.get("allocations"))) {
                String line = lineIds.get(text(an, "lineRef"));
                double value = an.path("amount").asDouble(-1);
                if (line == null || value < 0) continue;
                FundAllocation a = new FundAllocation();
                a.setFundingSourceId(f.getId());
                a.setBudgetLineId(line);
                a.setAllocatedAmount(value);
                a.setAllocationDate(date(text(an, "date")));
                a.setNotes(text(an, "notes"));
                allocations.save(a);
            }
        }

        for (JsonNode rn : iterable(finance.get("rates"))) {
            Map<String, Object> body = new HashMap<>();
            body.put("hourlyRate", rn.path("hourlyRate").isNumber() ? rn.get("hourlyRate").numberValue() : null);
            body.put("effectiveFrom", text(rn, "effectiveFrom"));
            body.put("effectiveTo", text(rn, "effectiveTo"));
            if (text(rn, "currency") != null) body.put("currency", text(rn, "currency"));
            rates.createIfValid(projectId, body)
                    .ifPresent(problem -> warnings.add("A rate of project '" + projectName + "' was skipped: " + problem));
        }
    }

    private static Iterable<JsonNode> iterable(JsonNode node) {
        return node != null && node.isArray() ? node : List.of();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static double amount(JsonNode node, String field) {
        double value = node.path(field).asDouble(0);
        return Double.isFinite(value) && value >= 0 ? value : 0;
    }

    private static Double positive(JsonNode node, String field) {
        if (!node.hasNonNull(field)) return null;
        double value = node.get(field).asDouble(-1);
        return Double.isFinite(value) && value >= 0 ? value : null;
    }

}

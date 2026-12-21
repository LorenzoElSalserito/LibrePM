package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.ActualCostRecord;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.BudgetLine;
import com.lorenzodm.librepm.core.entity.FundAllocation;
import com.lorenzodm.librepm.core.entity.ProjectBudget;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.ActualCostRecordRepository;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.FundAllocationRepository;
import com.lorenzodm.librepm.repository.ProjectBudgetRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Budgets, their lines and their revisions, with the history of every change.
 *
 * <p>A budget is a draft, then approved, then superseded by its approved revision. A draft is fully editable. An
 * approved budget keeps its planned figures: committed and forecast amounts still move, and costs and funding are still
 * recorded on it. A superseded budget is read only. A revision is a draft copy of an approved budget whose lines point
 * at the lines they come from; approving it supersedes the source and moves the source's costs and allocations onto the
 * matching lines, so the money spent is never counted twice nor lost.
 */
@Service
@Transactional
public class FinanceBudgetService {

    public static final String DRAFT = "DRAFT";
    public static final String APPROVED = "APPROVED";
    public static final String SUPERSEDED = "SUPERSEDED";
    public static final Set<String> CATEGORIES =
            Set.of("PERSONNEL", "SUPPLIERS", "SOFTWARE", "TRAVEL", "EVENTS", "EQUIPMENT", "OVERHEAD", "MISC");

    private static final String ENTITY = "Budget";
    private static final TypeReference<Map<String, Object>> DETAILS = new TypeReference<>() { };

    private final ProjectBudgetRepository budgets;
    private final BudgetLineRepository lines;
    private final ActualCostRecordRepository costs;
    private final FundAllocationRepository allocations;
    private final FinanceCostService removal;
    private final AuditService audit;
    private final UserRepository users;
    private final ObjectMapper json;

    public FinanceBudgetService(ProjectBudgetRepository budgets, BudgetLineRepository lines, ActualCostRecordRepository costs,
                                FundAllocationRepository allocations, FinanceCostService removal, AuditService audit,
                                UserRepository users, ObjectMapper json) {
        this.budgets = budgets;
        this.lines = lines;
        this.costs = costs;
        this.allocations = allocations;
        this.removal = removal;
        this.audit = audit;
        this.users = users;
        this.json = json;
    }

    // =========== BUDGETS ===========

    public ProjectBudget create(String actor, String projectId, Map<String, Object> body) {
        ProjectBudget budget = new ProjectBudget();
        budget.setProjectId(projectId);
        budget.setName(body.containsKey("name") ? RequestValues.text(body.get("name"), "name") : "Budget v1");
        budget.setCurrency(RequestValues.currency(body.getOrDefault("currency", "EUR")));
        if (body.get("totalAmount") != null) budget.setTotalAmount(RequestValues.amount(body.get("totalAmount")));
        budget.setUpdatedAt(budget.getCreatedAt());
        ProjectBudget saved = budgets.save(budget);
        log(saved.getId(), AuditEvent.Action.CREATED, actor, details("name", saved.getName()));
        return saved;
    }

    /** Name, total and currency, only while the budget is a draft; a new currency is carried to its lines. */
    public ProjectBudget update(String actor, ProjectBudget budget, Map<String, Object> body) {
        requireDraft(budget);
        Map<String, String> before = snapshot(budget);
        if (body.containsKey("name")) budget.setName(RequestValues.text(body.get("name"), "name"));
        if (body.get("totalAmount") != null) budget.setTotalAmount(RequestValues.amount(body.get("totalAmount")));
        if (body.containsKey("currency")) {
            budget.setCurrency(RequestValues.currency(body.get("currency")));
            lines.findByBudgetIdOrderBySortOrderAsc(budget.getId()).forEach(line -> line.setCurrency(budget.getCurrency()));
        }
        budget.setUpdatedAt(Instant.now());
        logChanges(budget.getId(), actor, null, before, snapshot(budget));
        return budgets.save(budget);
    }

    /**
     * Approves a draft. One budget is in force per project: a revision supersedes its source, whose costs and
     * allocations move onto the matching lines; a budget that revises nothing is approved only when none is in force.
     */
    public ProjectBudget approve(String actor, ProjectBudget budget) {
        if (!DRAFT.equals(budget.getStatus())) throw new ConflictException("Only a draft budget can be approved");
        ProjectBudget source = budget.getPreviousVersionId() == null ? null : budgets.findById(budget.getPreviousVersionId()).orElse(null);
        boolean revisesTheOneInForce = source != null && APPROVED.equals(source.getStatus());
        if (!revisesTheOneInForce && !budgets.findByProjectIdAndStatus(budget.getProjectId(), APPROVED).isEmpty()) {
            throw new ConflictException("Another budget is in force: revise it instead of approving a new one");
        }
        if (revisesTheOneInForce) {
            moveSpending(source, lines.findByBudgetIdOrderBySortOrderAsc(budget.getId()));
            // The spending moves with its alert: a share already reported is not reported again for the revision.
            budget.setAlertNotified(source.getAlertNotified());
            source.setStatus(SUPERSEDED);
            source.setUpdatedAt(Instant.now());
            budgets.save(source);
            log(source.getId(), AuditEvent.Action.STATUS_CHANGED, actor,
                    details("status", SUPERSEDED, "by", String.valueOf(budget.getVersion())));
        }
        budget.setStatus(APPROVED);
        budget.setApprovedBy(actor);
        budget.setApprovedAt(Instant.now());
        budget.setUpdatedAt(budget.getApprovedAt());
        ProjectBudget saved = budgets.save(budget);
        log(saved.getId(), AuditEvent.Action.APPROVAL_GRANTED, actor, details("version", String.valueOf(saved.getVersion())));
        return saved;
    }

    /** A draft copy of an approved budget, one at a time: the approved budget stays in force until the copy is approved. */
    public ProjectBudget revise(String actor, ProjectBudget source) {
        if (!APPROVED.equals(source.getStatus())) throw new ConflictException("Only an approved budget can be revised");
        if (!budgets.findByPreviousVersionId(source.getId()).isEmpty()) {
            throw new ConflictException("This budget already has a revision in progress");
        }
        ProjectBudget revision = new ProjectBudget();
        revision.setProjectId(source.getProjectId());
        revision.setName(source.getName());
        revision.setCurrency(source.getCurrency());
        revision.setTotalAmount(source.getTotalAmount());
        revision.setAlertThreshold(source.getAlertThreshold());
        revision.setVersion(source.getVersion() + 1);
        revision.setPreviousVersionId(source.getId());
        revision.setUpdatedAt(revision.getCreatedAt());
        revision = budgets.save(revision);
        for (BudgetLine from : lines.findByBudgetIdOrderBySortOrderAsc(source.getId())) {
            BudgetLine copy = new BudgetLine();
            copy.setBudgetId(revision.getId());
            copy.setSourceLineId(from.getId());
            copy.setName(from.getName());
            copy.setDescription(from.getDescription());
            copy.setCategory(from.getCategory());
            copy.setPhaseId(from.getPhaseId());
            copy.setDeliverableId(from.getDeliverableId());
            copy.setQuantity(from.getQuantity());
            copy.setUnitCost(from.getUnitCost());
            copy.setPlannedAmount(from.getPlannedAmount());
            copy.setCommittedAmount(from.getCommittedAmount());
            copy.setReservedAmount(from.getReservedAmount());
            copy.setForecastAmount(from.getForecastAmount());
            copy.setCurrency(from.getCurrency());
            copy.setSortOrder(from.getSortOrder());
            lines.save(copy);
        }
        log(revision.getId(), AuditEvent.Action.CREATED, actor,
                details("revisionOf", String.valueOf(source.getVersion()), "name", revision.getName()));
        return revision;
    }

    /** Only a draft goes, with its lines; the history of its changes stays in the log. */
    public void delete(String actor, ProjectBudget budget) {
        requireDraft(budget);
        log(budget.getId(), AuditEvent.Action.DELETED, actor, details("name", budget.getName()));
        removal.deleteBudget(budget);
    }

    // =========== LINES ===========

    public BudgetLine createLine(String actor, ProjectBudget budget, Map<String, Object> body, String phaseId, String deliverableId) {
        requireDraft(budget);
        BudgetLine line = new BudgetLine();
        line.setBudgetId(budget.getId());
        line.setCurrency(budget.getCurrency());
        line.setName(body.containsKey("name") ? RequestValues.text(body.get("name"), "name") : "New Line");
        line.setCategory(category(body.getOrDefault("category", "MISC")));
        if (body.get("description") != null) line.setDescription(text(body.get("description")));
        line.setPhaseId(phaseId);
        line.setDeliverableId(deliverableId);
        if (body.get("sortOrder") != null) line.setSortOrder(whole(body.get("sortOrder")));
        line.setPlannedAmount(optionalAmount(body.get("plannedAmount"), line.getPlannedAmount()));
        applyUnits(line, body);
        BudgetLine saved = lines.save(line);
        log(budget.getId(), AuditEvent.Action.CREATED, actor, details("line", saved.getName(), "plannedAmount", amount(saved.getPlannedAmount())));
        return saved;
    }

    /**
     * A draft's line changes freely; an approved budget's line only in its committed and forecast amounts; a superseded
     * budget's line not at all. The actual amount is the sum of the recorded costs and is never set by hand.
     */
    public BudgetLine updateLine(String actor, ProjectBudget budget, BudgetLine line, Map<String, Object> body) {
        if (SUPERSEDED.equals(budget.getStatus())) throw new ConflictException("A superseded budget is read only");
        boolean draft = DRAFT.equals(budget.getStatus());
        if (!draft && (body.containsKey("name") || body.containsKey("description") || body.containsKey("category")
                || changes(body.get("plannedAmount"), line.getPlannedAmount())
                || body.containsKey("quantity") || body.containsKey("unitCost"))) {
            throw new ConflictException("An approved budget keeps its planned figures: create a revision to change them");
        }
        Map<String, String> before = snapshot(line);
        if (body.containsKey("name")) line.setName(RequestValues.text(body.get("name"), "name"));
        if (body.containsKey("description")) line.setDescription(text(body.get("description")));
        if (body.containsKey("category")) line.setCategory(category(body.get("category")));
        line.setPlannedAmount(optionalAmount(body.get("plannedAmount"), line.getPlannedAmount()));
        if (draft) applyUnits(line, body);
        line.setCommittedAmount(optionalAmount(body.get("committedAmount"), line.getCommittedAmount()));
        line.setForecastAmount(optionalAmount(body.get("forecastAmount"), line.getForecastAmount()));
        logChanges(budget.getId(), actor, line.getName(), before, snapshot(line));
        return lines.save(line);
    }

    /**
     * Only from a draft; in a revision, a line carrying costs or funding of the approved budget stays, so they have a
     * home when the revision comes into force.
     */
    public void deleteLine(String actor, ProjectBudget budget, BudgetLine line) {
        requireDraft(budget);
        String source = line.getSourceLineId();
        if (source != null && (!costs.findByBudgetLineIdOrderByCostDateDesc(source).isEmpty() || !allocations.findByBudgetLineId(source).isEmpty())) {
            throw new ConflictException("This line carries costs or funding already recorded: set its planned amount to zero instead");
        }
        log(budget.getId(), AuditEvent.Action.DELETED, actor, details("line", line.getName()));
        removal.deleteLine(line);
    }

    // =========== RULES FOR COSTS AND FUNDING ===========

    /** Costs and allocations go on drafts and approved budgets, never on a superseded one. */
    public void requireOpen(ProjectBudget budget) {
        if (SUPERSEDED.equals(budget.getStatus())) {
            throw new ConflictException("A superseded budget is read only: record costs on the budget in force");
        }
    }

    // =========== READING ===========

    /** The budget the project's figures refer to: the approved one with the highest version, else the latest draft. */
    @Transactional(readOnly = true)
    public Optional<ProjectBudget> reference(String projectId) {
        List<ProjectBudget> all = budgets.findByProjectIdOrderByVersionDesc(projectId);
        Comparator<ProjectBudget> newest = Comparator.comparingInt(ProjectBudget::getVersion)
                .thenComparing(b -> b.getCreatedAt() == null ? Instant.EPOCH : b.getCreatedAt());
        return all.stream().filter(b -> APPROVED.equals(b.getStatus())).max(newest)
                .or(() -> all.stream().filter(b -> DRAFT.equals(b.getStatus())).max(newest));
    }

    /** The changes of a budget and of the versions it revises, newest first. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> history(ProjectBudget budget) {
        List<ProjectBudget> chain = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>();
        for (ProjectBudget current = budget; current != null && seen.add(current.getId());
             current = current.getPreviousVersionId() == null ? null : budgets.findById(current.getPreviousVersionId()).orElse(null)) {
            chain.add(current);
        }
        List<Map<String, Object>> events = new ArrayList<>();
        Map<String, Integer> versions = chain.stream().collect(Collectors.toMap(ProjectBudget::getId, ProjectBudget::getVersion));
        List<AuditEvent> raw = chain.stream().flatMap(b -> audit.getByEntity(ENTITY, b.getId()).stream()).toList();
        Map<String, String> names = users.findAllById(raw.stream().map(AuditEvent::getUserId).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, FinanceBudgetService::name));
        raw.stream().sorted(Comparator.comparing(AuditEvent::getEventTimestamp).reversed()).forEach(event -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", event.getId());
            row.put("version", versions.get(event.getEntityId()));
            row.put("action", event.getAction().name());
            row.put("userId", event.getUserId());
            row.put("userName", names.get(event.getUserId()));
            row.put("timestamp", event.getEventTimestamp());
            row.put("details", parse(event.getDetails()));
            events.add(row);
        });
        return events;
    }

    // =========== HELPERS ===========

    private void moveSpending(ProjectBudget source, List<BudgetLine> revised) {
        Map<String, BudgetLine> bySource = revised.stream().filter(l -> l.getSourceLineId() != null)
                .collect(Collectors.toMap(BudgetLine::getSourceLineId, Function.identity(), (a, b) -> a));
        for (BudgetLine old : lines.findByBudgetIdOrderBySortOrderAsc(source.getId())) {
            BudgetLine target = bySource.get(old.getId());
            List<ActualCostRecord> spent = costs.findByBudgetLineIdOrderByCostDateDesc(old.getId());
            List<FundAllocation> funded = allocations.findByBudgetLineId(old.getId());
            if (target == null) {
                if (!spent.isEmpty() || !funded.isEmpty()) {
                    throw new ConflictException("A line with recorded costs or funding is missing from the revision");
                }
                continue;
            }
            // The revision's line may already carry costs recorded while it was a draft: they count too.
            double ownCosts = costs.findByBudgetLineIdOrderByCostDateDesc(target.getId()).stream().mapToDouble(ActualCostRecord::getAmount).sum();
            spent.forEach(cost -> cost.setBudgetLineId(target.getId()));
            funded.forEach(allocation -> allocation.setBudgetLineId(target.getId()));
            costs.saveAll(spent);
            allocations.saveAll(funded);
            target.setActualAmount(ownCosts + spent.stream().mapToDouble(ActualCostRecord::getAmount).sum());
            lines.save(target);
            old.setActualAmount(0);
            lines.save(old);
        }
    }

    private static void requireDraft(ProjectBudget budget) {
        if (!DRAFT.equals(budget.getStatus())) {
            throw new ConflictException(APPROVED.equals(budget.getStatus())
                    ? "An approved budget keeps its planned figures: create a revision to change them"
                    : "A superseded budget is read only");
        }
    }

    /** Quantity and unit cost: both set make the planned amount; an empty value clears it. */
    private static void applyUnits(BudgetLine line, Map<String, Object> body) {
        if (body.containsKey("quantity")) line.setQuantity(body.get("quantity") == null ? null : RequestValues.amount(body.get("quantity")));
        if (body.containsKey("unitCost")) line.setUnitCost(body.get("unitCost") == null ? null : RequestValues.amount(body.get("unitCost")));
        if (line.getQuantity() != null && line.getUnitCost() != null) {
            line.setPlannedAmount(Math.round(line.getQuantity() * line.getUnitCost() * 100) / 100.0);
        }
    }

    private static boolean changes(Object requested, double current) {
        return requested != null && Math.abs(RequestValues.amount(requested) - current) > 0.000001;
    }

    private static double optionalAmount(Object value, double fallback) {
        return value == null ? fallback : RequestValues.amount(value);
    }

    private static String category(Object value) {
        String category = RequestValues.text(value, "category").toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(category)) throw new BadRequestException("Invalid category: " + value);
        return category;
    }

    private static String text(Object value) {
        if (value == null) return null;
        if (!(value instanceof String text)) throw new BadRequestException("Text expected");
        return text;
    }

    private static int whole(Object value) {
        if (!(value instanceof Number number)) throw new BadRequestException("A whole number is expected");
        return number.intValue();
    }

    private static String amount(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static Map<String, String> snapshot(ProjectBudget budget) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("name", budget.getName());
        fields.put("totalAmount", budget.getTotalAmount() == null ? null : amount(budget.getTotalAmount()));
        fields.put("currency", budget.getCurrency());
        return fields;
    }

    private static Map<String, String> snapshot(BudgetLine line) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("name", line.getName());
        fields.put("category", line.getCategory());
        fields.put("quantity", line.getQuantity() == null ? null : amount(line.getQuantity()));
        fields.put("unitCost", line.getUnitCost() == null ? null : amount(line.getUnitCost()));
        fields.put("plannedAmount", amount(line.getPlannedAmount()));
        fields.put("committedAmount", amount(line.getCommittedAmount()));
        fields.put("forecastAmount", amount(line.getForecastAmount()));
        return fields;
    }

    private void logChanges(String budgetId, String actor, String lineName, Map<String, String> before, Map<String, String> after) {
        before.forEach((field, oldValue) -> {
            String newValue = after.get(field);
            if (Objects.equals(oldValue, newValue)) return;
            Map<String, Object> details = new LinkedHashMap<>();
            if (lineName != null) details.put("line", lineName);
            details.put("field", field);
            details.put("oldValue", oldValue);
            details.put("newValue", newValue);
            log(budgetId, AuditEvent.Action.UPDATED, actor, details);
        });
    }

    private static Map<String, Object> details(String... pairs) {
        Map<String, Object> details = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) details.put(pairs[i], pairs[i + 1]);
        return details;
    }

    private void log(String budgetId, AuditEvent.Action action, String actor, Map<String, Object> details) {
        try {
            audit.log(ENTITY, budgetId, action, actor, json.writeValueAsString(details));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Budget history not serialisable", e);
        }
    }

    private Map<String, Object> parse(String details) {
        if (details == null || details.isBlank()) return Map.of();
        try {
            return json.readValue(details, DETAILS);
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    private static String name(User user) {
        return user.getDisplayName() != null && !user.getDisplayName().isBlank() ? user.getDisplayName() : user.getUsername();
    }
}

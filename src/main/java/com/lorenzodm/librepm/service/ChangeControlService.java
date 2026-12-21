package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.Validator;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

/**
 * Change requests, branches and their proposals, and the merge that applies a branch to the project. A merge is
 * all or nothing: every proposal is checked against the values it was made from, then tasks and budget lines change
 * together with one immutable decision that records what changed. Budget figures of a budget in force never change in
 * place: the merge writes them into a draft revision, which then follows the budget's own approval.
 */
@Service
@Transactional
public class ChangeControlService {
    private static final String MERGE_DECISION = "TASK_FIELDS_MERGED_V1";
    private static final int MAX_MODIFICATIONS = 100;
    /** Who may move a request to which status; IMPLEMENTED comes only from merging a linked branch. */
    private static final Map<String, Set<String>> REQUEST_FLOW = Map.of(
            "DRAFT", Set.of("SUBMITTED"),
            "SUBMITTED", Set.of("DRAFT", "IN_REVIEW", "APPROVED", "REJECTED"),
            "IN_REVIEW", Set.of("SUBMITTED", "APPROVED", "REJECTED"),
            "APPROVED", Set.of("IN_REVIEW"),
            "REJECTED", Set.of(),
            "IMPLEMENTED", Set.of());
    private static final Set<String> MANAGER_STATUSES = Set.of("IN_REVIEW", "APPROVED", "REJECTED");
    private static final Set<String> CLOSED_REQUESTS = Set.of("REJECTED", "IMPLEMENTED");

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final ProjectBranchRepository branches;
    private final BranchModificationRepository modifications;
    private final ChangeRequestRepository requests;
    private final DecisionLogRepository decisions;
    private final TaskRepository tasks;
    private final BudgetLineRepository lines;
    private final ProjectBudgetRepository budgets;
    private final BranchDomains domains;
    private final FinanceBudgetService budgetRules;
    private final BudgetAlerts alerts;
    private final PlanningEngine planning;
    private final PermissionChecker permissions;
    private final AuditService audit;
    private final ObjectMapper json;
    private final Validator validator;
    private final EntityManager em;

    public ChangeControlService(ProjectRepository projects, ProjectMemberRepository members,
                                ProjectBranchRepository branches, BranchModificationRepository modifications,
                                ChangeRequestRepository requests, DecisionLogRepository decisions, TaskRepository tasks,
                                BudgetLineRepository lines, ProjectBudgetRepository budgets, BranchDomains domains,
                                FinanceBudgetService budgetRules, BudgetAlerts alerts, PlanningEngine planning,
                                PermissionChecker permissions, AuditService audit, ObjectMapper json, Validator validator,
                                EntityManager em) {
        this.projects = projects;
        this.members = members;
        this.branches = branches;
        this.modifications = modifications;
        this.requests = requests;
        this.decisions = decisions;
        this.tasks = tasks;
        this.lines = lines;
        this.budgets = budgets;
        this.domains = domains;
        this.budgetRules = budgetRules;
        this.alerts = alerts;
        this.planning = planning;
        this.permissions = permissions;
        this.audit = audit;
        this.json = json;
        this.validator = validator;
        this.em = em;
    }

    public void requireProject(String actor, String projectId, boolean writing) {
        projects.findById(projectId).orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        permissions.requirePermission(actor, projectId, writing ? "PROJECT_WRITE" : "PROJECT_READ");
    }

    public ProjectBranch branch(String projectId, String id) {
        return branches.findById(id).filter(b -> projectId.equals(b.getSourceProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found in project"));
    }

    public ChangeRequest request(String projectId, String id) {
        return requests.findById(id).filter(r -> projectId.equals(r.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found in project"));
    }

    public DecisionLog decision(String projectId, String id) {
        return decisions.findById(id).filter(d -> projectId.equals(d.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Decision not found in project"));
    }

    public BranchModification modification(String branchId, String id) {
        return modifications.findById(id).filter(m -> branchId.equals(m.getBranchId()))
                .orElseThrow(() -> new ResourceNotFoundException("Modification not found in branch"));
    }

    public ProjectBranch lockBranch(String actor, String projectId, String id) {
        requireProject(actor, projectId, true);
        ProjectBranch existing = branch(projectId, id);
        String status = existing.getStatus();
        if ("MERGED".equals(status)) throw new ConflictException("Merged branches are immutable; no changes were applied");
        if (status == null || "__UPDATING__".equals(status)
                || branches.claimMutation(id, projectId, status) != 1) {
            throw new ConflictException("Branch changed concurrently; reload and retry");
        }
        // The CAS locks the MariaDB row and serializes SQLite writers without FOR UPDATE.
        ProjectBranch locked = branch(projectId, id);
        locked.setStatus(status);
        return locked;
    }

    public DecisionLog lockDecision(String actor, String projectId, DecisionLog decision) {
        if (isMergeDecision(decision)) throw new ConflictException("Merge audit records are immutable");
        if (decision.getBranchId() != null) lockBranch(actor, projectId, decision.getBranchId());
        return decision(projectId, decision.getId());
    }

    public boolean mergeVerified(ProjectBranch branch) {
        if (!"MERGED".equals(branch.getStatus())) return false;
        return decisions.findById(mergeDecisionId(branch.getId()))
                .filter(d -> branch.getId().equals(d.getBranchId())
                        && branch.getSourceProjectId().equals(d.getProjectId())
                        && MERGE_DECISION.equals(d.getDecision())).isPresent();
    }

    public boolean canEdit(String actor, String projectId, ProjectBranch branch) {
        return !"MERGED".equals(branch.getStatus()) && permissions.hasPermission(actor, projectId, "PROJECT_WRITE");
    }

    public boolean canMerge(String actor, String projectId, ProjectBranch branch) {
        return mergeable(branch) && manages(actor, projectId);
    }

    /** The project's owner or an administrator: who approves requests and merges branches. */
    public boolean manages(String actor, String projectId) {
        return members.findByProjectIdAndUserId(projectId, actor)
                .filter(m -> m.getRole() == ProjectMember.Role.OWNER || m.getRole() == ProjectMember.Role.ADMIN).isPresent();
    }

    /** Whether the actor sees budget figures in this project (proposals on budget lines are hidden otherwise). */
    public boolean readsBudget(String actor, String projectId) {
        return permissions.hasPermission(actor, projectId, "BUDGET_READ");
    }

    public boolean immutableDecision(DecisionLog decision) {
        if (isMergeDecision(decision)) return true;
        if (decision.getBranchId() == null) return false;
        return branches.findById(decision.getBranchId())
                .map(branch -> !Objects.equals(branch.getSourceProjectId(), decision.getProjectId())
                        || "MERGED".equals(branch.getStatus()))
                .orElse(true);
    }

    /**
     * The merge record as the actor may read it: the before and after amounts of budget lines only with BUDGET_READ,
     * like the proposals they come from. Other decisions carry free text written by people and are returned as is.
     */
    public String visibleImpact(String actor, DecisionLog decision) {
        String impact = decision.getImpactSummary();
        if (impact == null || !isMergeDecision(decision) || readsBudget(actor, decision.getProjectId())) return impact;
        try {
            ArrayNode visible = json.createArrayNode();
            json.readTree(impact).forEach(entry -> {
                if (!BranchDomains.BUDGET_LINE.equals(entry.path("entityType").asText())) visible.add(entry);
            });
            return visible.toString();
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private boolean isMergeDecision(DecisionLog decision) {
        return decision.getBranchId() != null && mergeDecisionId(decision.getBranchId()).equals(decision.getId());
    }

    private String mergeDecisionId(String branchId) {
        return UUID.nameUUIDFromBytes(("LibrePM:branch-merge:v1:" + branchId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    // =========== REQUESTS ===========

    /** The statuses the actor may move the request to from where it is now. */
    public List<String> nextStatuses(String actor, ChangeRequest request) {
        boolean manager = manages(actor, request.getProjectId());
        if (!manager && MANAGER_STATUSES.contains(request.getStatus())) return List.of();
        return flow(request.getStatus()).stream()
                .filter(next -> manager || !MANAGER_STATUSES.contains(next)).sorted().toList();
    }

    /** A new request starts as a draft or, sent at once, as submitted. */
    public String initialStatus(String requested) {
        if (requested == null || "DRAFT".equals(requested)) return "DRAFT";
        if ("SUBMITTED".equals(requested)) return "SUBMITTED";
        throw new BadRequestException("A new change request starts as DRAFT or SUBMITTED");
    }

    /**
     * Moves a request along its flow: review, approval and rejection belong to who manages the project, and so does
     * every step out of review or approval.
     */
    public void move(String actor, ChangeRequest request, String next) {
        if (Objects.equals(next, request.getStatus())) return;
        if (next == null || !REQUEST_FLOW.containsKey(next)) throw new BadRequestException("Unsupported status");
        if (!flow(request.getStatus()).contains(next)) {
            throw new ConflictException("A change request cannot go from " + request.getStatus() + " to " + next);
        }
        if ((MANAGER_STATUSES.contains(next) || MANAGER_STATUSES.contains(request.getStatus()))
                && !manages(actor, request.getProjectId())) {
            throw new ForbiddenException("Only project owners and administrators review, approve or reject change requests");
        }
        request.setStatus(next);
        if ("APPROVED".equals(next) || "REJECTED".equals(next)) {
            request.setResolvedAt(Instant.now());
            request.setApprovedBy("APPROVED".equals(next) ? actor : null);
        } else {
            request.setResolvedAt(null);
            request.setApprovedBy(null);
        }
        audit.log("ChangeRequest", request.getId(), AuditEvent.Action.UPDATED, actor, "{\"status\":\"" + next + "\"}");
    }

    /** Content changes while the request is still being shaped; once decided it is a record. */
    public void requireEditable(ChangeRequest request) {
        if ("APPROVED".equals(request.getStatus()) || CLOSED_REQUESTS.contains(request.getStatus())) {
            throw new ConflictException("A decided change request is read only");
        }
    }

    /**
     * What a request covers is fixed once it leaves the draft: the proposals of its branches change only while it is a
     * draft, so an approval always refers to exactly the proposals the reviewer saw.
     */
    public void requireProposalsOpen(String projectId, ProjectBranch branch) {
        if (branch.getChangeRequestId() == null) return;
        if (!"DRAFT".equals(request(projectId, branch.getChangeRequestId()).getStatus())) {
            throw new ConflictException("The linked change request is under review or decided: return it to draft to change the proposals");
        }
    }

    /**
     * A branch is linked only to a request still being drafted and without a branch: the request is approved, and
     * becomes implemented, for exactly one set of proposals.
     */
    public void requireLinkable(String projectId, String requestId) {
        if (requestId == null) return;
        // The request's row stays locked until the branch is saved, so two branches cannot both pass the check.
        ChangeRequest request = requests.lockInProject(requestId, projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found in project"));
        if (!"DRAFT".equals(request.getStatus())) {
            throw new ConflictException("Link branches to a change request while it is a draft");
        }
        if (!branches.lockByChangeRequestId(requestId).isEmpty()) {
            throw new ConflictException("This change request already covers a branch");
        }
    }

    private static boolean mergeable(ProjectBranch branch) {
        return "ACTIVE".equals(branch.getStatus()) || "APPROVED".equals(branch.getStatus());
    }

    private static Set<String> flow(String status) {
        return status == null ? Set.of() : REQUEST_FLOW.getOrDefault(status, Set.of());
    }

    // =========== PROPOSALS ===========

    public BranchModification addModification(String actor, String projectId, String branchId,
                                              String entityType, String entityId, String modificationType,
                                              String oldValueJson, String newValueJson) {
        requireProposalsOpen(projectId, lockBranch(actor, projectId, branchId));
        requireSupported(entityType, modificationType);
        if (modifications.countByBranchId(branchId) >= MAX_MODIFICATIONS) {
            throw new BadRequestException("A branch supports at most " + MAX_MODIFICATIONS + " modifications");
        }
        ObjectNode proposed = domains.values(entityType, newValueJson);
        ObjectNode baseline;
        if (BranchDomains.BUDGET_LINE.equals(entityType)) {
            permissions.requirePermission(actor, projectId, "BUDGET_READ");
            // The starting value is the one the merge will compare: the revision copy when a revision is in progress.
            baseline = domains.current(mergeTarget(domains.line(projectId, entityId)).line(), proposed);
        } else {
            baseline = domains.current(domains.task(projectId, entityId), proposed);
        }
        if (oldValueJson != null && !baseline.equals(domains.values(entityType, oldValueJson))) {
            throw new ConflictException("Values changed; reload before proposing this modification");
        }
        String identity = identity(projectId, entityType, entityId);
        for (BranchModification previous : modifications.findByBranchIdOrderByModifiedAtDesc(branchId)) {
            // A saved proposal this version cannot apply blocks the branch until someone removes it.
            requireSupported(previous.getEntityType(), previous.getModificationType());
            if (entityType.equals(previous.getEntityType()) && identity.equals(identity(projectId, entityType, previous.getEntityId()))) {
                ObjectNode previousValues = domains.values(entityType, previous.getNewValueJson());
                for (String field : BranchDomains.names(proposed)) {
                    if (previousValues.has(field)) throw new ConflictException("A modification for this field already exists: " + field);
                }
            }
        }
        BranchModification modification = new BranchModification();
        modification.setBranchId(branchId);
        modification.setEntityType(entityType);
        modification.setEntityId(entityId);
        modification.setModificationType("MODIFY");
        modification.setOldValueJson(baseline.toString());
        modification.setNewValueJson(proposed.toString());
        return modifications.save(modification);
    }

    /** The area a branch's proposals touch, in the request's scope vocabulary. */
    public String scopeOf(String branchId) {
        List<BranchModification> proposals = modifications.findByBranchIdOrderByModifiedAtDesc(branchId);
        boolean budget = proposals.stream().anyMatch(m -> BranchDomains.BUDGET_LINE.equals(m.getEntityType()));
        List<ObjectNode> taskValues = proposals.stream().filter(m -> BranchDomains.TASK.equals(m.getEntityType()))
                .map(m -> stored(m, m.getNewValueJson())).toList();
        if (budget && !taskValues.isEmpty()) return "ALL";
        if (budget) return "BUDGET";
        return BranchDomains.touchesPlan(taskValues) ? "SCHEDULE" : "SCOPE";
    }

    /** Proposals the actor may see: budget figures only with BUDGET_READ. */
    public List<BranchModification> visibleModifications(String actor, String projectId, String branchId) {
        boolean budget = readsBudget(actor, projectId);
        return modifications.findByBranchIdOrderByModifiedAtDesc(branchId).stream()
                .filter(m -> budget || !BranchDomains.BUDGET_LINE.equals(m.getEntityType())).toList();
    }

    // =========== MERGE ===========

    /** Every reason the branch cannot be merged by the actor now; empty when it can. */
    public List<String> mergeBlockers(String actor, String projectId, ProjectBranch branch) {
        List<BranchModification> changes = modifications.findByBranchIdOrderByModifiedAtDesc(branch.getId());
        List<String> blockers = new ArrayList<>();
        if (!mergeable(branch)) blockers.add("BRANCH_CLOSED");
        if (!manages(actor, projectId)) blockers.add("NOT_MANAGER");
        if (changes.stream().anyMatch(c -> BranchDomains.BUDGET_LINE.equals(c.getEntityType()))
                && !permissions.hasPermission(actor, projectId, "BUDGET_WRITE")) blockers.add("BUDGET_ROLE");
        if (branch.getChangeRequestId() != null) {
            requests.findById(branch.getChangeRequestId()).filter(r -> "APPROVED".equals(r.getStatus()))
                    .ifPresentOrElse(r -> { }, () -> blockers.add("REQUEST_NOT_APPROVED"));
        }
        if (changes.isEmpty()) blockers.add("EMPTY");
        return blockers;
    }

    public ProjectBranch merge(String actor, String projectId, String branchId) {
        requireProject(actor, projectId, true);
        ProjectMember member = members.findByProjectIdAndUserId(projectId, actor)
                .orElseThrow(() -> new ForbiddenException("Project membership required"));
        if (member.getRole() != ProjectMember.Role.OWNER && member.getRole() != ProjectMember.Role.ADMIN) {
            throw new ForbiddenException("Only project owners and administrators can merge branches");
        }
        ProjectBranch branch = lockBranch(actor, projectId, branchId);
        if (!mergeable(branch)) {
            throw new ConflictException("Only active or approved branches can be merged");
        }
        ChangeRequest linked = branch.getChangeRequestId() == null ? null : request(projectId, branch.getChangeRequestId());
        if (linked != null && !"APPROVED".equals(linked.getStatus())) {
            throw new ConflictException("The linked change request must be approved before merging");
        }
        List<BranchModification> changes = modifications.findByBranchIdOrderByModifiedAtDesc(branchId);
        if (changes.isEmpty()) throw new ConflictException("Branch has no task modifications to apply");
        if (changes.size() > MAX_MODIFICATIONS) throw new ConflictException("Branch exceeds the supported modification limit");
        if (changes.stream().anyMatch(c -> BranchDomains.BUDGET_LINE.equals(c.getEntityType()))) {
            if (!permissions.hasPermission(actor, projectId, "BUDGET_WRITE")) {
                throw new ForbiddenException("Merging budget changes needs permission to change the budget");
            }
        }

        Map<String, Task> affected = new LinkedHashMap<>();
        Map<String, Set<String>> changedFields = new HashMap<>();
        List<Patch> plan = new ArrayList<>();
        for (BranchModification change : changes) {
            if (!BranchDomains.supported(change.getEntityType(), change.getModificationType())) {
                throw new ConflictException("Unsupported saved modification; preserve or remove it before merging: " + change.getId());
            }
            ObjectNode before = stored(change, change.getOldValueJson());
            ObjectNode after = stored(change, change.getNewValueJson());
            if (!BranchDomains.names(before).equals(BranchDomains.names(after))) {
                throw new ConflictException("Modification baseline fields do not match proposed fields");
            }
            BranchDomains.Line line = BranchDomains.BUDGET_LINE.equals(change.getEntityType())
                    ? mergeTarget(domains.line(projectId, change.getEntityId())) : null;
            // A line of a budget in force and its copy in the revision are the same line for the merge.
            String key = line == null ? change.getEntityType() + ":" + change.getEntityId() : BranchDomains.BUDGET_LINE + ":" + canonical(line);
            Set<String> used = changedFields.computeIfAbsent(key, id -> new HashSet<>());
            for (String field : BranchDomains.names(after)) {
                if (!used.add(field)) throw new ConflictException("Overlapping modifications of the same field: " + field);
            }
            if (line == null) {
                Task task = affected.computeIfAbsent(change.getEntityId(), id -> domains.task(projectId, id));
                if (!domains.current(task, after).equals(before)) throw new ConflictException("Task changed since proposal: " + task.getId());
                plan.add(new Patch(change, task, null, before, after));
            } else {
                if (!domains.current(line.line(), after).equals(before)) {
                    throw new ConflictException("Budget line changed since proposal: " + change.getEntityId());
                }
                plan.add(new Patch(change, null, line, before, after));
            }
        }

        ArrayNode auditChanges = json.createArrayNode();
        Map<String, ArrayNode> taskAudit = new HashMap<>();
        Map<String, ProjectBudget> revisions = new HashMap<>();
        for (Patch patch : plan) {
            ObjectNode entry = json.createObjectNode();
            entry.put("modificationId", patch.change().getId());
            entry.put("entityType", patch.change().getEntityType());
            if (patch.task() != null) {
                domains.apply(patch.task(), patch.after());
                entry.put("taskId", patch.task().getId());
                taskAudit.computeIfAbsent(patch.task().getId(), id -> json.createArrayNode()).add(entry);
            } else {
                entry.put("budgetLineId", patch.change().getEntityId());
                entry.put("budgetId", applyBudget(actor, patch, revisions));
            }
            entry.set("before", patch.before());
            entry.set("after", patch.after());
            auditChanges.add(entry);
        }
        for (Task task : affected.values()) {
            if (!validator.validate(task).isEmpty()) throw new BadRequestException("Proposed task values are invalid");
            tasks.save(task);
        }
        flushConflicts(); // Includes Task @Version checks before any final success is recorded.
        DecisionLog decision = new DecisionLog();
        decision.setId(mergeDecisionId(branchId));
        if (decisions.existsById(decision.getId())) throw new ConflictException("Branch merge has already been recorded");
        decision.setProjectId(projectId);
        decision.setBranchId(branchId);
        decision.setChangeRequestId(branch.getChangeRequestId());
        decision.setTitle(branch.getName());
        decision.setDecision(MERGE_DECISION);
        decision.setDecidedBy(actor);
        decision.setImpactSummary(auditChanges.toString());
        decisions.save(decision);
        for (Task task : affected.values()) {
            ObjectNode details = json.createObjectNode();
            details.put("branchId", branchId);
            details.set("modifications", taskAudit.get(task.getId()));
            audit.log("Task", task.getId(), AuditEvent.Action.UPDATED, actor, details.toString());
        }
        if (linked != null) {
            linked.setStatus("IMPLEMENTED");
            requests.save(linked);
            audit.log("ChangeRequest", linked.getId(), AuditEvent.Action.UPDATED, actor, "{\"status\":\"IMPLEMENTED\",\"branchId\":\"" + branchId + "\"}");
        }
        branch.setStatus("MERGED");
        branch.setMergedAt(Instant.now());
        branches.save(branch);
        flushConflicts();
        if (BranchDomains.touchesPlan(plan.stream().filter(p -> p.task() != null).map(Patch::after).toList())) {
            planning.recalculatePlan(projectId);
        }
        if (plan.stream().anyMatch(p -> p.line() != null)) alerts.check(projectId);
        return branch;
    }

    /**
     * The line a merge writes for a budget proposal: the line itself in a draft budget; in a budget in force, its copy
     * in the revision in progress when there is one (a revision the merge creates copies the line as it is). 409 when
     * the merge would refuse the line, so that the comparison and the merge give the same answer.
     */
    public BranchDomains.Line mergeTarget(BranchDomains.Line line) {
        domains.requireProposable(line);
        if (!FinanceBudgetService.APPROVED.equals(line.budget().getStatus())) return line;
        List<ProjectBudget> open = budgets.findByPreviousVersionId(line.budget().getId());
        if (open.isEmpty()) return line;
        ProjectBudget revision = open.get(0);
        BudgetLine copy = lines.findByBudgetIdOrderBySortOrderAsc(revision.getId()).stream()
                .filter(l -> line.line().getId().equals(l.getSourceLineId())).findFirst()
                .orElseThrow(() -> new ConflictException("The budget revision in progress no longer has this line: " + line.line().getId()));
        BranchDomains.Line target = new BranchDomains.Line(copy, revision);
        domains.requireProposable(target);
        return target;
    }

    /** What a proposal changes: the task, or the budget line whatever version of the budget it was picked from. */
    private String identity(String projectId, String entityType, String entityId) {
        if (!BranchDomains.BUDGET_LINE.equals(entityType)) return entityId;
        try {
            return canonical(domains.line(projectId, entityId));
        } catch (ResourceNotFoundException | BadRequestException gone) {
            return entityId;
        }
    }

    /**
     * {@link #mergeTarget} for readers that only need to know: empty when the merge would refuse the line. The refusal
     * stays inside this call, so it does not mark the caller's transaction for rollback.
     */
    @Transactional(readOnly = true)
    public Optional<BranchDomains.Line> mergeTargetIfAccepted(BranchDomains.Line line) {
        try {
            return Optional.of(mergeTarget(line));
        } catch (ConflictException refused) {
            return Optional.empty();
        }
    }

    /** The line of the budget in force a revision copy comes from, or the line itself. */
    private static String canonical(BranchDomains.Line line) {
        return line.line().getSourceLineId() != null && !FinanceBudgetService.APPROVED.equals(line.budget().getStatus())
                && line.budget().getPreviousVersionId() != null ? line.line().getSourceLineId() : line.line().getId();
    }

    /**
     * Writes a planned amount. A draft budget (or the revision in progress, already resolved by {@link #mergeTarget})
     * takes it directly; a budget in force without a revision gets one, shared by every line of the merge, and the
     * amount goes into the line's fresh copy. Returns the budget that changed.
     */
    private String applyBudget(String actor, Patch patch, Map<String, ProjectBudget> revisions) {
        ProjectBudget budget = patch.line().budget();
        BudgetLine target = patch.line().line();
        if (FinanceBudgetService.APPROVED.equals(budget.getStatus())) {
            ProjectBudget inForce = budget;
            ProjectBudget revision = revisions.computeIfAbsent(budget.getId(), id -> budgetRules.revise(actor, inForce));
            String source = target.getId();
            target = lines.findByBudgetIdOrderBySortOrderAsc(revision.getId()).stream()
                    .filter(l -> source.equals(l.getSourceLineId())).findFirst()
                    .orElseThrow(() -> new ConflictException("The budget revision no longer has this line: " + source));
            budget = revision;
        }
        budgetRules.updateLine(actor, budget, target, Map.of("plannedAmount", patch.after().get("plannedAmount").doubleValue()));
        return budget.getId();
    }

    private void flushConflicts() {
        try {
            em.flush();
        } catch (OptimisticLockException | OptimisticLockingFailureException error) {
            throw new ConflictException("Task changed during merge; no branch changes were applied");
        }
    }

    private void requireSupported(String entityType, String modificationType) {
        if (!BranchDomains.supported(entityType, modificationType)) {
            throw new BadRequestException("Only MODIFY of task fields or budget line planned amounts is supported; no changes were applied");
        }
    }

    private ObjectNode stored(BranchModification change, String value) {
        try {
            return domains.values(change.getEntityType(), value);
        } catch (BadRequestException error) {
            throw new ConflictException("Invalid saved modification; preserve or remove it before merging: " + change.getId());
        }
    }

    private record Patch(BranchModification change, Task task, BranchDomains.Line line, ObjectNode before, ObjectNode after) {}
}

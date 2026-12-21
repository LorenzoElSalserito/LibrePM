package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.BudgetLine;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ProjectBudget;
import com.lorenzodm.librepm.repository.BudgetLineRepository;
import com.lorenzodm.librepm.repository.ProjectBudgetRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The spending alert of the budget in force. Its shares are the budget's threshold (80 % unless chosen) and 100 %:
 * when recorded spending reaches a share not yet reported, the person responsible for the project (its owner) gets a
 * {@code BUDGET_THRESHOLD} notification, once; when spending falls back below a share, that share is armed again.
 */
@Service
@Transactional
public class BudgetAlerts {

    public static final int DEFAULT_THRESHOLD = 80;

    private final ProjectBudgetRepository budgets;
    private final BudgetLineRepository lines;
    private final ProjectRepository projects;
    private final FinanceBudgetService budgetRules;
    private final NotificationService notifications;

    public BudgetAlerts(ProjectBudgetRepository budgets, BudgetLineRepository lines, ProjectRepository projects,
                        FinanceBudgetService budgetRules, NotificationService notifications) {
        this.budgets = budgets;
        this.lines = lines;
        this.projects = projects;
        this.budgetRules = budgetRules;
        this.notifications = notifications;
    }

    public static int threshold(ProjectBudget budget) {
        return budget.getAlertThreshold() == null ? DEFAULT_THRESHOLD : budget.getAlertThreshold();
    }

    /** Sets the threshold of a budget (a whole percent from 1 to 100) and checks it at once. */
    public ProjectBudget setThreshold(ProjectBudget budget, Object value) {
        Integer share = value instanceof Number number ? share(number.doubleValue()) : null;
        if (share == null) throw new BadRequestException("BUDGET_THRESHOLD_INVALID");
        budget.setAlertThreshold(share);
        ProjectBudget saved = budgets.save(budget);
        check(saved.getProjectId());
        return saved;
    }

    /** A whole percent from 1 to 100, or null: checked on the number itself, before any narrowing to int. */
    public static Integer share(double value) {
        return value == Math.rint(value) && value >= 1 && value <= 100 ? (int) value : null;
    }

    /** Compares the spending of the budget in force with its shares; call it after spending or the plan changed. */
    public void check(String projectId) {
        Optional<ProjectBudget> reference = budgetRules.reference(projectId);
        if (reference.isEmpty()) return;
        ProjectBudget budget = reference.get();
        List<BudgetLine> budgetLines = lines.findByBudgetIdOrderBySortOrderAsc(budget.getId());
        double planned = budgetLines.stream().mapToDouble(BudgetLine::getPlannedAmount).sum();
        double actual = budgetLines.stream().mapToDouble(BudgetLine::getActualAmount).sum();
        Integer reached = reached(planned, actual, threshold(budget));
        Integer before = budget.getAlertNotified();
        if (Objects.equals(reached, before)) return;
        budgets.setAlertNotified(budget.getId(), reached);
        budget.setAlertNotified(reached);
        if (reached != null && (before == null || reached > before)) notifyResponsible(budget, reached, actual / planned * 100);
    }

    /** The highest share reached, or null below the first one or without a plan. */
    static Integer reached(double planned, double actual, int threshold) {
        if (planned <= 0) return null;
        double share = actual / planned * 100;
        if (share >= 100) return 100;
        return share >= threshold ? threshold : null;
    }

    private void notifyResponsible(ProjectBudget budget, int share, double spent) {
        Project project = projects.findById(budget.getProjectId()).orElse(null);
        if (project == null || project.getOwner() == null) return;
        notifications.create(project.getOwner(), null, Notification.NotificationType.BUDGET_THRESHOLD,
                "Spending of " + project.getName() + " reached " + Math.round(spent) + " % of the budget (alert at " + share + " %)",
                "BUDGET", budget.getId(), project.getId(), project.getName());
    }
}

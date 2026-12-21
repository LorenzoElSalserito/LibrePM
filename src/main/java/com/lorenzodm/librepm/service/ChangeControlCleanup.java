package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.ProjectBranch;
import com.lorenzodm.librepm.repository.BranchModificationRepository;
import com.lorenzodm.librepm.repository.ChangeRequestRepository;
import com.lorenzodm.librepm.repository.DecisionLogRepository;
import com.lorenzodm.librepm.repository.ProjectBranchRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Removes a project's change control records: its decision log, its branches with their modifications and its change
 * requests, in the order their foreign keys need (MariaDB schemas copied from SQLite keep keys without cascade).
 */
@Component
@Transactional
public class ChangeControlCleanup {

    private final DecisionLogRepository decisions;
    private final ProjectBranchRepository branches;
    private final BranchModificationRepository modifications;
    private final ChangeRequestRepository requests;

    public ChangeControlCleanup(DecisionLogRepository decisions, ProjectBranchRepository branches,
                                BranchModificationRepository modifications, ChangeRequestRepository requests) {
        this.decisions = decisions;
        this.branches = branches;
        this.modifications = modifications;
        this.requests = requests;
    }

    public void deleteProjectRecords(String projectId) {
        decisions.deleteAll(decisions.findByProjectIdOrderByDecidedAtDesc(projectId));
        decisions.flush();
        for (ProjectBranch branch : branches.findBySourceProjectIdOrderByCreatedAtDesc(projectId)) {
            modifications.deleteAll(modifications.findByBranchIdOrderByModifiedAtDesc(branch.getId()));
            branches.delete(branch);
        }
        branches.flush();
        requests.deleteAll(requests.findByProjectIdOrderByRequestedAtDesc(projectId));
    }
}

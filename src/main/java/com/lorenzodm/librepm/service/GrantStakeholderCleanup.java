package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Removes the grants and stakeholder records of a project that is being deleted: SQLite runs without foreign keys
 * and MariaDB keys have no cascade, so nothing is left behind and nothing blocks the deletion. A sponsor or donor the
 * project registered stays when another project still records a commitment or donation of theirs, and moves there.
 */
@Service
public class GrantStakeholderCleanup {

    private final GrantCallRepository calls;
    private final CallRequirementRepository requirements;
    private final SubmissionPackageRepository submissions;
    private final ObligationRecordRepository obligations;
    private final ReportingPeriodRepository periods;
    private final StakeholderRepository stakeholders;
    private final PartnerOrganisationRepository partners;
    private final SponsorRepository sponsors;
    private final SponsorCommitmentRepository commitments;
    private final DonorRepository donors;
    private final DonationRepository donations;

    public GrantStakeholderCleanup(GrantCallRepository calls, CallRequirementRepository requirements,
                                   SubmissionPackageRepository submissions, ObligationRecordRepository obligations,
                                   ReportingPeriodRepository periods, StakeholderRepository stakeholders,
                                   PartnerOrganisationRepository partners, SponsorRepository sponsors,
                                   SponsorCommitmentRepository commitments, DonorRepository donors,
                                   DonationRepository donations) {
        this.calls = calls;
        this.requirements = requirements;
        this.submissions = submissions;
        this.obligations = obligations;
        this.periods = periods;
        this.stakeholders = stakeholders;
        this.partners = partners;
        this.sponsors = sponsors;
        this.commitments = commitments;
        this.donors = donors;
        this.donations = donations;
    }

    /** Before the project's budgets and deliverables go: obligations point at them. */
    @Transactional
    public void deleteProjectRecords(String projectId) {
        obligations.deleteAll(obligations.findByProjectIdOrderByDeadlineAsc(projectId));
        periods.deleteAll(periods.findByProjectIdOrderByDueDateAsc(projectId));
        for (GrantCall call : calls.findByProjectId(projectId)) {
            requirements.deleteByCallId(call.getId());
            submissions.deleteByCallId(call.getId());
            calls.delete(call);
        }
        stakeholders.deleteAll(stakeholders.findByProjectIdOrderByNameAsc(projectId));
        partners.deleteAll(partners.findByProjectIdOrderByNameAsc(projectId));
        commitments.deleteAll(commitments.findByProjectIdOrderBySponsorIdAsc(projectId));
        donations.deleteAll(donations.findByProjectIdOrderByDonationDateDesc(projectId));
        for (Sponsor sponsor : sponsors.findByProjectId(projectId)) {
            List<SponsorCommitment> elsewhere = commitments.findBySponsorId(sponsor.getId());
            if (elsewhere.isEmpty()) sponsors.delete(sponsor);
            else sponsor.setProjectId(elsewhere.get(0).getProjectId());
        }
        for (Donor donor : donors.findByProjectId(projectId)) {
            List<Donation> elsewhere = donations.findByDonorId(donor.getId()).stream().filter(d -> d.getProjectId() != null).toList();
            if (elsewhere.isEmpty()) {
                donations.deleteAll(donations.findByDonorId(donor.getId()));
                donors.delete(donor);
            } else {
                donor.setProjectId(elsewhere.get(0).getProjectId());
            }
        }
    }
}

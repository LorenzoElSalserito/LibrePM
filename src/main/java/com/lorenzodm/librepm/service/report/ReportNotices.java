package com.lorenzodm.librepm.service.report;

import com.lorenzodm.librepm.core.entity.GrantVocabulary;
import com.lorenzodm.librepm.core.entity.PartnerOrganisation;
import com.lorenzodm.librepm.repository.PartnerOrganisationRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * The notice at the end of the spreadsheets' first sheet, as the other app of the suite writes it: the organisation (the
 * project's coordinating partner, when it has one), the document, when it was made, and the clause asking to check it.
 * A sheet of its own, as in that app, would change the sheet lists that existing reports and their checks rely on.
 */
@Service
public class ReportNotices {

    private final PartnerOrganisationRepository partners;

    public ReportNotices(PartnerOrganisationRepository partners) {
        this.partners = partners;
    }

    /** {@code report} with its notice; {@code projectId} is null for reports that span projects. */
    public Report attach(Report report, String projectId, ReportLabels labels, LocalDateTime now) {
        List<Report.Fact> facts = new ArrayList<>();
        if (projectId != null) {
            partners.findByProjectIdOrderByNameAsc(projectId).stream()
                    .filter(p -> GrantVocabulary.PartnerRole.COORDINATOR.name().equals(p.getRoleInProject()))
                    .map(PartnerOrganisation::getName).findFirst()
                    .ifPresent(name -> facts.add(new Report.Fact(labels.get("notice.organization"), name)));
        }
        facts.add(new Report.Fact(labels.get("notice.document"), report.title()));
        facts.add(new Report.Fact(labels.get("generated"),
                DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT).withLocale(labels.locale()).format(now)));
        return report.withNotice(new Report.Notice(labels.get("notice.title"), facts, labels.get("notice.clause")));
    }
}

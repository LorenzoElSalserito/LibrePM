package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.report.OverviewReports;
import com.lorenzodm.librepm.service.report.ReportFormat;
import com.lorenzodm.librepm.service.report.ReportLabels;
import com.lorenzodm.librepm.service.report.ReportNotices;
import com.lorenzodm.librepm.service.report.ReportWriter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** The light portfolio report of the projects a person reads, for that person only. */
@RestController
public class PortfolioReportController {

    private final OverviewReports overview;
    private final ReportWriter writer;
    private final ProjectAccess access;
    private final ReportNotices notices;

    public PortfolioReportController(OverviewReports overview, ReportWriter writer, ProjectAccess access, ReportNotices notices) {
        this.notices = notices;
        this.overview = overview;
        this.writer = writer;
        this.access = access;
    }

    @GetMapping("/api/users/{userId}/reports/portfolio")
    public ResponseEntity<byte[]> portfolio(@CurrentUser String actor, @PathVariable String userId,
                                            @RequestParam(required = false) String format, @RequestParam(required = false) String lang) {
        access.requireSelf(actor, userId);
        ReportFormat chosen = ReportFormat.parse(format);
        ReportLabels labels = ReportLabels.of(lang);
        return ProjectReportController.file(notices.attach(overview.portfolio(actor, labels, LocalDate.now()), null, labels, LocalDateTime.now()),
                chosen, labels, writer);
    }
}

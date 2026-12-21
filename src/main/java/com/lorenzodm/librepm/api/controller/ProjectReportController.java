package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.report.OverviewReports;
import com.lorenzodm.librepm.service.report.ProjectReports;
import com.lorenzodm.librepm.service.report.Report;
import com.lorenzodm.librepm.service.report.ReportFormat;
import com.lorenzodm.librepm.service.report.ReportLabels;
import com.lorenzodm.librepm.service.report.ReportNotices;
import com.lorenzodm.librepm.service.report.ReportWriter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * The budget, time and cost, and grant health reports of a project, as ODS, XLSX, PDF, CSV or Markdown. Each route
 * checks the permission of its area itself (BUDGET_READ, GRANT_READ), so a finance or grants role reads them without
 * the rest of the project.
 */
@RestController
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}/reports")
public class ProjectReportController {

    private final ProjectReports reports;
    private final OverviewReports overview;
    private final ReportWriter writer;
    private final ProjectAccess access;
    private final ReportNotices notices;

    public ProjectReportController(ProjectReports reports, OverviewReports overview, ReportWriter writer, ProjectAccess access,
                                   ReportNotices notices) {
        this.notices = notices;
        this.reports = reports;
        this.overview = overview;
        this.writer = writer;
        this.access = access;
    }

    @GetMapping("/budget")
    public ResponseEntity<byte[]> budget(@CurrentUser String actor, @PathVariable String projectId,
                                         @RequestParam(required = false) String format, @RequestParam(required = false) String lang) {
        access.require(actor, projectId, "BUDGET_READ");
        ReportFormat chosen = ReportFormat.parse(format);
        ReportLabels labels = ReportLabels.of(lang);
        return file(reports.budget(projectId, labels, LocalDate.now()), projectId, chosen, labels);
    }

    @GetMapping("/time-cost")
    public ResponseEntity<byte[]> timeAndCost(@CurrentUser String actor, @PathVariable String projectId,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                              @RequestParam(required = false) String format, @RequestParam(required = false) String lang) {
        access.require(actor, projectId, "BUDGET_READ");
        ProjectReports.requirePeriod(from, to);
        ReportFormat chosen = ReportFormat.parse(format);
        ReportLabels labels = ReportLabels.of(lang);
        return file(reports.timeAndCost(projectId, from, to, labels, LocalDate.now()), projectId, chosen, labels);
    }

    @GetMapping("/grants")
    public ResponseEntity<byte[]> grants(@CurrentUser String actor, @PathVariable String projectId,
                                         @RequestParam(required = false) String format, @RequestParam(required = false) String lang) {
        access.require(actor, projectId, "GRANT_READ");
        ReportFormat chosen = ReportFormat.parse(format);
        ReportLabels labels = ReportLabels.of(lang);
        return file(overview.grants(actor, projectId, labels, LocalDate.now()), projectId, chosen, labels);
    }

    static ResponseEntity<byte[]> file(Report report, ReportFormat format, ReportLabels labels, ReportWriter writer) {
        byte[] body = writer.write(report, format, labels.locale());
        String name = ReportWriter.fileName(report.title(), LocalDate.now(), format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, format.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
    }

    private ResponseEntity<byte[]> file(Report report, String projectId, ReportFormat format, ReportLabels labels) {
        return file(notices.attach(report, projectId, labels, LocalDateTime.now()), format, labels, writer);
    }
}

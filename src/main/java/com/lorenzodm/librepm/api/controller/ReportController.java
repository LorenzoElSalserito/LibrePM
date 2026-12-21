package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.service.ReportGenerationService;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/report")
public class ReportController {

    private static final String PROJECT_READ = "PROJECT_READ";

    private final ReportGenerationService reportService;
    private final ProjectAccess access;

    public ReportController(ReportGenerationService reportService, ProjectAccess access) {
        this.access = access;
        this.reportService = reportService;
    }

    @GetMapping
    public ResponseEntity<byte[]> generateReport(
            @CurrentUser String actor, @PathVariable String projectId,
            @RequestParam(defaultValue = "EXECUTIVE_SUMMARY") String type) {
        access.require(actor, projectId, PROJECT_READ);
        ReportGenerationService.ReportType reportType = RequestValues.choice(ReportGenerationService.ReportType.class, type);

        byte[] pdf = reportService.generateReport(projectId, reportType);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + reportType.name().toLowerCase(java.util.Locale.ROOT) + "-" + projectId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}

package com.lorenzodm.librepm.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.service.EventJournalService;
import com.lorenzodm.librepm.service.WorkspacePackageService;
import com.lorenzodm.librepm.service.WorkspaceTransferService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import java.time.LocalDate;
import java.util.Map;

/**
 * Portable JSON export/import of a user's workspace, also as a package (ZIP with a manifest of counts and checksums).
 * Works on every database engine (SQLite and shared MariaDB), unlike the raw .db transfer in
 * {@link DatabaseTransferController}. After an import, what was saved is compared with the file: differences become
 * cases of the guided recovery.
 */
@RestController
@RequestMapping("/api/users/{userId}/workspace")
public class WorkspaceTransferController {

    private static final long MAX_PACKAGE = 50L * 1024 * 1024;

    private final WorkspaceTransferService workspaceTransferService;
    private final WorkspacePackageService packages;
    private final EventJournalService eventJournalService;

    public WorkspaceTransferController(WorkspaceTransferService workspaceTransferService, WorkspacePackageService packages,
                                       EventJournalService eventJournalService) {
        this.workspaceTransferService = workspaceTransferService;
        this.packages = packages;
        this.eventJournalService = eventJournalService;
    }

    @GetMapping(value = "/export", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> export(@PathVariable String userId) {
        Map<String, Object> doc = workspaceTransferService.export(userId);
        eventJournalService.record("WORKSPACE_EXPORT", "USER", userId, "{\"format\":\"json\"}", userId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"LibrePM-export-" + LocalDate.now() + ".json\"")
                .body(doc);
    }

    @PostMapping(value = "/import", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<WorkspaceTransferService.ImportSummary> importWorkspace(
            @PathVariable String userId,
            @RequestBody JsonNode body) {
        WorkspaceTransferService.ImportSummary summary = packages.importDocument(userId, body).summary();
        eventJournalService.record("WORKSPACE_IMPORT", "USER", userId,
                "{\"projects\":" + summary.projects() + ",\"tasks\":" + summary.tasks() + "}", userId);
        return ResponseEntity.ok(summary);
    }

    @GetMapping(value = "/package", produces = "application/zip")
    public ResponseEntity<byte[]> exportPackage(@PathVariable String userId) {
        byte[] zip = packages.export(userId);
        eventJournalService.record("WORKSPACE_EXPORT", "USER", userId, "{\"format\":\"package\"}", userId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"LibrePM-workspace-" + LocalDate.now() + ".zip\"")
                .body(zip);
    }

    @PostMapping(value = "/package", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WorkspacePackageService.ImportResult importPackage(@PathVariable String userId,
                                                              @RequestParam("file") MultipartFile file,
                                                              @RequestHeader(value = "Idempotency-Key", required = false) String key) throws IOException {
        if (file.isEmpty()) throw new BadRequestException("PACKAGE_UNREADABLE");
        if (file.getSize() > MAX_PACKAGE) throw new BadRequestException("PACKAGE_TOO_LARGE");
        WorkspacePackageService.ImportResult result = packages.importPackage(userId, file.getBytes(), key);
        eventJournalService.record("WORKSPACE_IMPORT", "USER", userId, "{\"format\":\"package\",\"projects\":"
                + result.summary().projects() + ",\"tasks\":" + result.summary().tasks() + "}", userId);
        return result;
    }
}

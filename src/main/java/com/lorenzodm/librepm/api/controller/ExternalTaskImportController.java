package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ExternalTaskImportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Work packages of OpenProject and issues of Jira, from their CSV or XLSX export, into the tasks of a project: a dry run
 * that writes nothing, then the import. Both need the right to change tasks (TASK_WRITE), checked by the service.
 */
@RestController
@ChecksOwnPermissions
@RequestMapping("/api/projects/{projectId}/external-import")
public class ExternalTaskImportController {

    private static final long MAX_FILE = 20L * 1024 * 1024;

    private final ExternalTaskImportService imports;

    public ExternalTaskImportController(ExternalTaskImportService imports) {
        this.imports = imports;
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ExternalTaskImportService.Report preview(@CurrentUser String actor, @PathVariable String projectId,
                                                    @RequestParam("file") MultipartFile file) throws IOException {
        return imports.preview(actor, projectId, file.getOriginalFilename(), bytes(file));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ExternalTaskImportService.Report importFile(@CurrentUser String actor, @PathVariable String projectId,
                                                       @RequestHeader(value = "Idempotency-Key", required = false) String key,
                                                       @RequestParam("file") MultipartFile file) throws IOException {
        return imports.importFile(actor, projectId, file.getOriginalFilename(), bytes(file), key);
    }

    private static byte[] bytes(MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new BadRequestException("TABLE_EMPTY");
        if (file.getSize() > MAX_FILE) throw new BadRequestException("TABLE_TOO_LARGE");
        return file.getBytes();
    }
}

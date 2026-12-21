package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.WikiImportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Markdown pages, one file or a ZIP of folders, into the wiki of a project: a dry run that writes nothing, then the
 * import. Both need the right to change the project's knowledge (KNOWLEDGE_WRITE).
 */
@RestController
@ChecksOwnPermissions
@RequestMapping("/api/projects/{projectId}/wiki-import")
public class WikiImportController {

    private static final long MAX_FILE = 50L * 1024 * 1024;
    private static final String WRITE = "KNOWLEDGE_WRITE";

    private final WikiImportService imports;
    private final ProjectAccess access;

    public WikiImportController(WikiImportService imports, ProjectAccess access) {
        this.imports = imports;
        this.access = access;
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public WikiImportService.Report preview(@CurrentUser String actor, @PathVariable String projectId,
                                            @RequestParam("file") MultipartFile file) throws IOException {
        access.require(actor, projectId, WRITE);
        return imports.preview(file.getOriginalFilename(), bytes(file));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public WikiImportService.Report importFile(@CurrentUser String actor, @PathVariable String projectId,
                                               @RequestHeader(value = "Idempotency-Key", required = false) String key,
                                               @RequestParam("file") MultipartFile file) throws IOException {
        access.require(actor, projectId, WRITE);
        return imports.importFile(actor, projectId, file.getOriginalFilename(), bytes(file), key);
    }

    private static byte[] bytes(MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new BadRequestException("WIKI_IMPORT_EMPTY");
        if (file.getSize() > MAX_FILE) throw new BadRequestException("WIKI_IMPORT_TOO_LARGE");
        return file.getBytes();
    }
}

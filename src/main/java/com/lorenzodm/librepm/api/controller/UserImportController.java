package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.UserImportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Users from a members sheet: the templates to fill in (ODS first, XLSX as an alternative), the preview that writes
 * nothing and the import of the corrected rows. Every route names its caller; the imported profiles record who created
 * them.
 */
@RestController
@RequestMapping("/api/user-import")
public class UserImportController {

    /** A members sheet of 1000 rows is far below this; anything larger is not one. */
    private static final long MAX_FILE = 5L * 1024 * 1024;
    private static final Map<String, String> TEMPLATE_TYPES = Map.of(
            "ods", "application/vnd.oasis.opendocument.spreadsheet",
            "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final UserImportService imports;

    public UserImportController(UserImportService imports) {
        this.imports = imports;
    }

    public record ImportRequest(List<UserImportService.Row> rows) { }

    @GetMapping("/template/{format}")
    public ResponseEntity<byte[]> template(@CurrentUser String actor, @PathVariable String format) throws IOException {
        String type = TEMPLATE_TYPES.get(format);
        if (type == null) throw new ResourceNotFoundException("Modello non disponibile: " + format);
        try (InputStream in = getClass().getResourceAsStream("/user-import/librepm-users." + format)) {
            if (in == null) throw new ResourceNotFoundException("Modello non disponibile: " + format);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(type))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename("LibrePM-utenti." + format).build().toString())
                    .body(in.readAllBytes());
        }
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserImportService.Report preview(@CurrentUser String actor, @RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new BadRequestException("TABLE_EMPTY");
        if (file.getSize() > MAX_FILE) throw new BadRequestException("TABLE_TOO_LARGE");
        return imports.preview(file.getOriginalFilename(), file.getBytes());
    }

    @PostMapping("/check")
    public UserImportService.Report check(@CurrentUser String actor, @RequestBody ImportRequest request) {
        return imports.verify(request.rows());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserImportService.Report importRows(@CurrentUser String actor,
                                               @RequestHeader(value = "Idempotency-Key", required = false) String key,
                                               @RequestBody ImportRequest request) {
        return imports.importRows(actor, request.rows(), key);
    }

    /** Rows that are no longer valid: nothing was written, the report tells which and why. */
    @ExceptionHandler(UserImportService.RejectedException.class)
    public ResponseEntity<UserImportService.Report> rejected(UserImportService.RejectedException e) {
        return ResponseEntity.unprocessableEntity().body(e.report());
    }
}

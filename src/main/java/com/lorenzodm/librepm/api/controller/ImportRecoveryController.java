package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.ImportRecoveryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * The guided recovery after a workspace import: the open cases of the caller, one correction at a time. A correction is
 * applied only if the saved value is still the one shown ({@code seen}) and the case closes only after a new check.
 */
@RestController
@RequestMapping("/api/import-recovery")
public class ImportRecoveryController {

    private final ImportRecoveryService recovery;

    public ImportRecoveryController(ImportRecoveryService recovery) {
        this.recovery = recovery;
    }

    public record Correction(String value, String seen) { }

    @GetMapping
    public List<ImportRecoveryService.CaseView> open(@CurrentUser String actor) {
        return recovery.open(actor);
    }

    @PostMapping("/{caseId}/resolve")
    public ImportRecoveryService.CaseView resolve(@CurrentUser String actor, @PathVariable String caseId, @RequestBody Correction correction) {
        return recovery.resolve(actor, caseId, correction.value(), correction.seen());
    }
}

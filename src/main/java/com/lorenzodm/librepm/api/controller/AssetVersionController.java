package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.AssetVault;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * The file vault of a project: versions of an attachment and the check of its bytes. {@link AssetVault} checks every
 * route: reading needs PROJECT_READ, a new version the permission where the file lives (TASK_WRITE for a task's file).
 */
@RestController
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}/assets/{assetId}")
public class AssetVersionController {

    private final AssetVault vault;

    public AssetVersionController(AssetVault vault) {
        this.vault = vault;
    }

    @GetMapping("/versions")
    public ResponseEntity<List<Map<String, Object>>> list(@CurrentUser String actor, @PathVariable String projectId,
                                                          @PathVariable String assetId) {
        return ResponseEntity.ok(vault.versions(actor, projectId, assetId));
    }

    @PostMapping(value = "/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> add(@CurrentUser String actor, @PathVariable String projectId,
                                                   @PathVariable String assetId, @RequestPart("file") MultipartFile file,
                                                   @RequestParam(value = "comment", required = false) String comment) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vault.addVersion(actor, projectId, assetId, file, comment));
    }

    @GetMapping("/versions/{number}/download")
    public ResponseEntity<Resource> download(@CurrentUser String actor, @PathVariable String projectId,
                                             @PathVariable String assetId, @PathVariable int number) {
        return AssetDownloads.toResponse(vault.earlierVersion(actor, projectId, assetId, number));
    }

    @GetMapping("/integrity")
    public ResponseEntity<Map<String, Object>> integrity(@CurrentUser String actor, @PathVariable String projectId,
                                                         @PathVariable String assetId) {
        return ResponseEntity.ok(vault.integrity(actor, projectId, assetId));
    }
}

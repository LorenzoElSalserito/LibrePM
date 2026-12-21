package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.core.entity.EvidencePack;
import com.lorenzodm.librepm.core.entity.EvidencePackItem;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.service.EvidencePackService;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}/evidence-packs")
public class EvidencePackController {

    private static final String EVIDENCE_READ = "EVIDENCE_READ";
    private static final String EVIDENCE_WRITE = "EVIDENCE_WRITE";

    private final EvidencePackService evidencePackService;
    private final ProjectAccess access;

    public EvidencePackController(EvidencePackService evidencePackService, ProjectAccess access) {
        this.evidencePackService = evidencePackService;
        this.access = access;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, EVIDENCE_READ);
        return ResponseEntity.ok(evidencePackService.listByProject(projectId).stream().map(this::toMap).toList());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@CurrentUser String actor, @PathVariable String projectId,
                                                      @RequestBody Map<String, String> body) {
        access.require(actor, projectId, EVIDENCE_WRITE);
        return ResponseEntity.ok(toMap(evidencePackService.create(projectId, body.get("name"), body.get("description"),
                body.get("packType"), actor)));
    }

    @PatchMapping("/{packId}/finalize")
    public ResponseEntity<Map<String, Object>> finalize(@CurrentUser String actor, @PathVariable String projectId,
                                                        @PathVariable String packId) {
        access.require(actor, projectId, EVIDENCE_WRITE);
        return ResponseEntity.ok(toMap(evidencePackService.finalize(projectId, packId)));
    }

    @GetMapping("/{packId}/items")
    public ResponseEntity<List<Map<String, Object>>> listItems(@CurrentUser String actor, @PathVariable String projectId,
                                                               @PathVariable String packId) {
        access.require(actor, projectId, EVIDENCE_READ);
        return ResponseEntity.ok(evidencePackService.listItems(projectId, packId).stream().map(this::itemToMap).toList());
    }

    @PostMapping("/{packId}/items")
    public ResponseEntity<Map<String, Object>> addItem(@CurrentUser String actor, @PathVariable String projectId,
                                                       @PathVariable String packId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, EVIDENCE_WRITE);
        String assetId = (String) body.get("assetId");
        String noteId = (String) body.get("noteId");
        if ((assetId == null) == (noteId == null)) throw new BadRequestException("Indica un allegato oppure una nota");
        int order = body.get("order") instanceof Number number ? number.intValue() : 0;
        EvidencePackItem item = assetId != null
                ? evidencePackService.addAssetItem(projectId, packId, assetId, order)
                : evidencePackService.addNoteItem(actor, projectId, packId, noteId, order);
        return ResponseEntity.ok(itemToMap(item));
    }

    @DeleteMapping("/{packId}/items/{itemId}")
    public ResponseEntity<Void> removeItem(@CurrentUser String actor, @PathVariable String projectId,
                                           @PathVariable String packId, @PathVariable String itemId) {
        access.require(actor, projectId, EVIDENCE_WRITE);
        evidencePackService.removeItem(projectId, packId, itemId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{packId}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String packId) {
        access.require(actor, projectId, EVIDENCE_WRITE);
        evidencePackService.delete(projectId, packId);
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> toMap(EvidencePack p) {
        return Map.of(
                "id", p.getId(),
                "name", p.getName(),
                "description", p.getDescription() != null ? p.getDescription() : "",
                "packType", p.getPackType() != null ? p.getPackType().name() : "",
                "status", p.getStatus().name(),
                "createdAt", p.getCreatedAt() != null ? p.getCreatedAt().toString() : "",
                "finalizedAt", p.getFinalizedAt() != null ? p.getFinalizedAt().toString() : ""
        );
    }

    private Map<String, Object> itemToMap(EvidencePackItem item) {
        return Map.of(
                "id", item.getId(),
                "assetId", item.getAsset() != null ? item.getAsset().getId() : "",
                "assetName", item.getAsset() != null ? item.getAsset().getFileName() : "",
                "noteId", item.getNote() != null ? item.getNote().getId() : "",
                "noteTitle", item.getNote() != null ? item.getNote().getTitle() : "",
                "itemOrder", item.getItemOrder()
        );
    }
}

package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.EvidencePack;
import com.lorenzodm.librepm.core.entity.EvidencePackItem;
import com.lorenzodm.librepm.core.entity.Note;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.service.EvidencePackService;
import com.lorenzodm.librepm.service.NoteVisibility;
import com.lorenzodm.librepm.service.ProjectAccess;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class EvidencePackServiceImpl implements EvidencePackService {

    private final EvidencePackRepository packRepository;
    private final EvidencePackItemRepository itemRepository;
    private final ProjectRepository projectRepository;
    private final AssetRepository assetRepository;
    private final NoteRepository noteRepository;
    private final NoteVisibility noteVisibility;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectAccess access;

    public EvidencePackServiceImpl(EvidencePackRepository packRepository,
                                   EvidencePackItemRepository itemRepository,
                                   ProjectRepository projectRepository,
                                   AssetRepository assetRepository,
                                   NoteRepository noteRepository,
                                   TaskRepository taskRepository,
                                   UserRepository userRepository,
                                   ProjectAccess access,
                                   NoteVisibility noteVisibility) {
        this.noteVisibility = noteVisibility;
        this.packRepository = packRepository;
        this.itemRepository = itemRepository;
        this.projectRepository = projectRepository;
        this.assetRepository = assetRepository;
        this.noteRepository = noteRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.access = access;
    }

    @Override
    public EvidencePack create(String projectId, String name, String description, String packType, String createdBy) {
        EvidencePack pack = new EvidencePack();
        pack.setName(name);
        pack.setDescription(description);
        pack.setProject(projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found")));
        if (packType != null) {
            try {
                pack.setPackType(EvidencePack.PackType.valueOf(packType));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid pack type: " + packType);
            }
        }
        if (createdBy != null) userRepository.findById(createdBy).ifPresent(pack::setCreatedBy);
        return packRepository.save(pack);
    }

    @Override
    public EvidencePack finalize(String projectId, String packId) {
        EvidencePack pack = draft(projectId, packId, "Can only finalize a DRAFT pack");
        pack.setStatus(EvidencePack.Status.FINALIZED);
        pack.setFinalizedAt(Instant.now());
        return packRepository.save(pack);
    }

    @Override
    public List<EvidencePack> listByProject(String projectId) {
        return packRepository.findByProjectId(projectId);
    }

    @Override
    public EvidencePackItem addAssetItem(String projectId, String packId, String assetId, int order) {
        EvidencePackItem item = newItem(projectId, packId, order);
        item.setAsset(assetRepository.findById(assetId).filter(a -> projectId.equals(a.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found in project")));
        return itemRepository.save(item);
    }

    @Override
    public EvidencePackItem addNoteItem(String actor, String projectId, String packId, String noteId, int order) {
        EvidencePackItem item = newItem(projectId, packId, order);
        item.setNote(noteRepository.findById(noteId).filter(n -> projectId.equals(projectOf(n)))
                .filter(n -> n.getDeletedAt() == null && noteVisibility.readable(n, actor))
                .orElseThrow(() -> new ResourceNotFoundException("Note not found in project")));
        return itemRepository.save(item);
    }

    @Override
    public List<EvidencePackItem> listItems(String projectId, String packId) {
        return itemRepository.findByPackIdOrderByItemOrderAsc(pack(projectId, packId).getId());
    }

    @Override
    public void removeItem(String projectId, String packId, String itemId) {
        EvidencePack pack = draft(projectId, packId, "Cannot modify a finalized pack");
        itemRepository.delete(access.owned(itemRepository.findById(itemId), i -> i.getPack().getId(), pack.getId(), "Evidence item"));
    }

    @Override
    public void delete(String projectId, String packId) {
        packRepository.delete(pack(projectId, packId));
    }

    private EvidencePack pack(String projectId, String packId) {
        return access.owned(packRepository.findById(packId), p -> p.getProject() == null ? null : p.getProject().getId(), projectId, "Evidence pack");
    }

    private EvidencePack draft(String projectId, String packId, String finalizedMessage) {
        EvidencePack pack = pack(projectId, packId);
        if (pack.getStatus() != EvidencePack.Status.DRAFT) throw new BadRequestException(finalizedMessage);
        return pack;
    }

    private EvidencePackItem newItem(String projectId, String packId, int order) {
        EvidencePackItem item = new EvidencePackItem();
        item.setPack(draft(projectId, packId, "Cannot modify a finalized pack"));
        item.setItemOrder(order);
        return item;
    }

    /** A note belongs to its project directly, or through its task. */
    private String projectOf(Note note) {
        if (note.getParentType() == Note.ParentType.PROJECT) return note.getParentId();
        return taskRepository.findById(note.getParentId()).map(t -> t.getProject().getId()).orElse(null);
    }
}

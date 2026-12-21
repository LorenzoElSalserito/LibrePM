package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.EvidencePack;
import com.lorenzodm.librepm.core.entity.EvidencePackItem;

import java.util.List;

/** Evidence packs of a project. Every pack, item, asset and note must belong to the given project. */
public interface EvidencePackService {

    EvidencePack create(String projectId, String name, String description, String packType, String createdBy);

    EvidencePack finalize(String projectId, String packId);

    List<EvidencePack> listByProject(String projectId);

    EvidencePackItem addAssetItem(String projectId, String packId, String assetId, int order);

    /** Only a note the actor reads goes into a pack. */
    EvidencePackItem addNoteItem(String actor, String projectId, String packId, String noteId, int order);

    List<EvidencePackItem> listItems(String projectId, String packId);

    void removeItem(String projectId, String packId, String itemId);

    void delete(String projectId, String packId);
}

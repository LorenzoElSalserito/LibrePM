package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.CreateTagRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateTagRequest;
import com.lorenzodm.librepm.core.entity.Tag;

import java.util.List;

/**
 * @author Lorenzo DM
 * @since 0.2.0
 */
public interface TagService {

    Tag create(String userId, CreateTagRequest request);

    /**
     * Gets a tag by ID, checking ownership.
     */
    Tag getOwned(String userId, String tagId);

    List<Tag> listOwned(String userId);

    Tag update(String userId, String tagId, UpdateTagRequest request);

    void delete(String userId, String tagId);

    List<Tag> search(String userId, String searchTerm);

    List<Tag> findMostUsed(String userId, int limit);

    List<Tag> findUnused(String userId);

    long countTasksByTag(String tagId);
}

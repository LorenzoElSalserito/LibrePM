package com.lorenzodm.librepm.api.mapper;

import com.lorenzodm.librepm.api.dto.response.TagResponse;
import com.lorenzodm.librepm.core.entity.Tag;
import org.springframework.stereotype.Component;

/**
 * @author Lorenzo DM
 * @since 0.2.0
 */
@Component
public class TagMapper {

    public TagResponse toResponse(Tag tag) {
        if (tag == null) return null;

        return new TagResponse(
                tag.getId(),
                tag.getName(),
                tag.getColor(),
                tag.getCreatedAt(),
                tag.getOwner().getId(),
                tag.getTasks() != null ? tag.getTasks().size() : 0
        );
    }

    /**
     * Lightweight version that skips the task count (for performance)
     */
    public TagResponse toResponseLight(Tag tag) {
        if (tag == null) return null;

        return new TagResponse(
                tag.getId(),
                tag.getName(),
                tag.getColor(),
                tag.getCreatedAt(),
                tag.getOwner().getId(),
                null // Task count is not loaded, for performance
        );
    }
}

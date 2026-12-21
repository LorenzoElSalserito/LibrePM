package com.lorenzodm.librepm.api.mapper;

import com.lorenzodm.librepm.api.dto.response.FocusSessionResponse;
import com.lorenzodm.librepm.core.entity.FocusSession;
import org.springframework.stereotype.Component;

@Component
public class FocusSessionMapper {

    public FocusSessionResponse toResponse(FocusSession fs) {
        return new FocusSessionResponse(
                fs.getId(),
                fs.getTask() != null ? fs.getTask().getId() : null,
                fs.getTask() != null ? fs.getTask().getTitle() : null,
                fs.getTask() != null && fs.getTask().getProject() != null ? fs.getTask().getProject().getId() : null,
                fs.getUser() != null ? fs.getUser().getId() : null,
                fs.getStartedAt());
    }
}

package com.lorenzodm.librepm.api.mapper;

import com.lorenzodm.librepm.api.dto.response.ProjectResponse;
import com.lorenzodm.librepm.core.entity.Project;
import org.hibernate.Hibernate;
import com.lorenzodm.librepm.core.reference.ReferenceNumberListener;
import org.springframework.stereotype.Component;

/**
 * Project -> ProjectResponse. The task count is read only when the collection is already loaded,
 * so mapping never triggers lazy loading of the tasks.
 */
@Component
public class ProjectMapper {

    public ProjectResponse toResponse(Project p) {
        return toResponse(p, true);
    }

    public ProjectResponse toResponse(Project p, boolean readable) {
        int tasksCount = p.getTasks() != null && Hibernate.isInitialized(p.getTasks()) ? p.getTasks().size() : 0;
        return new ProjectResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getColor(),
                p.getIcon(),
                p.isArchived(),
                p.isFavorite(),
                p.getCreatedAt(),
                p.getUpdatedAt(),
                p.getLastSyncedAt(),
                p.getSyncStatus() != null ? p.getSyncStatus().name() : null,
                p.getOwner() != null ? p.getOwner().getId() : null,
                tasksCount,
                p.getVisibility().name(),
                p.getHealth().name(),
                p.getOverdueCount(),
                p.getTeam() != null ? p.getTeam().getId() : null,
                p.isTimeTrackingEnabled(),
                p.isPlanningEnabled(),
                p.isFinanceEnabled(),
                p.isGrantsEnabled(),
                p.getParent() != null ? p.getParent().getId() : null,
                p.getStatus() != null ? p.getStatus().name() : null,
                p.getLifecycleStage() != null ? p.getLifecycleStage().name() : null,
                ReferenceNumberListener.projectCode(p.getReferenceYear(), p.getReferenceNumber()),
                com.lorenzodm.librepm.service.WorkflowService.enabledTypes(p),
                readable
        );
    }
}

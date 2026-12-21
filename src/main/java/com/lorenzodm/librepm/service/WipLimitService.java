package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.ProjectWipLimit;
import com.lorenzodm.librepm.repository.ProjectWipLimitRepository;
import com.lorenzodm.librepm.repository.TaskStatusRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.TreeMap;

/** Work-in-progress limits of a project's board, one per status. Advisory: tasks are never refused for them. */
@Service
@Transactional
public class WipLimitService {

    private static final int MAX_LIMIT = 999;

    private final ProjectWipLimitRepository limits;
    private final TaskStatusRepository statuses;
    private final ProjectAccess access;

    public WipLimitService(ProjectWipLimitRepository limits, TaskStatusRepository statuses, ProjectAccess access) {
        this.limits = limits;
        this.statuses = statuses;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public Map<String, Integer> get(String userId, String projectId) {
        access.require(userId, projectId, "PROJECT_READ");
        Map<String, Integer> result = new TreeMap<>();
        for (ProjectWipLimit limit : limits.findByProjectId(projectId)) result.put(limit.getStatusId(), limit.getWipLimit());
        return result;
    }

    /** Replaces every limit of the project; a status left out, or given no limit, has none. */
    public Map<String, Integer> replace(String userId, String projectId, Map<String, Integer> wanted) {
        access.require(userId, projectId, "TASK_WRITE");
        Map<String, Integer> clean = new TreeMap<>();
        if (wanted != null) {
            for (Map.Entry<String, Integer> entry : wanted.entrySet()) {
                Integer value = entry.getValue();
                if (value == null || value == 0) continue;
                if (value < 0 || value > MAX_LIMIT || !statuses.existsById(entry.getKey())) {
                    throw new BadRequestException("Limite WIP non valido");
                }
                clean.put(entry.getKey(), value);
            }
        }
        limits.deleteAll(limits.findByProjectId(projectId));
        limits.flush();
        clean.forEach((statusId, value) -> limits.save(new ProjectWipLimit(projectId, statusId, value)));
        return clean;
    }
}

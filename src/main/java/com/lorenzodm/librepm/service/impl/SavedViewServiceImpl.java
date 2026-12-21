package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.SavedView;
import com.lorenzodm.librepm.service.report.ReportViews;
import com.lorenzodm.librepm.repository.SavedViewRepository;
import com.lorenzodm.librepm.service.PermissionChecker;
import com.lorenzodm.librepm.service.SavedViewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of {@link SavedViewService} (PRD-01-FR-007, PRD-10-FR-003).
 *
 * @author Lorenzo DM
 * @since 0.10.0
 */
@Service
@Transactional
public class SavedViewServiceImpl implements SavedViewService {

    private static final Logger log = LoggerFactory.getLogger(SavedViewServiceImpl.class);

    /** Filters, sort, grouping and columns are small JSON documents; anything larger is not a view. */
    private static final int MAX_JSON = 8_000;

    private final SavedViewRepository savedViewRepository;
    private final PermissionChecker permissions;

    public SavedViewServiceImpl(SavedViewRepository savedViewRepository, PermissionChecker permissions) {
        this.savedViewRepository = savedViewRepository;
        this.permissions = permissions;
    }

    /**
     * Only the fields a client may choose are copied into a new view: an id in the request must never reach save(),
     * where it would overwrite someone else's view. A view of a project needs read access to that project.
     */
    @Override
    public SavedView create(String userId, SavedView request) {
        if (request.getViewType() == null) throw new BadRequestException("viewType obbligatorio");
        if (request.getProjectId() != null) permissions.requirePermission(userId, request.getProjectId(), "PROJECT_READ");
        SavedView view = new SavedView();
        view.setUserId(userId);
        view.setProjectId(request.getProjectId());
        view.setViewType(request.getViewType());
        view.setName(validName(request.getName()));
        view.setDescription(request.getDescription());
        view.setFiltersJson(request.getViewType() == SavedView.ViewType.REPORT
                ? ReportViews.validate(request.getFiltersJson(), request.getProjectId()) : validJson(request.getFiltersJson()));
        view.setSortJson(validJson(request.getSortJson()));
        view.setGroupingJson(validJson(request.getGroupingJson()));
        view.setColumnsJson(validJson(request.getColumnsJson()));
        view.setDefault(request.isDefault());
        view.setShared(request.isShared());

        // If setting as default, clear other defaults for same user/project/viewType
        if (view.isDefault()) {
            clearDefaults(userId, view.getProjectId(), view.getViewType());
        }

        SavedView saved = savedViewRepository.save(view);
        log.info("Saved view created: {} ({})", saved.getName(), saved.getId());
        return saved;
    }

    @Override
    public SavedView update(String userId, String viewId, SavedView updates) {
        SavedView existing = savedViewRepository.findById(viewId)
                .orElseThrow(() -> new ResourceNotFoundException("View non trovata: " + viewId));

        if (!existing.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("View non trovata: " + viewId);
        }

        if (updates.getName() != null) existing.setName(validName(updates.getName()));
        if (updates.getDescription() != null) existing.setDescription(updates.getDescription());
        if (updates.getFiltersJson() != null) {
            existing.setFiltersJson(existing.getViewType() == SavedView.ViewType.REPORT
                    ? ReportViews.validate(updates.getFiltersJson(), existing.getProjectId()) : validJson(updates.getFiltersJson()));
        }
        if (updates.getSortJson() != null) existing.setSortJson(validJson(updates.getSortJson()));
        if (updates.getGroupingJson() != null) existing.setGroupingJson(validJson(updates.getGroupingJson()));
        if (updates.getColumnsJson() != null) existing.setColumnsJson(validJson(updates.getColumnsJson()));

        if (updates.isDefault() && !existing.isDefault()) {
            clearDefaults(userId, existing.getProjectId(), existing.getViewType());
        }
        existing.setDefault(updates.isDefault());
        existing.setShared(updates.isShared());

        return savedViewRepository.save(existing);
    }

    @Override
    public void delete(String userId, String viewId) {
        SavedView view = savedViewRepository.findById(viewId)
                .orElseThrow(() -> new ResourceNotFoundException("View non trovata: " + viewId));

        if (!view.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("View non trovata: " + viewId);
        }

        savedViewRepository.delete(view);
        log.info("Saved view deleted: {}", viewId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavedView> listByProject(String userId, String projectId) {
        // Views shared in a project are visible only to people who can read it.
        permissions.requirePermission(userId, projectId, "PROJECT_READ");
        List<SavedView> own = savedViewRepository.findByUserIdAndProjectId(userId, projectId);
        List<SavedView> shared = savedViewRepository.findByProjectIdAndIsSharedTrue(projectId);

        // Merge: own views + shared views from others (avoid duplicates)
        shared.stream()
                .filter(sv -> !sv.getUserId().equals(userId))
                .filter(sv -> own.stream().noneMatch(o -> o.getId().equals(sv.getId())))
                .forEach(own::add);

        return own;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavedView> listGlobal(String userId) {
        return savedViewRepository.findByUserIdAndProjectIdIsNull(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavedView> listAll(String userId) {
        return savedViewRepository.findByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public SavedView getDefault(String userId, String projectId, SavedView.ViewType viewType) {
        return savedViewRepository.findByUserIdAndProjectIdAndViewTypeAndIsDefaultTrue(userId, projectId, viewType)
                .orElse(null);
    }

    private static String validName(String name) {
        String trimmed = name == null ? "" : name.strip();
        if (trimmed.isEmpty() || trimmed.length() > 128) throw new BadRequestException("Nome della vista obbligatorio, al massimo 128 caratteri");
        return trimmed;
    }

    private static String validJson(String json) {
        if (json != null && json.length() > MAX_JSON) throw new BadRequestException("Definizione della vista troppo lunga");
        return json;
    }

    private void clearDefaults(String userId, String projectId, SavedView.ViewType viewType) {
        List<SavedView> defaults;
        if (projectId != null) {
            defaults = savedViewRepository.findByUserIdAndProjectId(userId, projectId).stream()
                    .filter(sv -> sv.getViewType() == viewType && sv.isDefault())
                    .toList();
        } else {
            defaults = savedViewRepository.findByUserIdAndProjectIdIsNull(userId).stream()
                    .filter(sv -> sv.getViewType() == viewType && sv.isDefault())
                    .toList();
        }
        defaults.forEach(sv -> {
            sv.setDefault(false);
            savedViewRepository.save(sv);
        });
    }
}

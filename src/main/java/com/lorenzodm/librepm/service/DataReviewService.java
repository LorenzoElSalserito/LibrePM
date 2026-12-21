package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.DataReviewItem;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.repository.DataReviewItemRepository;
import com.lorenzodm.librepm.repository.DonorRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.SponsorRepository;
import com.lorenzodm.librepm.repository.SuiteLinkRepository;
import com.lorenzodm.librepm.service.suite.SuiteAdoption;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The "Complete the data" queue: cases an upgrade could not settle alone. Each case belongs to a
 * project; people see the cases of the projects they can read and settle those they can change.
 */
@Service
public class DataReviewService {

    public static final String PROJECT_ASSIGNED_BY_DEFAULT = "PROJECT_ASSIGNED_BY_DEFAULT";

    /**
     * Shared suite verbs (data review contract). Each kind allows only some of them:
     * CONFIRM keeps the data where it is, knowingly; REASSIGN moves it to the chosen project; LINK links a reference
     * of the other app to a project or a person, REFERENCE keeps it as a reference only.
     */
    public enum Action { CONFIRM, REASSIGN, ASSIGN, COMPLETE, DISTINCT, MERGE, LINK, REFERENCE }

    private static final Map<String, List<Action>> ACTIONS = Map.of(
            PROJECT_ASSIGNED_BY_DEFAULT, List.of(Action.CONFIRM, Action.REASSIGN),
            SuiteAdoption.KIND, List.of(Action.LINK, Action.REFERENCE));

    static List<Action> actionsFor(String kind) {
        return ACTIONS.getOrDefault(kind, List.of(Action.CONFIRM));
    }

    private final DataReviewItemRepository items;
    private final ProjectRepository projects;
    private final SponsorRepository sponsors;
    private final DonorRepository donors;
    private final PermissionChecker permissions;
    private final ProjectAccess access;
    private final SuiteAdoption adoption;
    private final SuiteLinkRepository links;
    private final ObjectMapper json;

    public DataReviewService(DataReviewItemRepository items, ProjectRepository projects, SponsorRepository sponsors,
                             DonorRepository donors, PermissionChecker permissions, ProjectAccess access,
                             SuiteAdoption adoption, SuiteLinkRepository links, ObjectMapper json) {
        this.items = items;
        this.projects = projects;
        this.sponsors = sponsors;
        this.donors = donors;
        this.permissions = permissions;
        this.access = access;
        this.adoption = adoption;
        this.links = links;
        this.json = json;
    }

    /** Sponsors and donors follow the stakeholder permissions; other cases the project ones. */
    private static String readPermission(DataReviewItem item) {
        return isStakeholder(item) ? "STAKEHOLDER_READ" : "PROJECT_READ";
    }

    private static String writePermission(DataReviewItem item) {
        return isStakeholder(item) ? "STAKEHOLDER_WRITE" : "PROJECT_WRITE";
    }

    private static boolean isStakeholder(DataReviewItem item) {
        return "sponsor".equals(item.getEntityType()) || "donor".equals(item.getEntityType());
    }

    /** A case of a profile (suite adoption) is of that profile only; the others follow their project. */
    private boolean canRead(String actor, DataReviewItem item) {
        if (item.getOwnerUserId() != null) return item.getOwnerUserId().equals(actor);
        return item.getProjectId() != null && permissions.hasPermission(actor, item.getProjectId(), readPermission(item));
    }

    private Map<String, String> memberProjects(String actor) {
        return projects.findAllByMemberId(actor).stream().collect(Collectors.toMap(Project::getId, Project::getName));
    }

    private List<DataReviewItem> visible(String actor, String status, Map<String, String> memberProjects) {
        List<DataReviewItem> out = new ArrayList<>();
        if (!memberProjects.isEmpty()) {
            items.findByProjectIdInAndStatusOrderByCreatedAtAscIdAsc(memberProjects.keySet(), status).stream()
                    .filter(item -> item.getOwnerUserId() == null && canRead(actor, item)).forEach(out::add);
        }
        out.addAll(items.findByOwnerUserIdAndStatusOrderByCreatedAtAscIdAsc(actor, status));
        return out;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String actor, String status) {
        String wanted = status == null || status.isBlank() ? DataReviewItem.OPEN : status.trim().toUpperCase();
        if (!wanted.equals(DataReviewItem.OPEN) && !wanted.equals(DataReviewItem.RESOLVED)) {
            throw new BadRequestException("status must be OPEN or RESOLVED");
        }
        Map<String, String> names = memberProjects(actor);
        return visible(actor, wanted, names).stream().map(item -> view(item, names, actor)).toList();
    }

    @Transactional(readOnly = true)
    public long countOpen(String actor) {
        return visible(actor, DataReviewItem.OPEN, memberProjects(actor)).size();
    }

    @Transactional
    public Map<String, Object> resolve(String actor, String id, Action action, String targetProjectId, String targetId) {
        DataReviewItem item = items.findById(id)
                .filter(i -> canRead(actor, i))
                .orElseThrow(() -> new ResourceNotFoundException("Review case not found"));
        if (item.getOwnerUserId() == null) access.require(actor, item.getProjectId(), writePermission(item));
        if (!DataReviewItem.OPEN.equals(item.getStatus())) throw new ConflictException("This case is already resolved");
        if (!actionsFor(item.getKind()).contains(action)) {
            throw new BadRequestException("Action " + action + " is not allowed for this case");
        }
        String resolution;
        if (action == Action.REASSIGN) {
            if (targetProjectId == null || targetProjectId.isBlank()) throw new BadRequestException("projectId is required");
            access.require(actor, targetProjectId, writePermission(item));
            move(item, targetProjectId);
            resolution = describe(action, targetProjectId);
        } else if (action == Action.LINK) {
            SuiteAdoption.Target target = target(item);
            adoption.link(actor, item.getEntityId(), target, targetId);
            resolution = write(Map.of("action", action.name(), "target", target.name(), "targetId", targetId));
        } else {
            resolution = describe(action, item.getProjectId());
        }
        item.setStatus(DataReviewItem.RESOLVED);
        item.setResolution(resolution);
        item.setResolvedBy(actor);
        item.setResolvedAt(Instant.now());
        return view(items.save(item), memberProjects(actor), actor);
    }

    private void move(DataReviewItem item, String targetProjectId) {
        switch (item.getEntityType()) {
            case "sponsor" -> {
                var sponsor = sponsors.findById(item.getEntityId())
                        .orElseThrow(() -> new ResourceNotFoundException("Sponsor not found"));
                sponsor.setProjectId(targetProjectId);
                sponsors.save(sponsor);
            }
            case "donor" -> {
                var donor = donors.findById(item.getEntityId())
                        .orElseThrow(() -> new ResourceNotFoundException("Donor not found"));
                donor.setProjectId(targetProjectId);
                donors.save(donor);
            }
            default -> throw new BadRequestException("This case cannot be reassigned");
        }
        item.setProjectId(targetProjectId);
    }

    private String describe(Action action, String projectId) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("action", action.name());
        if (projectId != null) value.put("projectId", projectId);
        return write(value);
    }

    private String write(Map<String, Object> value) {
        try {
            return json.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, Object> view(DataReviewItem item, Map<String, String> projectNames, String actor) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", item.getId());
        view.put("kind", item.getKind());
        view.put("entityType", item.getEntityType());
        view.put("entityId", item.getEntityId());
        view.put("label", item.getDetails());
        view.put("projectId", item.getProjectId());
        view.put("projectName", projectNames.get(item.getProjectId()));
        view.put("columnName", item.getColumnName());
        view.put("oldValue", item.getOldValue());
        view.put("suggestion", parse(item.getSuggestionJson()));
        view.put("status", item.getStatus());
        view.put("resolution", parse(item.getResolution()));
        view.put("resolvedBy", item.getResolvedBy());
        view.put("resolvedAt", item.getResolvedAt());
        view.put("createdAt", item.getCreatedAt());
        view.put("migrationVersion", item.getMigrationVersion());
        view.put("actions", actionsFor(item.getKind()));
        view.put("fallbackActions", List.of());
        view.put("canResolve", DataReviewItem.OPEN.equals(item.getStatus()) && (item.getOwnerUserId() != null
                || permissions.hasPermission(actor, item.getProjectId(), writePermission(item))));
        if (SuiteAdoption.KIND.equals(item.getKind())) suiteView(view, item, actor);
        return view;
    }

    private SuiteAdoption.Target target(DataReviewItem item) {
        Object target = parse(item.getSuggestionJson()) instanceof Map<?, ?> suggestion ? suggestion.get("target") : null;
        try {
            return SuiteAdoption.Target.valueOf(String.valueOf(target));
        } catch (IllegalArgumentException e) {
            return SuiteAdoption.Target.REFERENCE;
        }
    }

    /** The reference of the other app, what it may become and, while open, the projects or people to choose from. */
    private void suiteView(Map<String, Object> view, DataReviewItem item, String actor) {
        links.findById(item.getEntityId()).ifPresent(link -> {
            Map<String, Object> ref = new LinkedHashMap<>();
            ref.put("app", link.getApp());
            ref.put("type", link.getRefType());
            ref.put("code", link.getCode());
            ref.put("label", link.getLabel());
            ref.put("state", link.getState());
            view.put("suiteLink", ref);
        });
        SuiteAdoption.Target target = target(item);
        view.put("target", target.name());
        List<SuiteAdoption.Choice> choices = adoption.choices(actor, target);
        String chosen = parse(item.getResolution()) instanceof Map<?, ?> done && done.get("targetId") != null ? String.valueOf(done.get("targetId")) : item.getRelatedId();
        view.put("relatedId", item.getRelatedId());
        view.put("targetName", choices.stream().filter(c -> c.id().equals(chosen)).map(SuiteAdoption.Choice::name).findFirst().orElse(null));
        if (DataReviewItem.OPEN.equals(item.getStatus())) view.put("choices", choices);
    }

    private Object parse(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return json.readValue(text, Map.class);
        } catch (Exception e) {
            return null;
        }
    }
}

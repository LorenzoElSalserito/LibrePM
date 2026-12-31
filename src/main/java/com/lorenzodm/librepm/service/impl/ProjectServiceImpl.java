package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.service.FinanceCostService;
import com.lorenzodm.librepm.service.events.ActivityEvent;
import com.lorenzodm.librepm.service.plugin.Plugins;
import org.springframework.context.ApplicationEventPublisher;
import com.lorenzodm.librepm.service.GrantStakeholderCleanup;
import com.lorenzodm.librepm.service.ChangeControlCleanup;
import com.lorenzodm.librepm.service.KnowledgeCleanup;
import com.lorenzodm.librepm.repository.ImportRecoveryCaseRepository;
import com.lorenzodm.librepm.service.CodeRepositoryService;
import com.lorenzodm.librepm.service.WatcherService;
import com.lorenzodm.librepm.service.NotificationService;
import com.lorenzodm.librepm.service.MeetingCleanup;
import com.lorenzodm.librepm.service.WorkflowService;

import com.lorenzodm.librepm.api.dto.request.CreateProjectRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateProjectRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.api.exception.OwnershipViolationException;
import com.lorenzodm.librepm.core.entity.Project;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.core.entity.Role;
import com.lorenzodm.librepm.core.entity.Team;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.ProgrammeMembershipRepository;
import com.lorenzodm.librepm.repository.ProgrammeMilestoneRepository;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.repository.ProjectVersionRepository;
import com.lorenzodm.librepm.repository.ProjectWipLimitRepository;
import com.lorenzodm.librepm.repository.RoleRepository;
import com.lorenzodm.librepm.repository.SprintRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.repository.TimeEntryRepository;
import com.lorenzodm.librepm.repository.TeamRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.service.ProjectService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TeamRepository teamRepository;
    private final TaskRepository taskRepository;

    private final RoleRepository roleRepository;
    private final SprintRepository sprintRepository;
    private final ProjectWipLimitRepository wipLimitRepository;
    private final ProjectVersionRepository versionRepository;
    private final TimeEntryRepository timeEntryRepository;
    private final ProgrammeMembershipRepository programmeMemberships;
    private final ProgrammeMilestoneRepository programmeMilestones;
    private final FinanceCostService finance;
    private final GrantStakeholderCleanup grants;
    private final MeetingCleanup meetings;
    private final ChangeControlCleanup changeControl;
    private final KnowledgeCleanup knowledge;
    private final WatcherService watchers;
    private final CodeRepositoryService code;
    private final NotificationService notifications;
    private final ImportRecoveryCaseRepository recoveryCases;
    private final ApplicationEventPublisher events;
    private final Plugins plugins;

    public ProjectServiceImpl(ProjectRepository projectRepository, UserRepository userRepository, ProjectMemberRepository projectMemberRepository, TeamRepository teamRepository, TaskRepository taskRepository, RoleRepository roleRepository,
                              SprintRepository sprintRepository, ProjectWipLimitRepository wipLimitRepository,
                              ProjectVersionRepository versionRepository, TimeEntryRepository timeEntryRepository,
                              ProgrammeMembershipRepository programmeMemberships, ProgrammeMilestoneRepository programmeMilestones,
                              FinanceCostService finance, GrantStakeholderCleanup grants, MeetingCleanup meetings,
                              ChangeControlCleanup changeControl, KnowledgeCleanup knowledge,
                              WatcherService watchers, NotificationService notifications, CodeRepositoryService code,
                              ImportRecoveryCaseRepository recoveryCases, ApplicationEventPublisher events, Plugins plugins) {
        this.plugins = plugins;
        this.recoveryCases = recoveryCases;
        this.events = events;
        this.watchers = watchers;
        this.code = code;
        this.notifications = notifications;
        this.knowledge = knowledge;
        this.grants = grants;
        this.meetings = meetings;
        this.changeControl = changeControl;
        this.versionRepository = versionRepository;
        this.timeEntryRepository = timeEntryRepository;
        this.programmeMemberships = programmeMemberships;
        this.programmeMilestones = programmeMilestones;
        this.finance = finance;
        this.roleRepository = roleRepository;
        this.sprintRepository = sprintRepository;
        this.wipLimitRepository = wipLimitRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.teamRepository = teamRepository;
        this.taskRepository = taskRepository;
    }

    @Override
    public Project create(String userId, CreateProjectRequest req) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User non trovato: " + userId));

        Project p = new Project();
        p.setName(req.name());
        p.setDescription(req.description());
        if (req.color() != null) p.setColor(req.color());
        if (req.icon() != null) p.setIcon(req.icon());
        if (req.favorite() != null) p.setFavorite(req.favorite());
        p.setOwner(owner);
        p.setParent(resolveParent(userId, null, req.parentProjectId()));
        if (!isBlank(req.status())) p.setStatus(parse(Project.Status.class, req.status(), "status"));
        if (!isBlank(req.lifecycleStage())) p.setLifecycleStage(parse(Project.LifecycleStage.class, req.lifecycleStage(), "lifecycle stage"));

        // Gestione Visibility e Team
        if (req.visibility() != null) {
            try {
                p.setVisibility(Project.Visibility.valueOf(req.visibility()));
            } catch (IllegalArgumentException e) {
                // Default to PERSONAL if invalid
                p.setVisibility(Project.Visibility.PERSONAL);
            }
        }

        if (req.teamId() != null && !req.teamId().isBlank()) {
            Team team = teamRepository.findById(req.teamId())
                    .orElseThrow(() -> new ResourceNotFoundException("Team non trovato: " + req.teamId()));
            p.setTeam(team);
            // A project with a team should have a consistent visibility (e.g. TEAM)
            if (p.getVisibility() == Project.Visibility.PERSONAL) {
                p.setVisibility(Project.Visibility.TEAM);
            }
        }

        p = projectRepository.save(p);

        // The owner is added as an OWNER member
        ProjectMember member = new ProjectMember(p, owner, ProjectMember.Role.OWNER);
        projectMemberRepository.save(member);
        events.publishEvent(new ActivityEvent(ActivityEvent.PROJECT_CREATED, p.getId(), p.getId()));

        return p;
    }

    // Reads never write: health is computed for the response only (a write inside a read collided with
    // concurrent writes on SQLite, and bumped the project version on every read).
    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Project getOwned(String userId, String projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Project not found: " + projectId);
        }
        // The user must be a project member, not just the owner
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro di questo progetto"));

        calculateProjectHealth(member.getProject());

        return member.getProject();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<Project> listOwned(String userId, Boolean archived, Boolean favorite, String search) {
        List<Project> projects;
        
        if (archived != null) {
            projects = archived ? projectRepository.findAllArchivedByMemberId(userId) : projectRepository.findAllActiveByMemberId(userId);
        } else {
            projects = projectRepository.findAllByMemberId(userId);
        }

        // Filter out inbox projects (internal implementation detail)
        projects = projects.stream()
                .filter(p -> !p.getName().startsWith("__INBOX__"))
                .collect(Collectors.toList());

        // Filtri in-memory (o ottimizzare query repository)
        if (favorite != null && favorite) {
            projects = projects.stream().filter(Project::isFavorite).collect(Collectors.toList());
        }
        
        if (search != null && !search.isBlank()) {
            String searchLower = search.toLowerCase();
            projects = projects.stream()
                    .filter(p -> p.getName().toLowerCase().contains(searchLower))
                    .collect(Collectors.toList());
        }
        
        projects.forEach(this::calculateProjectHealth);

        return projects;
    }

    @Override
    public Project update(String userId, String projectId, UpdateProjectRequest req) {
        Project p = getOwned(userId, projectId);
        
        // Only OWNER or EDITOR can edit
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro"));
        
        if (member.getRole() == ProjectMember.Role.VIEWER) {
            throw new OwnershipViolationException("Permessi insufficienti per modificare il progetto");
        }

        // Parse first: an unknown value is rejected before the entity is touched.
        String enabledTypes = req.enabledTaskTypes() != null ? WorkflowService.storedTypes(req.enabledTaskTypes()) : null;
        Project.Status status = isBlank(req.status()) ? null : parse(Project.Status.class, req.status(), "status");
        Project.LifecycleStage stage = isBlank(req.lifecycleStage()) ? null
                : parse(Project.LifecycleStage.class, req.lifecycleStage(), "lifecycle stage");

        if (req.name() != null) p.setName(req.name());
        if (req.description() != null) p.setDescription(req.description());
        if (req.color() != null) p.setColor(req.color());
        if (req.icon() != null) p.setIcon(req.icon());
        if (req.archived() != null) p.setArchived(req.archived());
        if (req.favorite() != null) p.setFavorite(req.favorite());
        if (req.timeTrackingEnabled() != null) p.setTimeTrackingEnabled(req.timeTrackingEnabled());
        if (req.planningEnabled() != null) p.setPlanningEnabled(req.planningEnabled());
        if (req.financeEnabled() != null) p.setFinanceEnabled(req.financeEnabled());
        if (req.grantsEnabled() != null) p.setGrantsEnabled(req.grantsEnabled());
        if (req.parentProjectId() != null && isMove(p, req.parentProjectId())) {
            p.setParent(resolveParent(userId, p, req.parentProjectId()));
        }
        if (req.status() != null) p.setStatus(status);
        if (req.lifecycleStage() != null) p.setLifecycleStage(stage);
        if (req.enabledTaskTypes() != null) p.setEnabledTaskTypes(enabledTypes);

        return projectRepository.save(p);
    }

    @Override
    public Project setArchived(String userId, String projectId, boolean archived) {
        Project p = getOwned(userId, projectId);
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro"));
        if (member.getRole() == ProjectMember.Role.VIEWER) {
            throw new OwnershipViolationException("Permessi insufficienti per archiviare il progetto");
        }
        p.setArchived(archived);
        return projectRepository.save(p);
    }

    @Override
    public void delete(String userId, String projectId) {
        Project p = getOwned(userId, projectId);
        
        // Only OWNER can delete
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro"));
        
        if (member.getRole() != ProjectMember.Role.OWNER) {
            throw new OwnershipViolationException("Solo l'owner può eliminare il progetto");
        }

        // Subprojects survive their parent and move to the top level.
        projectRepository.findByParent_Id(p.getId()).forEach(child -> child.setParent(null));
        // Iterations, WIP limits and versions have no foreign key on MariaDB: removed here, not left behind.
        sprintRepository.deleteAll(sprintRepository.findByProjectIdOrderByCreatedAtAsc(projectId));
        wipLimitRepository.deleteAll(wipLimitRepository.findByProjectId(projectId));
        versionRepository.deleteAll(versionRepository.findByProjectIdOrderByCreatedAtAsc(projectId));
        // Time entries (SQLite runs without foreign keys), meetings, change control, wiki and documents, grants and stakeholders, and finance
        // (MariaDB keys without cascade) go too; obligations point at budget lines, so grants go first.
        timeEntryRepository.deleteByProjectId(projectId);
        programmeMemberships.deleteByProjectId(projectId);
        programmeMilestones.findByLinkedProjectId(projectId).forEach(milestone -> milestone.setLinkedProjectId(null));
        meetings.deleteProjectRecords(projectId);
        changeControl.deleteProjectRecords(projectId);
        knowledge.deleteProjectRecords(projectId);
        watchers.projectRemoved(projectId);
        code.projectRemoved(projectId);
        plugins.projectRemoved(projectId);
        recoveryCases.deleteByProjectId(projectId);
        notifications.projectRemoved(projectId);
        grants.deleteProjectRecords(projectId);
        finance.deleteProjectFinance(projectId);
        projectRepository.delete(p);
    }

    @Override
    public ProjectMember addMember(String requesterId, String projectId, String userId, ProjectMember.Role role) {
        Project p = getOwned(requesterId, projectId);
        
        // Only OWNER can add members
        ProjectMember requester = projectMemberRepository.findByProjectIdAndUserId(projectId, requesterId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro"));
        
        if (requester.getRole() != ProjectMember.Role.OWNER) {
            throw new OwnershipViolationException("Solo l'owner può aggiungere membri");
        }

        if (role == ProjectMember.Role.OWNER) throw new BadRequestException("A project has one owner");
        User userToAdd = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utente da aggiungere non trovato"));

        if (projectMemberRepository.findByProjectIdAndUserId(projectId, userId).isPresent()) {
            throw new ConflictException("Utente già membro del progetto");
        }

        ProjectMember newMember = new ProjectMember(p, userToAdd, role);
        return projectMemberRepository.save(newMember);
    }

    @Override
    public ProjectMember updateMemberRole(String requesterId, String projectId, String memberId, String role, String systemRoleId) {
        // Only OWNER or ADMIN can change roles
        ProjectMember requester = projectMemberRepository.findByProjectIdAndUserId(projectId, requesterId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro"));
        if (requester.getRole() != ProjectMember.Role.OWNER && requester.getRole() != ProjectMember.Role.ADMIN) {
            throw new OwnershipViolationException("Permessi insufficienti per modificare i ruoli");
        }

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Membro non trovato"));

        // Cannot change OWNER role
        if (member.getRole() == ProjectMember.Role.OWNER) {
            throw new ConflictException("Non è possibile modificare il ruolo dell'owner");
        }

        if (role != null) {
            ProjectMember.Role newRole = ProjectMember.Role.valueOf(role);
            if (newRole == ProjectMember.Role.OWNER) throw new BadRequestException("A project has one owner");
            member.setRole(newRole);
        }
        // null clears the catalog role; otherwise it must be a role of the registry. A custom role can be changed by
        // its author, so in a project only the author may give it: nobody else's role can grow inside your project.
        if (systemRoleId != null) {
            Role catalogRole = roleRepository.findById(systemRoleId).filter(Role::isAssignable)
                    .orElseThrow(() -> new BadRequestException("Unknown role: " + systemRoleId));
            if (!catalogRole.isSystem() && catalogRole.getCreatedBy() != null && !catalogRole.getCreatedBy().equals(requesterId)) {
                throw new ForbiddenException("Only the author of a custom role can give it");
            }
        }
        member.setSystemRoleId(systemRoleId);

        return projectMemberRepository.save(member);
    }

    @Override
    public void removeMember(String requesterId, String projectId, String userId) {
        // Only OWNER can remove members
        ProjectMember requester = projectMemberRepository.findByProjectIdAndUserId(projectId, requesterId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro"));
        
        if (requester.getRole() != ProjectMember.Role.OWNER) {
            throw new OwnershipViolationException("Solo l'owner può rimuovere membri");
        }

        ProjectMember memberToRemove = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Membro non trovato"));

        // Cannot remove yourself if you are the only owner (simplified logic)
        if (userId.equals(requesterId)) {
             throw new ConflictException("Non puoi rimuovere te stesso dal progetto");
        }

        projectMemberRepository.delete(memberToRemove);
    }

    @Override
    public List<ProjectMember> getMembers(String requesterId, String projectId) {
        getOwned(requesterId, projectId); // Verifica accesso base
        return projectMemberRepository.findByProjectId(projectId);
    }

    @Override
    public User createGhostUser(String ownerId, String username, String displayName) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner non trovato"));

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username già esistente");
        }

        User ghost = new User(username, displayName);
        ghost.setGhost(true);
        ghost.setCreatedBy(owner);
        ghost.setEmail(username + "@ghost.local"); // Email fittizia univoca
        
        return userRepository.save(ghost);
    }
    
    @Override
    public User createGhostUserAndAddToProject(String ownerId, String projectId, String username, String displayName, ProjectMember.Role role) {
        User ghost = createGhostUser(ownerId, username, displayName);
        addMember(ownerId, projectId, ghost.getId(), role != null ? role : ProjectMember.Role.EDITOR);
        return ghost;
    }

    // --- Helper Methods ---

    /**
     * The parent for {@code self} (null when creating). An empty id means top level. The user must be able
     * to edit the new parent (OWNER, ADMIN or EDITOR), and a project cannot sit under itself or one of its
     * own subprojects.
     */
    private Project resolveParent(String userId, Project self, String parentProjectId) {
        if (isBlank(parentProjectId)) return null;
        Project parent = projectRepository.findById(parentProjectId)
                .filter(candidate -> !candidate.getName().startsWith("__INBOX__"))
                .orElseThrow(() -> new ResourceNotFoundException("Parent project not found: " + parentProjectId));
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(parent.getId(), userId)
                .orElseThrow(() -> new OwnershipViolationException("Non sei membro del progetto padre"));
        if (member.getRole() == ProjectMember.Role.VIEWER) {
            throw new OwnershipViolationException("Permessi insufficienti sul progetto padre");
        }
        if (self != null) {
            Set<String> seen = new HashSet<>();
            for (Project ancestor = parent; ancestor != null && seen.add(ancestor.getId()); ancestor = ancestor.getParent()) {
                if (ancestor.getId().equals(self.getId())) {
                    throw new BadRequestException("A project cannot be placed under itself or one of its subprojects");
                }
            }
        }
        return parent;
    }

    /**
     * Whether the request changes the parent. Re-sending the current parent is not a move, so editors of
     * a subproject keep saving it without needing rights on its parent.
     */
    private static boolean isMove(Project project, String parentProjectId) {
        String current = project.getParent() != null ? project.getParent().getId() : null;
        String requested = isBlank(parentProjectId) ? null : parentProjectId;
        return !Objects.equals(current, requested);
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String raw, String field) {
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown project " + field + ": " + raw);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Same overdue rule as the portfolio and the executive dashboard, counted in the database. */
    private void calculateProjectHealth(Project p) {
        long overdueCount = taskRepository.countOverdueTasks(p.getId(), LocalDate.now());
        p.setOverdueCount((int) overdueCount);
        p.setHealth(Project.healthFor(overdueCount, p.getOverdueWarningThreshold()));
    }
}

package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.core.entity.Role;
import com.lorenzodm.librepm.repository.PermissionPolicyRepository;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.RoleRepository;
import com.lorenzodm.librepm.service.PermissionCatalog;
import com.lorenzodm.librepm.service.PermissionCatalog.Permission;
import com.lorenzodm.librepm.service.PermissionChecker;
import com.lorenzodm.librepm.service.UserModules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Decides a permission from the catalog ({@link PermissionCatalog}): the module must be on for the user when it is
 * closed on the server, then a member's catalog role decides alone, otherwise the project role grants by action.
 *
 * @author Lorenzo DM
 * @since 0.9.1
 */
@Service
@Transactional(readOnly = true)
public class PermissionCheckerImpl implements PermissionChecker {

    /** The project role each retired catalog role stood for; enum order runs from OWNER (most) to VIEWER (least). */
    private static final Map<String, ProjectMember.Role> RETIRED_AS = Map.of(
            "role-owner", ProjectMember.Role.OWNER,
            "role-editor", ProjectMember.Role.EDITOR,
            "role-viewer", ProjectMember.Role.VIEWER);

    private final ProjectMemberRepository projectMemberRepository;
    private final PermissionPolicyRepository permissionPolicyRepository;
    private final UserModules modules;
    private final RoleRepository roleRepository;

    public PermissionCheckerImpl(ProjectMemberRepository projectMemberRepository,
                                  PermissionPolicyRepository permissionPolicyRepository,
                                  UserModules modules, RoleRepository roleRepository) {
        this.projectMemberRepository = projectMemberRepository;
        this.permissionPolicyRepository = permissionPolicyRepository;
        this.modules = modules;
        this.roleRepository = roleRepository;
    }

    @Override
    public boolean hasPermission(String userId, String projectId, String permission) {
        Permission declared = PermissionCatalog.require(permission);
        if (declared.module().closedOnServer() && !modules.isOn(userId, declared.module())) return false;

        Optional<ProjectMember> memberOpt = projectMemberRepository.findByProjectIdAndUserId(projectId, userId);
        if (memberOpt.isEmpty()) return false;
        ProjectMember member = memberOpt.get();

        // The owner and project administrators keep every permission, whatever catalog role they carry.
        if (member.getRole() == ProjectMember.Role.OWNER || member.getRole() == ProjectMember.Role.ADMIN) return true;
        ProjectMember.Role projectRole = member.getRole();
        if (member.getSystemRoleId() != null) {
            Optional<Role> role = roleRepository.findById(member.getSystemRoleId());
            if (role.filter(Role::isAssignable).isPresent()) {
                return permissionPolicyRepository.findPermissionsByRoleId(member.getSystemRoleId()).contains(permission);
            }
            // A retired role still limits whoever was given it: "Viewer" keeps a member to reading even if their
            // project role is Editor. It never grants more than the project role.
            ProjectMember.Role ceiling = role.filter(Role::isRetired).map(r -> RETIRED_AS.get(r.getId())).orElse(null);
            if (ceiling != null && ceiling.ordinal() > projectRole.ordinal()) projectRole = ceiling;
        }
        return PermissionCatalog.grantedByProjectRole(projectRole, declared);
    }

    @Override
    public Set<String> readableProjects(String userId) {
        return projectMemberRepository.findByUserId(userId).stream()
                .map(member -> member.getProject().getId())
                .filter(projectId -> hasPermission(userId, projectId, "PROJECT_READ"))
                .collect(Collectors.toSet());
    }

    @Override
    public void requirePermission(String userId, String projectId, String permission) {
        if (!hasPermission(userId, projectId, permission)) {
            throw new ForbiddenException("Insufficient permissions: " + permission);
        }
    }
}

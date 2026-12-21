package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.dto.request.CreateRoleRequest;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.PermissionPolicy;
import com.lorenzodm.librepm.core.entity.Role;
import com.lorenzodm.librepm.repository.PermissionPolicyRepository;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.RoleRepository;
import com.lorenzodm.librepm.service.PermissionCatalog;
import com.lorenzodm.librepm.service.RoleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class RoleServiceImpl implements RoleService {

    private static final Logger log = LoggerFactory.getLogger(RoleServiceImpl.class);

    private final RoleRepository roleRepository;
    private final PermissionPolicyRepository permissionPolicyRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public RoleServiceImpl(RoleRepository roleRepository, PermissionPolicyRepository permissionPolicyRepository,
                           ProjectMemberRepository projectMemberRepository) {
        this.roleRepository = roleRepository;
        this.permissionPolicyRepository = permissionPolicyRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @Override
    public Role create(String actor, CreateRoleRequest request) {
        String name = request.name().trim();
        if (name.isEmpty()) throw new BadRequestException("Role name required");
        if (roleRepository.existsByNameIgnoreCase(name)) throw new ConflictException("Role already exists: " + name);
        Role role = new Role();
        role.setName(name);
        role.setDescription(request.description());
        role.setCreatedBy(actor);
        log.debug("Custom role created: {}", name);
        return roleRepository.save(role);
    }

    @Override
    @Transactional(readOnly = true)
    public Role getById(String id) {
        return roleRepository.findById(id)
                .filter(Role::isAssignable)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Role> listAll() {
        return roleRepository.findAllActive();
    }

    @Override
    public void delete(String actor, String id) {
        Role role = editable(actor, id);
        long members = projectMemberRepository.countBySystemRoleId(id);
        if (members > 0) throw new ConflictException("Role still assigned to " + members + " project members");
        permissionPolicyRepository.deleteAll(permissionPolicyRepository.findByRoleId(id));
        roleRepository.delete(role);
    }

    @Override
    public void addPermission(String actor, String roleId, String permission) {
        Role role = editable(actor, roleId);
        if (PermissionCatalog.find(permission).isEmpty()) throw new BadRequestException("Unknown permission: " + permission);
        if (permissionPolicyRepository.existsByRoleIdAndPermission(roleId, permission)) {
            throw new ConflictException("Permission already granted: " + permission);
        }
        PermissionPolicy policy = new PermissionPolicy();
        policy.setRole(role);
        policy.setPermission(permission);
        permissionPolicyRepository.save(policy);
    }

    @Override
    public void removePermission(String actor, String roleId, String permission) {
        editable(actor, roleId);
        PermissionPolicy policy = permissionPolicyRepository.findByRoleIdAndPermission(roleId, permission)
                .orElseThrow(() -> new ResourceNotFoundException("Permission not found: " + permission));
        permissionPolicyRepository.delete(policy);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getPermissions(String roleId) {
        // Permissions of the first version ("task:create") and the old markers stay stored but no check reads them.
        return permissionPolicyRepository.findPermissionsByRoleId(roleId).stream()
                .filter(permission -> PermissionCatalog.find(permission).isPresent()).toList();
    }

    /** Roles shipped with LibrePM are read-only; a custom role belongs to whoever created it. */
    private Role editable(String actor, String id) {
        Role role = getById(id);
        if (role.isSystem()) throw new ForbiddenException("Roles shipped with LibrePM cannot be changed");
        if (role.getCreatedBy() == null || !role.getCreatedBy().equals(actor)) {
            throw new ForbiddenException("Only the person who created this role can change it");
        }
        return role;
    }
}

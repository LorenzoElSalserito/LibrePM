package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.CreateRoleRequest;
import com.lorenzodm.librepm.core.entity.Role;

import java.util.List;

/**
 * Registry of the catalog roles a project member can carry. Roles shipped with LibrePM are read-only; a custom role
 * can be changed or deleted only by the person who created it, and only with permissions of the catalog.
 */
public interface RoleService {
    Role create(String actor, CreateRoleRequest request);
    Role getById(String id);
    List<Role> listAll();
    void delete(String actor, String id);
    void addPermission(String actor, String roleId, String permission);
    void removePermission(String actor, String roleId, String permission);
    List<String> getPermissions(String roleId);
}

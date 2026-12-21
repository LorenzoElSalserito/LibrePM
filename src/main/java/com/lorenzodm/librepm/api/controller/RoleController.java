package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.request.CreateRoleRequest;
import com.lorenzodm.librepm.api.dto.response.RoleResponse;
import com.lorenzodm.librepm.api.mapper.RoleMapper;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.core.entity.Role;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.PermissionCatalog;
import com.lorenzodm.librepm.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Role registry and permission catalog. Reading is open to every profile; changing a role needs the current user,
 * and roles shipped with LibrePM cannot be changed.
 */
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleService service;
    private final RoleMapper mapper;

    public RoleController(RoleService service, RoleMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<RoleResponse> create(@CurrentUser String actor, @Valid @RequestBody CreateRoleRequest request) {
        Role role = service.create(actor, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(role, service.getPermissions(role.getId())));
    }

    @GetMapping
    public ResponseEntity<List<RoleResponse>> listAll() {
        return ResponseEntity.ok(service.listAll().stream()
                .map(r -> mapper.toResponse(r, service.getPermissions(r.getId())))
                .toList());
    }

    /**
     * Every permission LibrePM checks, with its module, its action and the project roles that grant it to a member
     * without a catalog role: the rows of the permission report.
     */
    @GetMapping("/catalog")
    public ResponseEntity<List<Map<String, Object>>> catalog() {
        return ResponseEntity.ok(PermissionCatalog.all().stream()
                .map(p -> Map.<String, Object>of("key", p.key(), "module", p.module().key(), "action", p.action().name(),
                        "projectRoles", Arrays.stream(ProjectMember.Role.values())
                                .filter(role -> PermissionCatalog.grantedByProjectRole(role, p)).map(Enum::name).toList()))
                .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(mapper.toResponse(service.getById(id), service.getPermissions(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String id) {
        service.delete(actor, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/permissions")
    public ResponseEntity<Void> addPermission(@CurrentUser String actor, @PathVariable String id, @RequestBody String permission) {
        service.addPermission(actor, id, permission.trim().replace("\"", ""));
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{id}/permissions/{permission}")
    public ResponseEntity<Void> removePermission(@CurrentUser String actor, @PathVariable String id, @PathVariable String permission) {
        service.removePermission(actor, id, permission);
        return ResponseEntity.noContent().build();
    }
}

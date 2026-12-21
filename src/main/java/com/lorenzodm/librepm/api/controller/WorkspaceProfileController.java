package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.WorkspaceProfile;
import com.lorenzodm.librepm.repository.WorkspaceProfileRepository;
import com.lorenzodm.librepm.service.UserModules;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workspace-profiles")
public class WorkspaceProfileController {

    private final WorkspaceProfileRepository profileRepo;
    private final UserModules modules;

    public WorkspaceProfileController(WorkspaceProfileRepository profileRepo, UserModules modules) {
        this.profileRepo = profileRepo;
        this.modules = modules;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list() {
        return ResponseEntity.ok(profileRepo.findAll().stream().map(this::toMap).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable String id) {
        return profileRepo.findById(id)
                .map(p -> ResponseEntity.ok(toMap(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    /** Gives the user the profile and switches its modules on or off; the response carries the user's modules. */
    @PutMapping("/users/{userId}/profile")
    public ResponseEntity<Map<String, Object>> assignToUser(
            @PathVariable String userId, @RequestBody Map<String, String> body) {
        Map<String, Object> response = toMap(modules.assignProfile(userId, body.get("profileId")));
        response.put("modules", modules.of(userId));
        return ResponseEntity.ok(response);
    }

    private Map<String, Object> toMap(WorkspaceProfile p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("description", p.getDescription());
        m.put("modulesJson", p.getModulesJson());
        m.put("navItemsJson", p.getNavItemsJson());
        m.put("isSystem", p.isSystem());
        return m;
    }
}

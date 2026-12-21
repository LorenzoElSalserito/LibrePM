package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.DashboardLayoutService;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A person's own dashboard layout: the widgets they keep, in order; no layout means the default one. */
@RestController
@RequestMapping("/api/users/{userId}/dashboard-layout")
public class DashboardLayoutController {

    private final DashboardLayoutService layouts;
    private final ProjectAccess access;

    public DashboardLayoutController(DashboardLayoutService layouts, ProjectAccess access) {
        this.layouts = layouts;
        this.access = access;
    }

    @GetMapping
    public Map<String, Object> get(@CurrentUser String actor, @PathVariable String userId) {
        access.requireSelf(actor, userId);
        Map<String, Object> body = new HashMap<>();
        body.put("widgets", layouts.get(userId));
        body.put("available", layouts.known().stream().sorted().toList());
        return body;
    }

    @PutMapping
    public Map<String, Object> save(@CurrentUser String actor, @PathVariable String userId, @RequestBody Map<String, List<String>> body) {
        access.requireSelf(actor, userId);
        return Map.of("widgets", layouts.save(userId, body == null ? null : body.get("widgets")));
    }

    @DeleteMapping
    public ResponseEntity<Void> reset(@CurrentUser String actor, @PathVariable String userId) {
        access.requireSelf(actor, userId);
        layouts.reset(userId);
        return ResponseEntity.noContent().build();
    }
}

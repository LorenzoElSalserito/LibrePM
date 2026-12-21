package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.GrantProjectService;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * A project from an awarded grant call described in the request, for a call kept outside LibrePM (another app of the
 * suite). The same origin always returns the same project. LibrePM's own calls start a project from their call page.
 */
@RestController
@RequestMapping("/api/users/{userId}/projects/from-grant")
public class GrantProjectController {

    private final GrantProjectService starter;
    private final ProjectAccess access;

    public GrantProjectController(GrantProjectService starter, ProjectAccess access) {
        this.starter = starter;
        this.access = access;
    }

    @PostMapping
    public Map<String, Object> start(@CurrentUser String actor, @PathVariable String userId, @RequestBody Map<String, Object> request) {
        access.requireSelf(actor, userId);
        return GrantProjectService.once(() -> starter.start(actor, request));
    }
}

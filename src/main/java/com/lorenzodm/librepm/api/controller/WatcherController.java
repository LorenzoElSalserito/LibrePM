package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.WatcherService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Following an item of a project. Reading the item is enough to follow it, so the routes check the reading
 * permission of the item's kind themselves (an Auditor follows what they read, without writing the project).
 */
@RestController
@RequestMapping("/api/projects/{projectId}/watchers/{kind}/{entityId}")
@ChecksOwnPermissions(reads = true)
public class WatcherController {

    private final WatcherService watchers;

    public WatcherController(WatcherService watchers) {
        this.watchers = watchers;
    }

    @GetMapping
    public Map<String, Object> state(@CurrentUser String actor, @PathVariable String projectId,
                                     @PathVariable String kind, @PathVariable String entityId) {
        return watchers.state(actor, projectId, WatcherService.kind(kind), entityId);
    }

    @PutMapping
    public Map<String, Object> watch(@CurrentUser String actor, @PathVariable String projectId,
                                     @PathVariable String kind, @PathVariable String entityId) {
        return watchers.watch(actor, projectId, WatcherService.kind(kind), entityId);
    }

    @DeleteMapping
    public Map<String, Object> unwatch(@CurrentUser String actor, @PathVariable String projectId,
                                       @PathVariable String kind, @PathVariable String entityId) {
        return watchers.unwatch(actor, projectId, WatcherService.kind(kind), entityId);
    }
}

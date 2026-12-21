package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.MentionService;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Who can be named with @ in a project: the active people who read it and whose username a mention can spell. */
@RestController
@RequestMapping("/api/projects/{projectId}/mentionable")
public class MentionController {

    private final ProjectAccess access;

    public MentionController(ProjectAccess access) {
        this.access = access;
    }

    @GetMapping
    public List<Map<String, Object>> people(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, "PROJECT_READ");
        return access.readers(projectId).stream()
                .filter(user -> user.isActive() && MentionService.nameable(user.getUsername()))
                .sorted(Comparator.comparing(user -> name(user).toLowerCase(Locale.ROOT)))
                .map(user -> {
                    Map<String, Object> person = new LinkedHashMap<>();
                    person.put("id", user.getId());
                    person.put("username", user.getUsername());
                    person.put("displayName", name(user));
                    return person;
                }).toList();
    }

    private static String name(User user) {
        return user.getDisplayName() != null && !user.getDisplayName().isBlank() ? user.getDisplayName() : user.getUsername();
    }
}

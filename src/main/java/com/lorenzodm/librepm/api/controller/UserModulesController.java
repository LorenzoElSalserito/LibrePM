package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.service.UserModules;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** The modules a user has switched on: finance, grants, planning, portfolio. */
@RestController
@RequestMapping("/api/users/{userId}/modules")
public class UserModulesController {

    private final UserModules modules;

    public UserModulesController(UserModules modules) {
        this.modules = modules;
    }

    @GetMapping
    public ResponseEntity<Map<String, Boolean>> get(@PathVariable String userId) {
        return ResponseEntity.ok(modules.of(userId));
    }

    @PutMapping
    public ResponseEntity<Map<String, Boolean>> set(@PathVariable String userId, @RequestBody Map<String, Object> changes) {
        return ResponseEntity.ok(modules.set(userId, changes));
    }
}

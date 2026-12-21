package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.core.entity.WorkspaceProfile;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.repository.WorkspaceProfileRepository;
import com.lorenzodm.librepm.service.PermissionCatalog.Module;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The modules a user has switched on. A user who never chose has every module; choosing a workspace profile copies
 * its modules, and each one can then be switched on or off. Finance and grants are also closed on the server when
 * off; planning and portfolio only leave the navigation, because their data also feeds views that stay (the phases
 * in the project header, the dependencies in the planner, the portfolio figures on the dashboard).
 */
@Service
public class UserModules {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    private final UserRepository users;
    private final WorkspaceProfileRepository profiles;
    private final ObjectMapper json;

    public UserModules(UserRepository users, WorkspaceProfileRepository profiles, ObjectMapper json) {
        this.users = users;
        this.profiles = profiles;
        this.json = json;
    }

    /** Every switchable module with its state for the user. */
    @Transactional(readOnly = true)
    public Map<String, Boolean> of(String userId) {
        return states(user(userId).getModulesJson());
    }

    /** Whether the module is on for the user; CORE always is, and so is everything for an unknown user. */
    @Transactional(readOnly = true)
    public boolean isOn(String userId, Module module) {
        if (module == Module.CORE || userId == null) return true;
        return users.findById(userId).map(u -> states(u.getModulesJson()).get(module.key())).orElse(true);
    }

    /** Sets some modules on or off; the others keep their state. Unknown modules and non-boolean values are refused. */
    @Transactional
    public Map<String, Boolean> set(String userId, Map<String, Object> changes) {
        User user = user(userId);
        Map<String, Boolean> states = states(user.getModulesJson());
        changes.forEach((key, value) -> {
            if (!states.containsKey(key)) throw new BadRequestException("Unknown module: " + key);
            if (!(value instanceof Boolean on)) throw new BadRequestException("Module " + key + " must be true or false");
            states.put(key, on);
        });
        user.setModulesJson(write(states));
        users.save(user);
        return states;
    }

    /** Gives the user a workspace profile and its modules, as if each module had been switched by hand. */
    @Transactional
    public WorkspaceProfile assignProfile(String userId, String profileId) {
        User user = user(userId);
        WorkspaceProfile profile = profiles.findById(profileId == null ? "" : profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace profile not found"));
        user.setWorkspaceProfileId(profile.getId());
        user.setModulesJson(write(states(profile.getModulesJson())));
        users.save(user);
        return profile;
    }

    private Map<String, Boolean> states(String modulesJson) {
        Map<String, Object> stored = read(modulesJson);
        Map<String, Boolean> states = new LinkedHashMap<>();
        Arrays.stream(Module.values()).filter(m -> m != Module.CORE)
                .forEach(m -> states.put(m.key(), !Boolean.FALSE.equals(stored.get(m.key()))));
        return states;
    }

    private Map<String, Object> read(String modulesJson) {
        if (modulesJson == null || modulesJson.isBlank()) return Map.of();
        try {
            return json.readValue(modulesJson, MAP);
        } catch (JsonProcessingException e) {
            // A damaged value must not lock the user out of a module: it counts as never chosen.
            return Map.of();
        }
    }

    private String write(Map<String, Boolean> states) {
        try {
            return json.writeValueAsString(states);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private User user(String userId) {
        return users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}

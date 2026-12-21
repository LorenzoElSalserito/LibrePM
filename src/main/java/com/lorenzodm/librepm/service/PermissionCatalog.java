package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.ProjectMember;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The permissions LibrePM checks, declared once: each has a module and an action. The checker, the validation of
 * permissions added to a role and the permission report all read this catalog, so a permission cannot exist in one
 * place and be missing in another.
 * <p>
 * Project roles without a catalog role grant by action: OWNER and ADMIN everything, EDITOR reading and writing,
 * VIEWER reading only. A catalog role, when a member has one, decides alone.
 */
public final class PermissionCatalog {

    /** A module the user can switch off. CORE is always on. */
    public enum Module {
        CORE, PLANNING, FINANCE, GRANTS, PORTFOLIO;

        /** The key used in the user's and the workspace profiles' modules JSON. */
        public String key() { return name().toLowerCase(); }

        /**
         * Whether switching the module off also closes its permissions on the server. Planning data (phases,
         * dependencies) also feeds views that stay, so planning only leaves the navigation.
         */
        public boolean closedOnServer() { return this == FINANCE || this == GRANTS; }
    }

    public enum Action { READ, WRITE }

    public record Permission(String key, Module module, Action action) {}

    /**
     * Only permissions some route checks are declared, so the report shows exactly what the server applies. Areas
     * without a read permission of their own (tasks, notes, time entries, dependencies) are read with PROJECT_READ.
     */
    private static final Map<String, Permission> BY_KEY;

    static {
        Map<String, Permission> all = new LinkedHashMap<>();
        for (Object[] row : new Object[][] {
                {"PROJECT_READ", Module.CORE}, {"PROJECT_WRITE", Module.CORE}, {"TASK_WRITE", Module.CORE},
                {"NOTE_WRITE", Module.CORE}, {"MESSAGES_READ", Module.CORE}, {"MESSAGES_WRITE", Module.CORE},
                {"EVIDENCE_READ", Module.CORE}, {"EVIDENCE_WRITE", Module.CORE},
                {"STAKEHOLDER_READ", Module.CORE}, {"STAKEHOLDER_WRITE", Module.CORE}, {"TIME_ENTRY_WRITE", Module.CORE},
                {"MEETING_READ", Module.CORE}, {"MEETING_WRITE", Module.CORE},
                {"KNOWLEDGE_READ", Module.CORE}, {"KNOWLEDGE_WRITE", Module.CORE},
                {"GANTT_READ", Module.PLANNING}, {"GANTT_WRITE", Module.PLANNING}, {"DEPENDENCY_WRITE", Module.PLANNING},
                {"BUDGET_READ", Module.FINANCE}, {"BUDGET_WRITE", Module.FINANCE},
                {"COST_READ", Module.FINANCE}, {"COST_WRITE", Module.FINANCE},
                {"GRANT_READ", Module.GRANTS}, {"GRANT_WRITE", Module.GRANTS},
        }) {
            String key = (String) row[0];
            all.put(key, new Permission(key, (Module) row[1], key.endsWith("_READ") ? Action.READ : Action.WRITE));
        }
        BY_KEY = Collections.unmodifiableMap(all);
    }

    private PermissionCatalog() {}

    public static Optional<Permission> find(String key) {
        return Optional.ofNullable(key).map(BY_KEY::get);
    }

    /** The permission, or an error naming it: checking an undeclared permission is a programming mistake. */
    public static Permission require(String key) {
        return find(key).orElseThrow(() -> new IllegalArgumentException("Permission not in the catalog: " + key));
    }

    public static Collection<Permission> all() {
        return BY_KEY.values();
    }

    public static Optional<Module> module(String key) {
        return Arrays.stream(Module.values()).filter(m -> m.key().equals(key)).findFirst();
    }

    /** What a project role grants when the member has no catalog role. */
    public static boolean grantedByProjectRole(ProjectMember.Role role, Permission permission) {
        return role != ProjectMember.Role.VIEWER || permission.action() == Action.READ;
    }
}

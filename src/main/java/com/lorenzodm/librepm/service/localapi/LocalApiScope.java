package com.lorenzodm.librepm.service.localapi;

import java.util.Arrays;
import java.util.Optional;

/**
 * What a personal token may do on the local API. A token holds the scopes chosen when it was created; each route
 * declares the one it needs ({@link com.lorenzodm.librepm.security.RequiresScope}), and only a {@code :write} scope
 * reaches a route that changes data.
 */
public enum LocalApiScope {
    PROJECTS_READ("projects:read"),
    WORKITEMS_READ("workitems:read"),
    WORKITEMS_WRITE("workitems:write"),
    REPORTS_READ("reports:read");

    private final String id;

    LocalApiScope(String id) {
        this.id = id;
    }

    public String id() { return id; }

    public boolean writes() { return id.endsWith(":write"); }

    public static Optional<LocalApiScope> of(String id) {
        return Arrays.stream(values()).filter(s -> s.id.equals(id)).findFirst();
    }
}

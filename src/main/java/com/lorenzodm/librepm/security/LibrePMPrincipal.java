package com.lorenzodm.librepm.security;

import java.security.Principal;
import java.util.Objects;

/** The LibrePM profile a signed-in session acts as. */
public final class LibrePMPrincipal implements Principal {

    private final String localUserId;

    public LibrePMPrincipal(String localUserId) {
        this.localUserId = Objects.requireNonNull(localUserId, "localUserId");
    }

    public String getLocalUserId() {
        return localUserId;
    }

    @Override
    public String getName() {
        return localUserId;
    }
}

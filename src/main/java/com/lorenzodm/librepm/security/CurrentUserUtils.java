package com.lorenzodm.librepm.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * The profile of the signed-in session, when sign-in is on. The desktop app names its profile with the X-User-Id
 * header instead ({@link CurrentUserArgumentResolver}).
 */
public final class CurrentUserUtils {

    private CurrentUserUtils() {
    }

    /** The profile id of the authenticated session, empty without one. */
    public static Optional<String> getUserIdOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof LibrePMPrincipal principal)) {
            return Optional.empty();
        }
        return Optional.of(principal.getLocalUserId());
    }
}

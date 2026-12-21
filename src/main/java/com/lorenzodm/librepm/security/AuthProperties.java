package com.lorenzodm.librepm.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "librepm.auth")
public class AuthProperties {

    /**
     * False in the desktop app (the backend listens on loopback and trusts the profile the app names). True protects
     * /api/** with a signed-in session; no sign-in method ships in this version, so every protected route is refused.
     */
    private boolean enabled = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}

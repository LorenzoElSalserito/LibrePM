package com.lorenzodm.librepm.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * LibrePM CORS properties.
 * Bound from application.yml, with a fallback that avoids a crash when the configuration is missing.
 */
@ConfigurationProperties(prefix = "librepm.cors")
public class LibrePMCorsProperties {

    /**
     * Lista origini consentite. Supporta pattern (es: http://localhost:* , file://*).
     */
    private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));

    /**
     * If true, allows credentials (cookie/session) for a web client with active access.
     */
    private boolean allowCredentials = true;

    /**
     * Cache preflight in secondi.
     */
    private long maxAgeSeconds = 3600;

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        this.allowedOrigins = (allowedOrigins == null) ? new ArrayList<>() : allowedOrigins;
    }

    public boolean isAllowCredentials() {
        return allowCredentials;
    }

    public void setAllowCredentials(boolean allowCredentials) {
        this.allowCredentials = allowCredentials;
    }

    public long getMaxAgeSeconds() {
        return maxAgeSeconds;
    }

    public void setMaxAgeSeconds(long maxAgeSeconds) {
        this.maxAgeSeconds = maxAgeSeconds;
    }
}

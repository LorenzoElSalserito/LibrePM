package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

/**
 * Global application preferences, not tied to a specific user:
 * - autologin_enabled: enables automatic login to the last profile
 * - last_user_id: ID of the last selected user
 *
 * Key-value structure for future flexibility.
 *
 * @author Lorenzo DM
 * @since 0.3.0
 */
@Entity
@Table(name = "app_preferences")
public class AppPreference {

    /**
     * Preference key (e.g. "autologin_enabled", "last_user_id")
     */
    @Id
    @Column(name = "`key`", length = 100)
    private String key;

    /**
     * Preference value (a string, converted to the appropriate type)
     */
    @Column(nullable = false, length = 500)
    private String value;

    @Column(nullable = false)
    private Instant updatedAt;

    public static final String KEY_AUTOLOGIN_ENABLED = "autologin_enabled";
    public static final String KEY_LAST_USER_ID = "last_user_id";

    public AppPreference() {
    }

    public AppPreference(String key, String value) {
        this.key = key;
        this.value = value;
    }

    // Getters & Setters
    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    // Helper methods

    public boolean getValueAsBoolean() {
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    public void setValueAsBoolean(boolean val) {
        this.value = val ? "true" : "false";
    }

    // equals & hashCode
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppPreference that)) return false;
        return Objects.equals(key, that.key);
    }

    @Override
    public int hashCode() {
        return Objects.hash(key);
    }

    @Override
    public String toString() {
        return "AppPreference{" +
                "key='" + key + '\'' +
                ", value='" + value + '\'' +
                ", updatedAt=" + updatedAt +
                '}';
    }

    // Hibernate's @CreationTimestamp/@UpdateTimestamp truncate to whole seconds on
    // converter-mapped columns: same-second notes and messages lost their order.
    @PrePersist
    protected void initAuditTimestamps() {
        Instant now = Instant.now();
        updatedAt = now;
    }

    @PreUpdate
    protected void refreshUpdatedAt() {
        updatedAt = Instant.now();
    }
}

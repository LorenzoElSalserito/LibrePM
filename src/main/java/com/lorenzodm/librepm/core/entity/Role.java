package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

/**
 * Represents a role within the system for Role-Based Access Control (RBAC).
 * Roles are assigned to users to grant them specific permissions.
 *
 * @author Lorenzo DM
 * @since 1.0.0
 * @version 1.0.0
 */
@Entity
@Table(name = "roles")
public class Role extends BaseSyncEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    @Column(length = 255)
    private String description;

    /** A catalog role shipped with LibrePM: it cannot be changed or deleted. */
    @Column(name = "is_system", nullable = false)
    private boolean system = false;

    /** A role no longer offered; a member who still carries it keeps the permissions of the project role. */
    @Column(name = "retired", nullable = false)
    private boolean retired = false;

    /** Who created a custom role; only that person may change it. */
    @Column(name = "created_by", length = 36)
    private String createdBy;

    public Role() {
        super();
    }

    public Role(String name) {
        this.name = name;
    }

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isSystem() { return system; }
    public void setSystem(boolean system) { this.system = system; }
    /** Usable for a member: not deleted, not retired. */
    public boolean isAssignable() { return getDeletedAt() == null && !retired; }
    public boolean isRetired() { return retired; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}

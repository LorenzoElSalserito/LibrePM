package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;

/** A plugin installed on this installation: its manifest as accepted, who installed it and when. */
@Entity
@Table(name = "plugins")
public class InstalledPlugin {

    @Id
    @Column(length = 100)
    private String id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 20)
    private String version;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String manifest;

    @Column(name = "installed_by")
    private String installedBy;

    @Column(name = "installed_at", nullable = false)
    private Instant installedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected InstalledPlugin() {}

    public InstalledPlugin(String id) {
        this.id = id;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public String getManifest() { return manifest; }
    public void setManifest(String manifest) { this.manifest = manifest; }
    public String getInstalledBy() { return installedBy; }
    public void setInstalledBy(String installedBy) { this.installedBy = installedBy; }
    public Instant getInstalledAt() { return installedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

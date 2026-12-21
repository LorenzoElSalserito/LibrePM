package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * A reference of the other app received with its events or read by the adoption: read-only, kept after the pairing is
 * revoked. The user may link it to a project or a profile of LibrePM.
 */
@Entity
@Table(name = "suite_links")
public class SuiteLink {

    @Id
    private String id = UUID.randomUUID().toString();

    @Column(nullable = false, length = 32)
    private String app;

    @Column(name = "ref_type", nullable = false, length = 64)
    private String refType;

    @Column(name = "ref_id", nullable = false, length = 191)
    private String refId;

    @Column(length = 191)
    private String code;

    @Column(length = 500)
    private String label;

    @Column(length = 64)
    private String state;

    @Column(length = 500)
    private String url;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /** What of LibrePM the user linked this reference to ({@code PROJECT} or {@code PERSON}), and who did it. */
    @Column(name = "local_type", length = 16)
    private String localType;

    @Column(name = "local_id", length = 64)
    private String localId;

    @Column(name = "linked_by", length = 36)
    private String linkedBy;

    @Column(name = "linked_at")
    private Instant linkedAt;

    public String getId() { return id; }
    public String getApp() { return app; }
    public void setApp(String app) { this.app = app; }
    public String getRefType() { return refType; }
    public void setRefType(String refType) { this.refType = refType; }
    public String getRefId() { return refId; }
    public void setRefId(String refId) { this.refId = refId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getLocalType() { return localType; }
    public String getLocalId() { return localId; }
    public String getLinkedBy() { return linkedBy; }
    public Instant getLinkedAt() { return linkedAt; }

    public void link(String localType, String localId, String actor) {
        this.localType = localType;
        this.localId = localId;
        this.linkedBy = actor;
        this.linkedAt = Instant.now();
    }
}

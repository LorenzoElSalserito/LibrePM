package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * The other app of the suite once paired. The token it presents is kept as a SHA-256 hash; the token LibrePM
 * presents to it is sealed with the installation key. {@code ownerUserId} is the profile that paired: the peer reads
 * only what that profile can read.
 */
@Entity
@Table(name = "suite_peers")
public class SuitePeer {

    @Id
    private String id = UUID.randomUUID().toString();

    @Column(nullable = false, length = 32)
    private String app;

    @Column(length = 200)
    private String label;

    @Column(name = "base_url", nullable = false)
    private String baseUrl;

    @Column(name = "inbound_token_hash", nullable = false, length = 64)
    private String inboundTokenHash;

    @Column(name = "outbound_token", nullable = false)
    private String outboundToken;

    @Column(name = "owner_user_id", nullable = false)
    private String ownerUserId;

    @Column(name = "paired_at", nullable = false)
    private Instant pairedAt = Instant.now();

    @Column(name = "revoked_at")
    private Instant revokedAt;

    /** SHA-256 of the other app's certificate on the local network; null for a pairing on this computer. */
    @Column(name = "cert_fingerprint", length = 64)
    private String certFingerprint;

    @Column(name = "cert_changed_at")
    private Instant certChangedAt;

    /** The fingerprint of this computer's certificate the local-network pairing was made with. */
    @Column(name = "local_cert_fingerprint", length = 64)
    private String localCertFingerprint;

    public String getId() { return id; }
    public String getApp() { return app; }
    public void setApp(String app) { this.app = app; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getInboundTokenHash() { return inboundTokenHash; }
    public void setInboundTokenHash(String inboundTokenHash) { this.inboundTokenHash = inboundTokenHash; }
    public String getOutboundToken() { return outboundToken; }
    public void setOutboundToken(String outboundToken) { this.outboundToken = outboundToken; }
    public String getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; }
    public Instant getPairedAt() { return pairedAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
    public String getCertFingerprint() { return certFingerprint; }
    public void setCertFingerprint(String certFingerprint) { this.certFingerprint = certFingerprint; }
    public Instant getCertChangedAt() { return certChangedAt; }
    public String getLocalCertFingerprint() { return localCertFingerprint; }
    public void setLocalCertFingerprint(String localCertFingerprint) { this.localCertFingerprint = localCertFingerprint; }
}

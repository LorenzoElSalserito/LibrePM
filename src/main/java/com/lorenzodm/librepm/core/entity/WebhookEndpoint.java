package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * A destination of outbound webhooks, of one profile: it receives the chosen events of the projects that profile
 * reads, signed with {@code secret} (sealed with the installation key). An address of this computer or of a private
 * network is accepted only with {@code allowPrivateNetwork}.
 */
@Entity
@Table(name = "webhook_endpoints")
public class WebhookEndpoint {

    @Id
    private String id = UUID.randomUUID().toString();

    @Column(name = "owner_user_id", nullable = false)
    private String ownerUserId;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String secret;

    @Column(nullable = false, length = 300)
    private String events;

    @Column(name = "allow_private_network", nullable = false)
    private boolean allowPrivateNetwork;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public String getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
    public String getEvents() { return events; }
    public void setEvents(String events) { this.events = events; }
    public boolean isAllowPrivateNetwork() { return allowPrivateNetwork; }
    public void setAllowPrivateNetwork(boolean allowPrivateNetwork) { this.allowPrivateNetwork = allowPrivateNetwork; }
    public Instant getCreatedAt() { return createdAt; }
}

package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;

/** An event received from the other app, once per event key. */
@Entity
@Table(name = "suite_inbox")
public class SuiteInboxEvent {

    @Id
    @Column(name = "event_key", length = 191)
    private String eventKey;

    @Column(nullable = false, length = 32)
    private String app;

    @Column(nullable = false, length = 64)
    private String type;

    @Column(columnDefinition = "TEXT")
    private String payload;

    @Column(nullable = false, length = 16)
    private String outcome;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    protected SuiteInboxEvent() {}

    public SuiteInboxEvent(String eventKey, String app, String type, String payload, String outcome) {
        this.eventKey = eventKey;
        this.app = app;
        this.type = type;
        this.payload = payload;
        this.outcome = outcome;
    }

    public String getEventKey() { return eventKey; }
    public String getType() { return type; }
    public String getOutcome() { return outcome; }
    public Instant getReceivedAt() { return receivedAt; }
}

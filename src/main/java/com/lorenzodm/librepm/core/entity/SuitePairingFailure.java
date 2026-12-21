package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A wrong pairing code: five in five minutes lock pairing. */
@Entity
@Table(name = "suite_pairing_failures")
public class SuitePairingFailure {

    @Id
    private String id = UUID.randomUUID().toString();

    @Column(name = "failed_at", nullable = false)
    private Instant failedAt = Instant.now();

    public Instant getFailedAt() { return failedAt; }
}

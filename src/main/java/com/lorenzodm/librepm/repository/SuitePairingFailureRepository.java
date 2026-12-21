package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.SuitePairingFailure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface SuitePairingFailureRepository extends JpaRepository<SuitePairingFailure, String> {
    long countByFailedAtAfter(Instant since);
}

package com.lorenzodm.librepm.repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

import com.lorenzodm.librepm.core.entity.SuitePeer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SuitePeerRepository extends JpaRepository<SuitePeer, String> {
    List<SuitePeer> findByRevokedAtIsNull();
    Optional<SuitePeer> findFirstByAppAndRevokedAtIsNull(String app);
    Optional<SuitePeer> findFirstByInboundTokenHashAndRevokedAtIsNull(String inboundTokenHash);
    List<SuitePeer> findByCertFingerprintIsNotNullAndRevokedAtIsNull();

    /** Marks that a call met another certificate than the one pinned: the pairing must be made again. */
    @Transactional
    @Modifying
    @Query("update SuitePeer p set p.certChangedAt = :at where p.id = :id and p.certChangedAt is null")
    int markCertificateChanged(@Param("id") String id, @Param("at") Instant at);
}

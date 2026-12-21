package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.SuiteOutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface SuiteOutboxRepository extends JpaRepository<SuiteOutboxEvent, String> {
    boolean existsByPeerIdAndEventKey(String peerId, String eventKey);
    List<SuiteOutboxEvent> findByDeliveredAtIsNullAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(Instant now);
    List<SuiteOutboxEvent> findTop50ByPeerIdOrderByCreatedAtDesc(String peerId);
}

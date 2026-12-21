package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.WebhookDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, String> {
    boolean existsByEndpointIdAndEventKey(String endpointId, String eventKey);
    List<WebhookDelivery> findByDeliveredAtIsNullAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(Instant now);
    List<WebhookDelivery> findTop50ByEndpointIdInOrderByCreatedAtDesc(Collection<String> endpointIds);
    void deleteByEndpointId(String endpointId);
}

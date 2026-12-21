package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.WebhookEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WebhookEndpointRepository extends JpaRepository<WebhookEndpoint, String> {
    List<WebhookEndpoint> findByOwnerUserIdOrderByCreatedAtAsc(String ownerUserId);
    long countByOwnerUserId(String ownerUserId);
}

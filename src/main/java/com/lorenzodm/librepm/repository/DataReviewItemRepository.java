package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.DataReviewItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DataReviewItemRepository extends JpaRepository<DataReviewItem, String> {
    List<DataReviewItem> findByProjectIdInAndStatusOrderByCreatedAtAscIdAsc(Collection<String> projectIds, String status);
    List<DataReviewItem> findByOwnerUserIdAndStatusOrderByCreatedAtAscIdAsc(String ownerUserId, String status);
    boolean existsByKindAndEntityId(String kind, String entityId);
}

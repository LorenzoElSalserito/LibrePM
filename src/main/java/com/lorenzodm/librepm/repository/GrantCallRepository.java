package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.GrantCall;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface GrantCallRepository extends JpaRepository<GrantCall, String> {
    List<GrantCall> findByProjectIdOrderByDeadlineAsc(String projectId);

    /** The call that came from the same origin: an app's call or application, by its id. */
    Optional<GrantCall> findByOriginAppAndOriginTypeAndOriginId(String originApp, String originType, String originId);

    /** The calls started from these calls of this app (origin type grant_call). */
    List<GrantCall> findByOriginAppAndOriginTypeAndOriginIdIn(String originApp, String originType, Collection<String> originIds);

    List<GrantCall> findByProjectId(String projectId);
}

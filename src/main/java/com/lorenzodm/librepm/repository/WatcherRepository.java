package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Watcher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WatcherRepository extends JpaRepository<Watcher, String> {
    List<Watcher> findByEntityTypeAndEntityId(Watcher.Kind entityType, String entityId);

    Optional<Watcher> findByUserIdAndEntityTypeAndEntityId(String userId, Watcher.Kind entityType, String entityId);

    @Modifying
    @Query("delete from Watcher w where w.entityType = :type and w.entityId = :entityId")
    int deleteByEntity(@Param("type") Watcher.Kind type, @Param("entityId") String entityId);

    @Modifying
    @Query("delete from Watcher w where w.userId = :userId")
    int deleteByUserId(@Param("userId") String userId);

    @Modifying
    @Query("delete from Watcher w where w.projectId = :projectId")
    int deleteByProjectId(@Param("projectId") String projectId);
}

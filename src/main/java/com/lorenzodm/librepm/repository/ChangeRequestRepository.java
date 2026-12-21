package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ChangeRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, String> {
    List<ChangeRequest> findByProjectIdOrderByRequestedAtDesc(String projectId);

    /** Reads the request as committed and holds its row until the transaction ends (no-op on SQLite, which serializes writers). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ChangeRequest r where r.id = :id and r.projectId = :projectId")
    Optional<ChangeRequest> lockInProject(@Param("id") String id, @Param("projectId") String projectId);
}

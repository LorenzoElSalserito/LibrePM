package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ProjectBranch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectBranchRepository extends JpaRepository<ProjectBranch, String> {
    List<ProjectBranch> findBySourceProjectIdOrderByCreatedAtDesc(String sourceProjectId);
    boolean existsByChangeRequestId(String changeRequestId);

    List<ProjectBranch> findByChangeRequestId(String changeRequestId);

    /** The branches of a request as committed, read with a lock: a check under the request's row lock sees every link. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from ProjectBranch b where b.changeRequestId = :requestId")
    List<ProjectBranch> lockByChangeRequestId(@Param("requestId") String requestId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ProjectBranch b set b.status = '__UPDATING__' where b.id = :id and b.sourceProjectId = :projectId and b.status = :status")
    int claimMutation(@Param("id") String id, @Param("projectId") String projectId, @Param("status") String status);
}

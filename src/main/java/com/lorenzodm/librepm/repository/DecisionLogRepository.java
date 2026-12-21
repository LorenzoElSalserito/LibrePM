package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.DecisionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DecisionLogRepository extends JpaRepository<DecisionLog, String> {
    List<DecisionLog> findByProjectIdOrderByDecidedAtDesc(String projectId);
    boolean existsByBranchId(String branchId);
    boolean existsByChangeRequestId(String changeRequestId);

    List<DecisionLog> findByChangeRequestId(String changeRequestId);
    List<DecisionLog> findByMeetingIdOrderByDecidedAtAsc(String meetingId);
}

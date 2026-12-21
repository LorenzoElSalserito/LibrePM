package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ObligationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ObligationRecordRepository extends JpaRepository<ObligationRecord, String> {
    List<ObligationRecord> findByProjectIdOrderByDeadlineAsc(String projectId);

    /** Obligations with a reminder and a deadline, not completed and not yet reminded for that deadline. */
    @Query("select o from ObligationRecord o where o.remindDaysBefore is not null and o.deadline is not null"
            + " and (o.status is null or o.status <> 'COMPLETED')"
            + " and (o.remindedFor is null or o.remindedFor <> o.deadline)")
    List<ObligationRecord> findAwaitingReminder();
}

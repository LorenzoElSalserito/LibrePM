package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.TimeEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TimeEntryRepository extends JpaRepository<TimeEntry, String> {

    @Query("SELECT te FROM TimeEntry te WHERE te.task.id = :taskId AND te.deletedAt IS NULL ORDER BY te.entryDate DESC")
    List<TimeEntry> findActiveByTaskId(@Param("taskId") String taskId);

    @Query("SELECT te FROM TimeEntry te WHERE te.user.id = :userId AND te.deletedAt IS NULL ORDER BY te.entryDate DESC")
    List<TimeEntry> findActiveByUserId(@Param("userId") String userId);

    @Query("SELECT te FROM TimeEntry te JOIN FETCH te.task t WHERE t.project.id = :projectId AND te.deletedAt IS NULL ORDER BY te.entryDate DESC")
    List<TimeEntry> findByProjectId(@Param("projectId") String projectId);

    @Query("SELECT COALESCE(SUM(te.durationMinutes), 0) FROM TimeEntry te WHERE te.task.id = :taskId AND te.deletedAt IS NULL")
    int sumDurationByTaskId(@Param("taskId") String taskId);

    @Query("SELECT COALESCE(SUM(te.durationMinutes), 0) FROM TimeEntry te WHERE te.task.project.id = :projectId AND te.deletedAt IS NULL")
    int sumDurationByProjectId(@Param("projectId") String projectId);

    /** The entries of a project between two days, both included, for the costs report. */
    @Query("SELECT te FROM TimeEntry te WHERE te.task.project.id = :projectId AND te.entryDate >= :from AND te.entryDate <= :to AND te.deletedAt IS NULL")
    List<TimeEntry> findByProjectBetween(@Param("projectId") String projectId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** The entries of the user since a day, for the daily totals. */
    @Query("SELECT te FROM TimeEntry te WHERE te.user.id = :userId AND te.entryDate >= :since AND te.deletedAt IS NULL")
    List<TimeEntry> findByUserSince(@Param("userId") String userId, @Param("since") LocalDate since);

    /** Removes the entries of a task: SQLite runs without foreign keys, so ON DELETE CASCADE never fires. */
    @Modifying
    @Query("DELETE FROM TimeEntry te WHERE te.task.id = :taskId")
    void deleteByTaskId(@Param("taskId") String taskId);

    @Modifying
    @Query("DELETE FROM TimeEntry te WHERE te.task.id IN (SELECT t.id FROM Task t WHERE t.project.id = :projectId)")
    void deleteByProjectId(@Param("projectId") String projectId);
}

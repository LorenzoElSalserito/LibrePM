package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.TaskRelation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskRelationRepository extends JpaRepository<TaskRelation, String> {

    /** Relations of a task whose other side still exists (tasks are soft-deleted). */
    @Query("""
            select r from TaskRelation r
            where (r.source.id = :taskId or r.target.id = :taskId)
              and r.source.deletedAt is null and r.target.deletedAt is null
            order by r.createdAt""")
    List<TaskRelation> findInvolving(@Param("taskId") String taskId);

    boolean existsBySource_IdAndTarget_IdAndType(String sourceId, String targetId, TaskRelation.Type type);
}

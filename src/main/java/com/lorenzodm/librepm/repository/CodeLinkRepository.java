package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.CodeLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CodeLinkRepository extends JpaRepository<CodeLink, String> {
    List<CodeLink> findByTaskIdOrderByOccurredAtDesc(String taskId);

    List<CodeLink> findByRepositoryId(String repositoryId);

    Optional<CodeLink> findByRepositoryIdAndKindAndExternalIdAndTaskId(String repositoryId, CodeLink.Kind kind,
                                                                       String externalId, String taskId);

    long countByRepositoryId(String repositoryId);

    @Modifying
    @Query("delete from CodeLink l where l.repositoryId = :repositoryId")
    int deleteByRepositoryId(@Param("repositoryId") String repositoryId);

    @Modifying
    @Query("delete from CodeLink l where l.taskId = :taskId")
    int deleteByTaskId(@Param("taskId") String taskId);

    @Modifying
    @Query("delete from CodeLink l where l.projectId = :projectId")
    int deleteByProjectId(@Param("projectId") String projectId);
}

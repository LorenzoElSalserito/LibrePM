package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.CodeRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CodeRepositoryRepository extends JpaRepository<CodeRepository, String> {
    List<CodeRepository> findByProjectIdOrderByNameAsc(String projectId);

    @Modifying
    @Query("delete from CodeRepository r where r.projectId = :projectId")
    int deleteByProjectId(@Param("projectId") String projectId);
}

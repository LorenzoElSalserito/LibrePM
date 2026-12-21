package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ImportRecoveryCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImportRecoveryCaseRepository extends JpaRepository<ImportRecoveryCase, String> {
    List<ImportRecoveryCase> findByUserIdAndStatusOrderByCreatedAtAsc(String userId, ImportRecoveryCase.Status status);
    void deleteByProjectId(String projectId);
    void deleteByUserId(String userId);
}

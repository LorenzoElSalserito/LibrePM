package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.SuitePairingCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SuitePairingCodeRepository extends JpaRepository<SuitePairingCode, String> {
    List<SuitePairingCode> findByUsedAtIsNullAndCancelledAtIsNull();
    List<SuitePairingCode> findByCodeHash(String codeHash);
}

package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.IdempotentOperation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotentOperationRepository extends JpaRepository<IdempotentOperation, String> { }

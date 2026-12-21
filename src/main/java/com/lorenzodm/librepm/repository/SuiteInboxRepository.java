package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.SuiteInboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SuiteInboxRepository extends JpaRepository<SuiteInboxEvent, String> {
}

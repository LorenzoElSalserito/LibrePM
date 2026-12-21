package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.SuiteLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SuiteLinkRepository extends JpaRepository<SuiteLink, String> {
    Optional<SuiteLink> findByAppAndRefTypeAndRefId(String app, String refType, String refId);
    List<SuiteLink> findByAppOrderByLabelAsc(String app);
    List<SuiteLink> findByLocalTypeAndLocalIdOrderByLabelAsc(String localType, String localId);
}

package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.WikiPageRevision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WikiPageRevisionRepository extends JpaRepository<WikiPageRevision, String> {
    List<WikiPageRevision> findByPageIdOrderByNumberDesc(String pageId);

    Optional<WikiPageRevision> findByPageIdAndNumber(String pageId, int number);

    void deleteByPageId(String pageId);
}

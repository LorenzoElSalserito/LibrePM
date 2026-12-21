package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.WikiPage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WikiPageRepository extends JpaRepository<WikiPage, String> {
    List<WikiPage> findByProjectIdOrderByPositionAsc(String projectId);
}

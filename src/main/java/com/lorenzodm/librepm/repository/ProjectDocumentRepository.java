package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.ProjectDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectDocumentRepository extends JpaRepository<ProjectDocument, String> {
    List<ProjectDocument> findByProjectIdOrderByTitleAsc(String projectId);
}

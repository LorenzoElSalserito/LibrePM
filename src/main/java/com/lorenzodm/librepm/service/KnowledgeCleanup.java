package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.core.entity.WikiPage;
import com.lorenzodm.librepm.repository.ProjectDocumentRepository;
import com.lorenzodm.librepm.repository.WikiPageRepository;
import com.lorenzodm.librepm.repository.WikiPageRevisionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Removes a project's wiki, with every version, and its document register (SQLite runs without foreign keys). */
@Component
@Transactional
public class KnowledgeCleanup {

    private final WikiPageRepository pages;
    private final WikiPageRevisionRepository revisions;
    private final ProjectDocumentRepository documents;

    public KnowledgeCleanup(WikiPageRepository pages, WikiPageRevisionRepository revisions, ProjectDocumentRepository documents) {
        this.pages = pages;
        this.revisions = revisions;
        this.documents = documents;
    }

    public void deleteProjectRecords(String projectId) {
        for (WikiPage page : pages.findByProjectIdOrderByPositionAsc(projectId)) revisions.deleteByPageId(page.getId());
        pages.deleteAll(pages.findByProjectIdOrderByPositionAsc(projectId));
        documents.deleteAll(documents.findByProjectIdOrderByTitleAsc(projectId));
    }
}

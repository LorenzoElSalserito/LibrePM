package com.lorenzodm.librepm.core.entity;

/** The closed vocabularies of the project wiki and document register: anything else in a request is refused. */
public final class KnowledgeVocabulary {

    private KnowledgeVocabulary() {
    }

    /** What a project document is. */
    public enum DocumentType { PLAN, REPORT, CONTRACT, DELIVERABLE, POLICY, MINUTES, OTHER }

    /** Where a document stands: only an approved one satisfies a grant requirement; a superseded one stays on record. */
    public enum DocumentStatus { DRAFT, IN_REVIEW, APPROVED, SUPERSEDED }
}

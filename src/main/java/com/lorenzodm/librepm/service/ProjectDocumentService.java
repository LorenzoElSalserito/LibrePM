package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.CallRequirement;
import com.lorenzodm.librepm.core.entity.KnowledgeVocabulary.DocumentStatus;
import com.lorenzodm.librepm.core.entity.KnowledgeVocabulary.DocumentType;
import com.lorenzodm.librepm.core.entity.ProjectDocument;
import com.lorenzodm.librepm.repository.CallRequirementRepository;
import com.lorenzodm.librepm.repository.GrantCallRepository;
import com.lorenzodm.librepm.repository.ProjectDocumentRepository;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The register of project documents. A document linked to a requirement of a grant call of the project satisfies it
 * once approved; leaving the approved state does not untick it, so a requirement ticked by hand stays as it was.
 */
@Service
@Transactional
public class ProjectDocumentService {

    private final ProjectDocumentRepository documents;
    private final CallRequirementRepository requirements;
    private final GrantCallRepository calls;
    private final ProjectAccess access;

    public ProjectDocumentService(ProjectDocumentRepository documents, CallRequirementRepository requirements,
                                  GrantCallRepository calls, ProjectAccess access) {
        this.documents = documents;
        this.requirements = requirements;
        this.calls = calls;
        this.access = access;
    }

    public List<ProjectDocument> list(String projectId) {
        return documents.findByProjectIdOrderByTitleAsc(projectId);
    }

    public ProjectDocument document(String projectId, String documentId) {
        return documents.findById(documentId).filter(d -> projectId.equals(d.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Document not found in project"));
    }

    /** Whether the change would tick a grant requirement: the caller then also needs GRANT_WRITE. */
    public boolean touchesRequirement(String projectId, String documentId, Map<String, Object> body) {
        ProjectDocument current = documentId == null ? null : document(projectId, documentId);
        String requirement = body.containsKey("requirementId") ? blankToNull(body.get("requirementId"))
                : current == null ? null : current.getRequirementId();
        String status = body.containsKey("status") ? String.valueOf(body.get("status")) : current == null ? null : current.getStatus();
        boolean linking = body.containsKey("requirementId") && requirement != null
                && (current == null || !requirement.equals(current.getRequirementId()));
        // Approving ticks the requirement; an edit of a document already approved ticks nothing new.
        boolean approving = requirement != null && DocumentStatus.APPROVED.name().equals(status)
                && (current == null || !DocumentStatus.APPROVED.name().equals(current.getStatus()));
        return linking || approving;
    }

    public ProjectDocument create(String actor, String projectId, Map<String, Object> body) {
        ProjectDocument document = new ProjectDocument();
        document.setProjectId(projectId);
        document.setCreatedBy(actor);
        apply(document, projectId, body, true);
        return documents.save(document);
    }

    public ProjectDocument update(String projectId, String documentId, Map<String, Object> body) {
        ProjectDocument document = document(projectId, documentId);
        apply(document, projectId, body, false);
        document.setUpdatedAt(Instant.now());
        return documents.save(document);
    }

    public void delete(String projectId, String documentId) {
        documents.delete(document(projectId, documentId));
    }

    /** The requirement a document points to, if it still exists in a call of the project. */
    public Optional<CallRequirement> requirement(ProjectDocument document) {
        if (document.getRequirementId() == null) return Optional.empty();
        return requirements.findById(document.getRequirementId()).filter(r -> inProject(r, document.getProjectId()));
    }

    private void apply(ProjectDocument document, String projectId, Map<String, Object> body, boolean creating) {
        boolean wasApproved = !creating && DocumentStatus.APPROVED.name().equals(document.getStatus());
        String linked = document.getRequirementId();
        if (creating || body.containsKey("title")) {
            document.setTitle(RequestValues.limited(RequestValues.text(body.get("title"), "title").strip(), "title", 255));
        }
        if (body.containsKey("docType")) document.setDocType(RequestValues.choice(DocumentType.class, body.get("docType")).name());
        if (body.containsKey("status")) document.setStatus(RequestValues.choice(DocumentStatus.class, body.get("status")).name());
        if (body.containsKey("versionLabel")) {
            document.setVersionLabel(RequestValues.limited(RequestValues.optionalText(body.get("versionLabel"), "versionLabel"), "versionLabel", 50));
        }
        if (body.containsKey("ownerId")) document.setOwnerId(access.memberId(body.get("ownerId"), projectId));
        if (body.containsKey("dueDate")) document.setDueDate(RequestValues.optionalDate(blankToNull(body.get("dueDate"))));
        if (body.containsKey("assetId")) document.setAssetId(access.assetId(body.get("assetId"), projectId));
        if (body.containsKey("requirementId")) document.setRequirementId(requirementId(body.get("requirementId"), projectId));
        if (body.containsKey("description")) {
            document.setDescription(RequestValues.limited(RequestValues.optionalText(body.get("description"), "description"), "description", 100_000));
        }
        // Only becoming approved, or an approved document linked to another requirement, ticks it: editing an approved
        // document leaves a requirement unticked by hand as it is.
        boolean approved = DocumentStatus.APPROVED.name().equals(document.getStatus());
        boolean newLink = document.getRequirementId() != null && !document.getRequirementId().equals(linked);
        if (approved && (!wasApproved || newLink)) satisfy(document);
    }

    private void satisfy(ProjectDocument document) {
        requirement(document).filter(r -> !Boolean.TRUE.equals(r.getIsMet())).ifPresent(r -> {
            r.setIsMet(true);
            if (r.getEvidenceNote() == null || r.getEvidenceNote().isBlank()) r.setEvidenceNote(document.getTitle());
            requirements.save(r);
        });
    }

    private String requirementId(Object value, String projectId) {
        String id = blankToNull(value);
        if (id == null) return null;
        return requirements.findById(id).filter(r -> inProject(r, projectId)).map(CallRequirement::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Requirement not found in project"));
    }

    private boolean inProject(CallRequirement requirement, String projectId) {
        return requirement.getCallId() != null
                && calls.findById(requirement.getCallId()).map(c -> projectId.equals(c.getProjectId())).orElse(false);
    }

    private static String blankToNull(Object value) {
        if (value == null || value instanceof String text && text.isBlank()) return null;
        return RequestValues.text(value, "requirementId");
    }
}

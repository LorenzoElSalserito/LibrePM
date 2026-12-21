package com.lorenzodm.librepm.service;

import static com.lorenzodm.librepm.service.TransferValues.instant;
import static com.lorenzodm.librepm.service.TransferValues.date;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.core.entity.KnowledgeVocabulary.DocumentStatus;
import com.lorenzodm.librepm.core.entity.KnowledgeVocabulary.DocumentType;
import com.lorenzodm.librepm.core.entity.ProjectDocument;
import com.lorenzodm.librepm.core.entity.WikiPage;
import com.lorenzodm.librepm.core.entity.WikiPageRevision;
import com.lorenzodm.librepm.repository.ProjectDocumentRepository;
import com.lorenzodm.librepm.repository.WikiPageRepository;
import com.lorenzodm.librepm.repository.WikiPageRevisionRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * The wiki, with every version of each page, and the document register in the workspace export. Files stay on the
 * computer they were uploaded to, and people of another workspace are not carried over: a document comes back without
 * its file and owner, with its grant requirement when that comes in the same file. Import is tolerant: what cannot be
 * read is skipped with a warning.
 */
@Component
public class KnowledgeTransfer {

    private final WikiPageRepository pages;
    private final WikiPageRevisionRepository revisions;
    private final ProjectDocumentRepository documents;

    public KnowledgeTransfer(WikiPageRepository pages, WikiPageRevisionRepository revisions, ProjectDocumentRepository documents) {
        this.pages = pages;
        this.revisions = revisions;
        this.documents = documents;
    }

    public Map<String, Object> export(String projectId) {
        List<Map<String, Object>> wiki = new ArrayList<>();
        for (WikiPage page : pages.findByProjectIdOrderByPositionAsc(projectId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ref", page.getId());
            m.put("parentRef", page.getParentId());
            m.put("title", page.getTitle());
            m.put("position", page.getPosition());
            m.put("revisions", revisions.findByPageIdOrderByNumberDesc(page.getId()).reversed().stream().map(r -> {
                Map<String, Object> rm = new LinkedHashMap<>();
                rm.put("number", r.getNumber());
                rm.put("title", r.getTitle());
                rm.put("content", r.getContent());
                rm.put("createdAt", r.getCreatedAt() == null ? null : r.getCreatedAt().toString());
                return rm;
            }).toList());
            wiki.add(m);
        }
        List<Map<String, Object>> register = new ArrayList<>();
        for (ProjectDocument d : documents.findByProjectIdOrderByTitleAsc(projectId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", d.getTitle());
            m.put("docType", d.getDocType());
            m.put("status", d.getStatus());
            m.put("versionLabel", d.getVersionLabel());
            m.put("dueDate", d.getDueDate() == null ? null : d.getDueDate().toString());
            m.put("description", d.getDescription());
            m.put("requirementRef", d.getRequirementId());
            register.add(m);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        if (!wiki.isEmpty()) out.put("wiki", wiki);
        if (!register.isEmpty()) out.put("documents", register);
        return out;
    }

    public void importInto(String userId, String projectId, JsonNode knowledge, Map<String, String> requirementIds, List<String> warnings) {
        if (knowledge == null || !knowledge.isObject()) return;
        Map<String, WikiPage> byRef = new LinkedHashMap<>();
        Map<String, String> parentRefs = new HashMap<>();
        for (JsonNode node : iterable(knowledge.get("wiki"))) {
            List<JsonNode> versions = new ArrayList<>();
            for (JsonNode rn : iterable(node.get("revisions"))) {
                if (text(rn, "title") != null) versions.add(rn);
            }
            if (versions.isEmpty()) {
                warnings.add("A wiki page without a title was skipped");
                continue;
            }
            JsonNode latest = versions.getLast();
            WikiPage page = new WikiPage();
            page.setProjectId(projectId);
            page.setTitle(limit(text(latest, "title"), WikiService.MAX_TITLE));
            page.setContent(limit(text(latest, "content"), WikiService.MAX_CONTENT));
            page.setPosition(Math.max(0, node.path("position").asInt(0)));
            page.setRevision(versions.size());
            page.setCreatedBy(userId);
            page.setUpdatedBy(userId);
            page = pages.save(page);
            int number = 1;
            for (JsonNode rn : versions) {
                WikiPageRevision revision = new WikiPageRevision();
                revision.setPageId(page.getId());
                revision.setNumber(number++);
                revision.setTitle(limit(text(rn, "title"), WikiService.MAX_TITLE));
                revision.setContent(limit(text(rn, "content"), WikiService.MAX_CONTENT));
                revision.setCreatedAt(Objects.requireNonNullElse(instant(text(rn, "createdAt")), Instant.now()));
                revisions.save(revision);
            }
            String ref = text(node, "ref");
            if (ref != null) {
                byRef.put(ref, page);
                if (text(node, "parentRef") != null) parentRefs.put(ref, text(node, "parentRef"));
            }
        }
        // Parents once every page exists, so the file order does not matter; a parent missing or in a loop leaves the page at the top.
        parentRefs.forEach((ref, parentRef) -> {
            WikiPage parent = byRef.get(parentRef);
            if (parent == null || reaches(parentRef, ref, parentRefs)) return;
            WikiPage page = byRef.get(ref);
            page.setParentId(parent.getId());
            pages.save(page);
        });
        for (JsonNode node : iterable(knowledge.get("documents"))) {
            String title = text(node, "title");
            if (title == null) {
                warnings.add("A document without a title was skipped");
                continue;
            }
            ProjectDocument d = new ProjectDocument();
            d.setProjectId(projectId);
            d.setTitle(limit(title, 255));
            d.setDocType(Objects.requireNonNullElse(choice(DocumentType.class, text(node, "docType")), DocumentType.OTHER.name()));
            d.setStatus(Objects.requireNonNullElse(choice(DocumentStatus.class, text(node, "status")), DocumentStatus.DRAFT.name()));
            d.setVersionLabel(limit(text(node, "versionLabel"), 50));
            d.setDueDate(date(text(node, "dueDate")));
            d.setDescription(text(node, "description"));
            d.setRequirementId(requirementIds.get(text(node, "requirementRef")));
            d.setCreatedBy(userId);
            documents.save(d);
        }
    }

    /** Whether following parents from {@code start} comes back to {@code target}. */
    private static boolean reaches(String start, String target, Map<String, String> parentRefs) {
        Set<String> seen = new HashSet<>();
        for (String step = start; step != null && seen.add(step); step = parentRefs.get(step)) {
            if (step.equals(target)) return true;
        }
        return false;
    }

    private static Iterable<JsonNode> iterable(JsonNode node) {
        return node != null && node.isArray() ? node : List.of();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() || value.asText().isBlank() ? null : value.asText();
    }

    private static String limit(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private static <E extends Enum<E>> String choice(Class<E> type, String value) {
        if (value == null) return null;
        try {
            return Enum.valueOf(type, value).name();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

}

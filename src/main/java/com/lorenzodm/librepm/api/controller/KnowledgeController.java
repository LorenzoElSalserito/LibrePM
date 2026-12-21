package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.ProjectDocument;
import com.lorenzodm.librepm.core.entity.Watcher;
import com.lorenzodm.librepm.core.entity.WikiPage;
import com.lorenzodm.librepm.core.entity.WikiPageRevision;
import com.lorenzodm.librepm.repository.AssetRepository;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.security.ChecksOwnPermissions;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.MeetingService;
import com.lorenzodm.librepm.service.MentionService;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.ProjectDocumentService;
import com.lorenzodm.librepm.service.WatcherService;
import com.lorenzodm.librepm.service.WikiService;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * The knowledge of a project: its wiki with every version, and its register of documents. Reading needs
 * KNOWLEDGE_READ, every change KNOWLEDGE_WRITE; a document change that ticks a grant requirement also GRANT_WRITE.
 */
@RestController
@Transactional
@ChecksOwnPermissions(reads = true)
@RequestMapping("/api/projects/{projectId}")
public class KnowledgeController {

    private static final String READ = "KNOWLEDGE_READ";
    private static final String WRITE = "KNOWLEDGE_WRITE";

    private final WikiService wiki;
    private final ProjectDocumentService documents;
    private final ProjectAccess access;
    private final UserRepository users;
    private final AssetRepository assets;
    private final MentionService mentions;
    private final WatcherService watchers;

    public KnowledgeController(WikiService wiki, ProjectDocumentService documents, ProjectAccess access,
                               UserRepository users, AssetRepository assets, MentionService mentions,
                               WatcherService watchers) {
        this.mentions = mentions;
        this.watchers = watchers;
        this.wiki = wiki;
        this.documents = documents;
        this.access = access;
        this.users = users;
        this.assets = assets;
    }

    // =========== WIKI ===========

    @GetMapping("/wiki")
    public List<Map<String, Object>> pages(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        return wiki.list(projectId).stream().map(this::summary).toList();
    }

    @PostMapping("/wiki")
    public Map<String, Object> createPage(@CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        WikiPage page = wiki.create(actor, projectId, body);
        notifyMentioned(actor, projectId, page, null);
        return detail(page);
    }

    @GetMapping("/wiki/{pageId}")
    public Map<String, Object> page(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pageId) {
        access.require(actor, projectId, READ);
        return detail(wiki.page(projectId, pageId));
    }

    @PutMapping("/wiki/{pageId}")
    public Map<String, Object> updatePage(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pageId,
                                          @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        String previous = wiki.page(projectId, pageId).getContent();
        return detail(pageChanged(actor, projectId, wiki.update(actor, projectId, pageId, body), previous));
    }

    @DeleteMapping("/wiki/{pageId}")
    public ResponseEntity<Void> deletePage(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pageId) {
        access.require(actor, projectId, WRITE);
        wiki.delete(projectId, pageId);
        watchers.deleted(Watcher.Kind.WIKI_PAGE, pageId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/wiki/{pageId}/revisions")
    public List<Map<String, Object>> revisions(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pageId) {
        access.require(actor, projectId, READ);
        return wiki.revisions(projectId, pageId).stream().map(this::revision).toList();
    }

    /** The lines of version {@code to} against version {@code from}, kept, removed or added. */
    @GetMapping("/wiki/{pageId}/compare")
    public List<Map<String, String>> compare(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pageId,
                                             @RequestParam int from, @RequestParam int to) {
        access.require(actor, projectId, READ);
        return wiki.compare(projectId, pageId, from, to);
    }

    /** A former version comes back as a new one; {@code baseRevision} is the version on screen. */
    @PostMapping("/wiki/{pageId}/revisions/{number}/restore")
    public Map<String, Object> restore(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String pageId,
                                       @PathVariable int number, @RequestBody Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        String previous = wiki.page(projectId, pageId).getContent();
        WikiPage page = wiki.restore(actor, projectId, pageId, number, RequestValues.integer(body.get("baseRevision"), "baseRevision"));
        return detail(pageChanged(actor, projectId, page, previous));
    }

    // =========== DOCUMENTS ===========

    @GetMapping("/documents")
    public List<Map<String, Object>> documents(@CurrentUser String actor, @PathVariable String projectId) {
        access.require(actor, projectId, READ);
        return documents.list(projectId).stream().map(this::document).toList();
    }

    @PostMapping("/documents")
    public Map<String, Object> createDocument(@CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        requireDocumentWrite(actor, projectId, null, body);
        return document(documents.create(actor, projectId, body));
    }

    @PutMapping("/documents/{documentId}")
    public Map<String, Object> updateDocument(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String documentId,
                                              @RequestBody Map<String, Object> body) {
        requireDocumentWrite(actor, projectId, documentId, body);
        ProjectDocument document = documents.update(projectId, documentId, body);
        watchers.changed(actor, projectId, Watcher.Kind.DOCUMENT, documentId, document.getTitle());
        return document(document);
    }

    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String documentId) {
        access.require(actor, projectId, WRITE);
        documents.delete(projectId, documentId);
        watchers.deleted(Watcher.Kind.DOCUMENT, documentId);
        return ResponseEntity.noContent().build();
    }

    /** A saved or restored page: who follows it hears of it, and who is newly named in it too. */
    private WikiPage pageChanged(String actor, String projectId, WikiPage page, String previousContent) {
        watchers.changed(actor, projectId, Watcher.Kind.WIKI_PAGE, page.getId(), page.getTitle());
        notifyMentioned(actor, projectId, page, previousContent);
        return page;
    }

    private void notifyMentioned(String actor, String projectId, WikiPage page, String previousContent) {
        mentions.notifyMentioned(page.getContent(), previousContent, actor, projectId, "WIKI_PAGE", page.getId(),
                page.getTitle(), person -> access.has(person, projectId, READ));
    }

    /** A document that ticks a grant requirement changes the grant too: that also needs GRANT_WRITE. */
    private void requireDocumentWrite(String actor, String projectId, String documentId, Map<String, Object> body) {
        access.require(actor, projectId, WRITE);
        if (documents.touchesRequirement(projectId, documentId, body)) access.require(actor, projectId, "GRANT_WRITE");
    }

    // =========== MAPS ===========

    private Map<String, Object> summary(WikiPage page) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", page.getId());
        m.put("parentId", page.getParentId());
        m.put("title", page.getTitle());
        m.put("position", page.getPosition());
        m.put("revision", page.getRevision());
        m.put("updatedAt", page.getUpdatedAt() == null ? null : page.getUpdatedAt().toString());
        m.put("updatedBy", name(page.getUpdatedBy()));
        return m;
    }

    private Map<String, Object> detail(WikiPage page) {
        Map<String, Object> m = summary(page);
        m.put("content", page.getContent());
        return m;
    }

    private Map<String, Object> revision(WikiPageRevision revision) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("number", revision.getNumber());
        m.put("title", revision.getTitle());
        m.put("author", name(revision.getAuthorId()));
        m.put("createdAt", revision.getCreatedAt() == null ? null : revision.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> document(ProjectDocument document) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", document.getId());
        m.put("title", document.getTitle());
        m.put("docType", document.getDocType());
        m.put("status", document.getStatus());
        m.put("versionLabel", document.getVersionLabel());
        m.put("ownerId", document.getOwnerId());
        m.put("owner", name(document.getOwnerId()));
        m.put("dueDate", document.getDueDate() == null ? null : document.getDueDate().toString());
        m.put("description", document.getDescription());
        // A file or requirement removed meanwhile (SQLite runs without foreign keys) reads as none.
        var asset = document.getAssetId() == null ? null : assets.findById(document.getAssetId()).orElse(null);
        m.put("assetId", asset == null ? null : asset.getId());
        m.put("fileName", asset == null ? null : asset.getFileName());
        var requirement = documents.requirement(document).orElse(null);
        m.put("requirementId", requirement == null ? null : requirement.getId());
        m.put("requirement", requirement == null ? null : requirement.getDescription());
        m.put("requirementMet", requirement == null ? null : Boolean.TRUE.equals(requirement.getIsMet()));
        m.put("updatedAt", document.getUpdatedAt() == null ? null : document.getUpdatedAt().toString());
        return m;
    }

    private String name(String userId) {
        if (userId == null) return null;
        return users.findById(userId).map(MeetingService::personName).orElse(null);
    }
}

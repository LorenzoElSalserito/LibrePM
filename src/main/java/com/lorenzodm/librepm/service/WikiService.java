package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.WikiPage;
import com.lorenzodm.librepm.core.entity.WikiPageRevision;
import com.lorenzodm.librepm.repository.WikiPageRepository;
import com.lorenzodm.librepm.repository.WikiPageRevisionRepository;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * The wiki of a project: pages in a tree, each save a new numbered version. A save names the version it started from,
 * so two people editing the same page do not overwrite each other: the later save gets 409.
 */
@Service
@Transactional
public class WikiService {

    public static final int MAX_TITLE = 255;
    public static final int MAX_CONTENT = 1_000_000;

    private final WikiPageRepository pages;
    private final WikiPageRevisionRepository revisions;

    public WikiService(WikiPageRepository pages, WikiPageRevisionRepository revisions) {
        this.pages = pages;
        this.revisions = revisions;
    }

    public List<WikiPage> list(String projectId) {
        return pages.findByProjectIdOrderByPositionAsc(projectId);
    }

    public WikiPage page(String projectId, String pageId) {
        return pages.findById(pageId).filter(p -> projectId.equals(p.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Page not found in project"));
    }

    public WikiPage create(String actor, String projectId, Map<String, Object> body) {
        WikiPage page = new WikiPage();
        page.setProjectId(projectId);
        page.setTitle(title(body.get("title")));
        page.setContent(content(body.get("content")));
        page.setParentId(parent(projectId, null, body.get("parentId")));
        page.setPosition(siblings(projectId, page.getParentId()).size());
        page.setCreatedBy(actor);
        page.setUpdatedBy(actor);
        page = pages.save(page);
        record(page, actor);
        return page;
    }

    /**
     * Title and content make a new version and need {@code baseRevision}, the version the change started from; place in
     * the tree (parent, position) changes without a new version.
     */
    public WikiPage update(String actor, String projectId, String pageId, Map<String, Object> body) {
        WikiPage page = page(projectId, pageId);
        boolean text = body.containsKey("title") || body.containsKey("content");
        if (text) {
            int base = RequestValues.integer(body.get("baseRevision"), "baseRevision");
            if (base != page.getRevision()) {
                throw new ConflictException("The page changed since version " + base + ": it is now at version " + page.getRevision());
            }
            String newTitle = body.containsKey("title") ? title(body.get("title")) : page.getTitle();
            String newContent = body.containsKey("content") ? content(body.get("content")) : page.getContent();
            if (!Objects.equals(newTitle, page.getTitle()) || !Objects.equals(newContent, page.getContent())) {
                page.setTitle(newTitle);
                page.setContent(newContent);
                page.setRevision(page.getRevision() + 1);
                page.setUpdatedBy(actor);
                page.setUpdatedAt(Instant.now());
                record(page, actor);
            }
        }
        if (body.containsKey("parentId")) {
            String parentId = parent(projectId, page.getId(), body.get("parentId"));
            if (!Objects.equals(parentId, page.getParentId())) {
                String oldParent = page.getParentId();
                page.setParentId(parentId);
                page.setPosition(siblings(projectId, parentId).size());
                reindex(projectId, oldParent, null);
            }
        }
        if (body.containsKey("position")) {
            List<WikiPage> order = new ArrayList<>(siblings(projectId, page.getParentId()));
            order.removeIf(p -> p.getId().equals(page.getId()));
            int position = Math.max(0, Math.min(RequestValues.integer(body.get("position"), "position"), order.size()));
            order.add(position, page);
            for (int i = 0; i < order.size(); i++) order.get(i).setPosition(i);
        }
        return pages.save(page);
    }

    /** A deleted page takes its versions with it; its subpages move up to its parent. */
    public void delete(String projectId, String pageId) {
        WikiPage page = page(projectId, pageId);
        List<WikiPage> children = siblings(projectId, page.getId());
        int next = siblings(projectId, page.getParentId()).size();
        for (WikiPage child : children) {
            child.setParentId(page.getParentId());
            child.setPosition(next++);
        }
        revisions.deleteByPageId(page.getId());
        pages.delete(page);
        reindex(projectId, page.getParentId(), page.getId());
    }

    public List<WikiPageRevision> revisions(String projectId, String pageId) {
        return revisions.findByPageIdOrderByNumberDesc(page(projectId, pageId).getId());
    }

    private WikiPageRevision revision(String projectId, String pageId, int number) {
        page(projectId, pageId);
        return revisions.findByPageIdAndNumber(pageId, number)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found for page"));
    }

    /** A former version comes back as a new one, so nothing of the history is lost. */
    public WikiPage restore(String actor, String projectId, String pageId, int number, int baseRevision) {
        WikiPageRevision former = revision(projectId, pageId, number);
        Map<String, Object> body = new HashMap<>();
        body.put("title", former.getTitle());
        body.put("content", former.getContent());
        body.put("baseRevision", baseRevision);
        return update(actor, projectId, pageId, body);
    }

    /** Above this many changed lines on each side the comparison is refused rather than slowing the server down. */
    static final int MAX_DIFF_LINES = 2_000;

    /**
     * The lines of {@code from} and {@code to}, each kept, removed or added, in the order of a line-by-line comparison.
     * Lines equal at the start and at the end are kept as they are; only the part between is compared.
     */
    public static List<Map<String, String>> diff(String from, String to) {
        String[] a = lines(from);
        String[] b = lines(to);
        int start = 0;
        while (start < a.length && start < b.length && a[start].equals(b[start])) start++;
        int endA = a.length;
        int endB = b.length;
        while (endA > start && endB > start && a[endA - 1].equals(b[endB - 1])) {
            endA--;
            endB--;
        }
        if (endA - start > MAX_DIFF_LINES || endB - start > MAX_DIFF_LINES) {
            throw new BadRequestException("These versions differ in too many lines to compare line by line");
        }
        List<Map<String, String>> out = new ArrayList<>();
        for (int k = 0; k < start; k++) out.add(Map.of("type", "same", "text", a[k]));
        int n = endA - start;
        int m = endB - start;
        int[][] common = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                common[i][j] = a[start + i].equals(b[start + j]) ? common[i + 1][j + 1] + 1 : Math.max(common[i + 1][j], common[i][j + 1]);
            }
        }
        int i = 0;
        int j = 0;
        while (i < n || j < m) {
            if (i < n && j < m && a[start + i].equals(b[start + j])) {
                out.add(Map.of("type", "same", "text", a[start + i++]));
                j++;
            } else if (i < n && (j == m || common[i + 1][j] >= common[i][j + 1])) {
                out.add(Map.of("type", "removed", "text", a[start + i++]));
            } else {
                out.add(Map.of("type", "added", "text", b[start + j++]));
            }
        }
        for (int k = endA; k < a.length; k++) out.add(Map.of("type", "same", "text", a[k]));
        return out;
    }

    public List<Map<String, String>> compare(String projectId, String pageId, int from, int to) {
        return diff(revision(projectId, pageId, from).getContent(), revision(projectId, pageId, to).getContent());
    }

    private static String[] lines(String text) {
        return text == null || text.isEmpty() ? new String[0] : text.split("\\R", -1);
    }

    private void record(WikiPage page, String actor) {
        WikiPageRevision revision = new WikiPageRevision();
        revision.setPageId(page.getId());
        revision.setNumber(page.getRevision());
        revision.setTitle(page.getTitle());
        revision.setContent(page.getContent());
        revision.setAuthorId(actor);
        revisions.save(revision);
    }

    /** A parent of the same project, and never the page itself or one of its subpages. */
    private String parent(String projectId, String pageId, Object value) {
        if (value == null || value instanceof String text && text.isBlank()) return null;
        String parentId = RequestValues.text(value, "parentId");
        WikiPage parent = page(projectId, parentId);
        for (WikiPage step = parent; step != null; step = step.getParentId() == null ? null : pages.findById(step.getParentId()).orElse(null)) {
            if (step.getId().equals(pageId)) throw new BadRequestException("A page cannot be placed under itself or one of its subpages");
        }
        return parent.getId();
    }

    private List<WikiPage> siblings(String projectId, String parentId) {
        return list(projectId).stream().filter(p -> Objects.equals(parentId, p.getParentId())).toList();
    }

    private void reindex(String projectId, String parentId, String without) {
        int i = 0;
        for (WikiPage sibling : siblings(projectId, parentId)) {
            if (sibling.getId().equals(without)) continue;
            sibling.setPosition(i++);
        }
    }

    private static String title(Object value) {
        return RequestValues.limited(RequestValues.text(value, "title").strip(), "title", MAX_TITLE);
    }

    private static String content(Object value) {
        return RequestValues.limited(RequestValues.optionalText(value, "content"), "content", MAX_CONTENT);
    }
}

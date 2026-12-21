package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.core.entity.GrantCall;
import com.lorenzodm.librepm.core.entity.Meeting;
import com.lorenzodm.librepm.core.entity.Note;
import com.lorenzodm.librepm.core.entity.ProjectDocument;
import com.lorenzodm.librepm.core.entity.Stakeholder;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.WikiPage;
import com.lorenzodm.librepm.repository.NoteRepository;
import com.lorenzodm.librepm.service.NoteVisibility;
import com.lorenzodm.librepm.service.PermissionChecker;
import com.lorenzodm.librepm.service.SearchService;
import com.lorenzodm.librepm.util.TextFold;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Search across what the user reads in their projects: notes, tasks, wiki pages, documents, meetings, grant calls and
 * stakeholders, each kind only in the projects where the user holds its reading permission.
 * <p>
 * Notes and tasks use the FTS5 indexes on SQLite (ranked, prefix match on every word), completed by the substring match
 * below for letters FTS5 does not fold. Every other kind, and notes and tasks on MariaDB, match every word as a substring
 * of the title or text regardless of case and accents ({@link TextFold}), with the LIKE wildcards of the user's text
 * escaped. Results are capped at {@link #MAX_LIMIT} per type.
 */
@Service
@Transactional(readOnly = true)
public class SearchServiceImpl implements SearchService {

    static final int MAX_LIMIT = 100;

    private final EntityManager em;
    private final PermissionChecker permissions;
    private final NoteRepository notes;
    private final NoteVisibility visibility;
    private final boolean sqlite;

    public SearchServiceImpl(EntityManager em, PermissionChecker permissions, NoteRepository notes, NoteVisibility visibility,
                             @Value("${spring.datasource.url:}") String datasourceUrl) {
        this.em = em;
        this.permissions = permissions;
        this.notes = notes;
        this.visibility = visibility;
        this.sqlite = datasourceUrl != null && datasourceUrl.startsWith("jdbc:sqlite:");
    }

    @Override
    public Map<String, List<Map<String, Object>>> search(String userId, String query, List<String> entityTypes, String projectId, int limit) {
        List<String> terms = terms(query);
        if (terms.isEmpty()) return Map.of();

        // Only projects whose content the caller reads: a role without PROJECT_READ finds nothing of them.
        List<String> readable = List.copyOf(permissions.readableProjects(userId));
        List<String> projectIds = projectId == null || projectId.isBlank() ? readable
                : readable.contains(projectId) ? List.of(projectId) : List.of();
        if (projectIds.isEmpty()) return Map.of();

        int max = Math.max(1, Math.min(MAX_LIMIT, limit));
        boolean all = entityTypes == null || entityTypes.isEmpty();
        Map<String, List<Map<String, Object>>> results = new LinkedHashMap<>();
        if (all || entityTypes.contains("notes")) {
            // Notes open to every reader of the project, and those with a narrower audience that include the caller.
            List<String> narrower = notes.findByProjectIdInAndVisibilityNotAndDeletedAtIsNull(projectIds, Note.Visibility.ALL).stream()
                    .filter(visibility.readableBy(userId)).map(Note::getId).toList();
            results.put("notes", sqlite
                    ? completed(notesFts(terms, projectIds, narrower, max), () -> notesLike(terms, projectIds, narrower, max), max)
                    : notesLike(terms, projectIds, narrower, max));
        }
        if (all || entityTypes.contains("tasks")) {
            results.put("tasks", sqlite
                    ? completed(tasksFts(terms, projectIds, max), () -> tasksLike(terms, projectIds, max), max)
                    : tasksLike(terms, projectIds, max));
        }
        if (all || entityTypes.contains("wiki")) {
            results.put("wiki", like(WikiPage.class, "e.updatedAt desc", terms, granting(userId, projectIds, "KNOWLEDGE_READ"), max,
                    page -> result("WIKI_PAGE", page.getId(), page.getTitle(), page.getContent(), page.getProjectId()), "e.title", "e.content"));
        }
        if (all || entityTypes.contains("documents")) {
            results.put("documents", like(ProjectDocument.class, "e.updatedAt desc", terms, granting(userId, projectIds, "KNOWLEDGE_READ"), max,
                    document -> with(result("DOCUMENT", document.getId(), document.getTitle(), document.getDescription(),
                            document.getProjectId()), "status", document.getStatus()), "e.title", "e.description"));
        }
        if (all || entityTypes.contains("meetings")) {
            results.put("meetings", like(Meeting.class, "e.startsAt desc", terms, granting(userId, projectIds, "MEETING_READ"), max,
                    meeting -> with(result("MEETING", meeting.getId(), meeting.getTitle(), meeting.getDescription(),
                            meeting.getProjectId()), "startsAt", String.valueOf(meeting.getStartsAt())), "e.title", "e.description", "e.minutes"));
        }
        if (all || entityTypes.contains("grants")) {
            results.put("grants", like(GrantCall.class, "e.updatedAt desc", terms, granting(userId, projectIds, "GRANT_READ"), max,
                    call -> with(result("GRANT_CALL", call.getId(), call.getTitle(), call.getDescription(), call.getProjectId()),
                            "deadline", call.getDeadline() == null ? null : call.getDeadline().toString()), "e.title", "e.description", "e.issuer"));
        }
        if (all || entityTypes.contains("stakeholders")) {
            results.put("stakeholders", like(Stakeholder.class, "e.name asc", terms, granting(userId, projectIds, "STAKEHOLDER_READ"), max,
                    person -> result("STAKEHOLDER", person.getId(), person.getName(), person.getOrganization(), person.getProjectId()),
                    "e.name", "e.organization", "e.roleDescription"));
        }
        return results;
    }

    /** The projects among {@code projectIds} where the user also holds {@code permission} (its module open). */
    private List<String> granting(String userId, List<String> projectIds, String permission) {
        return projectIds.stream().filter(id -> permissions.hasPermission(userId, id, permission)).toList();
    }

    /** Every word in one of {@code fields} of an entity with a {@code projectId}, in the projects given. */
    private <T> List<Map<String, Object>> like(Class<T> type, String order, List<String> terms, List<String> projectIds,
                                               int limit, Function<T, Map<String, Object>> shape, String... fields) {
        if (projectIds.isEmpty()) return List.of();
        var q = em.createQuery("select e from " + type.getSimpleName() + " e where e.projectId in :projects"
                + likeClauses(terms, fields) + " order by " + order, type);
        q.setParameter("projects", projectIds);
        bindLike(q, terms);
        return q.setMaxResults(limit).getResultList().stream().map(shape).toList();
    }

    /** Words of the query, without the characters that FTS5 treats as syntax. */
    static List<String> terms(String query) {
        if (query == null) return List.of();
        return Arrays.stream(query.replaceAll("[\"(){}\\[\\]^~*:]", " ").trim().split("\\s+"))
                .filter(t -> !t.isEmpty())
                .limit(10)
                .toList();
    }

    // ---------- SQLite: FTS5

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> notesFts(List<String> terms, List<String> projectIds, List<String> narrower, int limit) {
        Query q = em.createNativeQuery("SELECT n.id, n.title, snippet(notes_fts, 1, '<mark>', '</mark>', '...', 32), "
                + "n.note_type, n.project_id, n.parent_type, n.updated_at "
                + "FROM notes n JOIN notes_fts ON notes_fts.rowid = n.rowid "
                + "WHERE notes_fts MATCH ? AND n.deleted_at IS NULL AND n.project_id IN (" + placeholders(projectIds) + ") "
                + "AND (COALESCE(n.visibility, 'ALL') = 'ALL'" + (narrower.isEmpty() ? "" : " OR n.id IN (" + placeholders(narrower) + ")") + ") "
                + "ORDER BY rank LIMIT ?");
        bindFts(q, terms, concat(projectIds, narrower), limit);
        List<Map<String, Object>> results = new ArrayList<>();
        for (Object[] row : (List<Object[]>) q.getResultList()) {
            results.add(note(row[0], row[1], row[2], row[3], row[4], row[5], row[6]));
        }
        return results;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> tasksFts(List<String> terms, List<String> projectIds, int limit) {
        Query q = em.createNativeQuery("SELECT t.id, t.title, snippet(tasks_fts, 1, '<mark>', '</mark>', '...', 32), "
                + "s.name, t.project_id, p.name, t.updated_at "
                + "FROM tasks t JOIN tasks_fts ON tasks_fts.rowid = t.rowid "
                + "LEFT JOIN task_statuses s ON s.id = t.status_id LEFT JOIN task_priorities p ON p.id = t.priority_id "
                + "WHERE tasks_fts MATCH ? AND t.deleted_at IS NULL AND t.project_id IN (" + placeholders(projectIds) + ") "
                + "ORDER BY rank LIMIT ?");
        bindFts(q, terms, projectIds, limit);
        List<Map<String, Object>> results = new ArrayList<>();
        for (Object[] row : (List<Object[]>) q.getResultList()) {
            results.add(task(row[0], row[1], row[2], row[3], row[4], row[5], row[6]));
        }
        return results;
    }

    /**
     * The ranked FTS5 results, then those found as a substring of the folded text and not already there, up to
     * {@code limit}. FTS5's tokenizer removes only separable accents: «lodz» finds «Łódź» only through {@link TextFold}.
     */
    private static List<Map<String, Object>> completed(List<Map<String, Object>> ranked,
                                                       Supplier<List<Map<String, Object>>> folded, int limit) {
        if (ranked.size() >= limit) return ranked;
        List<Map<String, Object>> results = new ArrayList<>(ranked);
        Set<Object> seen = new HashSet<>();
        ranked.forEach(result -> seen.add(result.get("id")));
        for (Map<String, Object> result : folded.get()) {
            if (results.size() >= limit) break;
            if (seen.add(result.get("id"))) results.add(result);
        }
        return results;
    }

    private static List<String> concat(List<String> first, List<String> second) {
        List<String> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    private static void bindFts(Query q, List<String> terms, List<String> ids, int limit) {
        int index = 1;
        q.setParameter(index++, terms.stream().map(t -> "\"" + t + "\"*").collect(Collectors.joining(" ")));
        for (String id : ids) q.setParameter(index++, id);
        q.setParameter(index, limit);
    }

    private static String placeholders(List<String> values) {
        return values.stream().map(v -> "?").collect(Collectors.joining(","));
    }

    // ---------- Other databases: escaped LIKE, every word must match

    private List<Map<String, Object>> notesLike(List<String> terms, List<String> projectIds, List<String> narrower, int limit) {
        var q = em.createQuery("select n from Note n where n.projectId in :projects and n.deletedAt is null"
                + " and (n.visibility is null or n.visibility = :all" + (narrower.isEmpty() ? "" : " or n.id in :narrower") + ")"
                + likeClauses(terms, "n.title", "n.content") + " order by n.updatedAt desc", Note.class);
        q.setParameter("projects", projectIds);
        q.setParameter("all", Note.Visibility.ALL);
        if (!narrower.isEmpty()) q.setParameter("narrower", narrower);
        bindLike(q, terms);
        return q.setMaxResults(limit).getResultList().stream()
                .map(n -> note(n.getId(), n.getTitle(), excerpt(n.getContent()), n.getNoteType(), n.getProjectId(),
                        n.getParentType(), n.getUpdatedAt()))
                .toList();
    }

    private List<Map<String, Object>> tasksLike(List<String> terms, List<String> projectIds, int limit) {
        var q = em.createQuery("select t from Task t where t.project.id in :projects"
                + likeClauses(terms, "t.title", "t.description") + " order by t.updatedAt desc", Task.class);
        q.setParameter("projects", projectIds);
        bindLike(q, terms);
        return q.setMaxResults(limit).getResultList().stream()
                .map(t -> task(t.getId(), t.getTitle(), excerpt(t.getDescription()),
                        t.getStatus() == null ? null : t.getStatus().getName(), t.getProject().getId(),
                        t.getPriority() == null ? null : t.getPriority().getName(), t.getUpdatedAt()))
                .toList();
    }

    private static String likeClauses(List<String> terms, String... fields) {
        StringBuilder clauses = new StringBuilder();
        for (int i = 0; i < terms.size(); i++) {
            String term = ":term" + i;
            clauses.append(" and (").append(Arrays.stream(fields)
                    .map(field -> TextFold.SQL_FUNCTION + "(" + field + ") like " + term + " escape '!'")
                    .collect(Collectors.joining(" or "))).append(")");
        }
        return clauses.toString();
    }

    private static void bindLike(jakarta.persistence.TypedQuery<?> q, List<String> terms) {
        for (int i = 0; i < terms.size(); i++) {
            String literal = TextFold.fold(terms.get(i))
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_");
            q.setParameter("term" + i, "%" + literal + "%");
        }
    }

    private static String excerpt(String text) {
        if (text == null) return null;
        return text.length() <= 100 ? text : text.substring(0, 100);
    }

    // ---------- Result shape (unchanged for the client)

    private static Map<String, Object> note(Object id, Object title, Object snippet, Object noteType, Object projectId,
                                            Object parentType, Object updatedAt) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("title", title);
        map.put("snippet", snippet);
        map.put("noteType", noteType == null ? null : noteType.toString());
        map.put("projectId", projectId);
        map.put("parentType", parentType == null ? null : parentType.toString());
        map.put("updatedAt", updatedAt == null ? null : updatedAt.toString());
        map.put("entityType", "NOTE");
        return map;
    }

    private static Map<String, Object> result(String entityType, String id, String title, String text, String projectId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("title", title);
        map.put("snippet", excerpt(text));
        map.put("projectId", projectId);
        map.put("entityType", entityType);
        return map;
    }

    private static Map<String, Object> with(Map<String, Object> result, String key, Object value) {
        result.put(key, value);
        return result;
    }

    private static Map<String, Object> task(Object id, Object title, Object snippet, Object status, Object projectId,
                                            Object priority, Object updatedAt) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("title", title);
        map.put("snippet", snippet);
        map.put("status", status);
        map.put("projectId", projectId);
        map.put("priority", priority);
        map.put("updatedAt", updatedAt == null ? null : updatedAt.toString());
        map.put("entityType", "TASK");
        return map;
    }
}

package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.service.PermissionChecker;
import com.lorenzodm.librepm.api.dto.request.CreateNoteRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateNoteRequest;
import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.api.exception.OwnershipViolationException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.core.entity.NoteLink;
import com.lorenzodm.librepm.core.entity.NoteRevision;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.service.NoteService;
import com.lorenzodm.librepm.service.NoteVisibility;
import com.lorenzodm.librepm.service.MentionService;
import com.lorenzodm.librepm.service.NotificationService;
import com.lorenzodm.librepm.service.TaskActivityService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class NoteServiceImpl implements NoteService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final NotificationService notificationService;
    private final NoteRevisionRepository noteRevisionRepository;
    private final TaskActivityService activity;
    private final PermissionChecker permissions;
    private final NoteVisibility visibility;
    private final MentionService mentions;

    public NoteServiceImpl(NoteRepository noteRepository, UserRepository userRepository, TagRepository tagRepository,
                           TaskRepository taskRepository, ProjectMemberRepository projectMemberRepository,
                           NotificationService notificationService, NoteRevisionRepository noteRevisionRepository,
                           TaskActivityService activity, PermissionChecker permissions, NoteVisibility visibility,
                           MentionService mentions) {
        this.visibility = visibility;
        this.mentions = mentions;
        this.activity = activity;
        this.permissions = permissions;
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.tagRepository = tagRepository;
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.notificationService = notificationService;
        this.noteRevisionRepository = noteRevisionRepository;
    }

    // =================================================================================
    // METODI CONTESTUALI (TASK / PROJECT)
    // =================================================================================

    @Override
    public Note createForTask(String userId, String taskId, CreateNoteRequest request) {
        Note note = createInternal(userId, Note.ParentType.TASK, taskId, request);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("noteId", note.getId());
        details.put("title", note.getTitle());
        activity.record(taskId, userId, AuditEvent.Action.COMMENTED, details);
        return note;
    }

    @Override
    public Note createForProject(String userId, String projectId, CreateNoteRequest request) {
        return createInternal(userId, Note.ParentType.PROJECT, projectId, request);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Note> listForTask(String userId, String taskId) {
        verifyContextAccess(userId, Note.ParentType.TASK, taskId);
        return readable(userId, noteRepository.findByParentTypeAndParentIdAndDeletedAtIsNullOrderByCreatedAtAsc(Note.ParentType.TASK, taskId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Note> listForProject(String userId, String projectId) {
        verifyContextAccess(userId, Note.ParentType.PROJECT, projectId);
        return readable(userId, noteRepository.findByParentTypeAndParentIdAndDeletedAtIsNullOrderByCreatedAtAsc(Note.ParentType.PROJECT, projectId));
    }

    // =================================================================================
    // SINGLE-NOTE CRUD (HARDENED SECURITY)
    // =================================================================================

    @Override
    @Transactional(readOnly = true)
    public Note get(String userId, String noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Nota non trovata: " + noteId));
        
        if (note.getDeletedAt() != null) {
            throw new ResourceNotFoundException("Nota non trovata (eliminata)");
        }

        // The note is reachable only through a context the caller may read.
        verifyContextAccess(userId, note.getParentType(), note.getParentId());
        // A note the caller may not read does not exist for them.
        if (!visibility.readable(note, userId)) throw new ResourceNotFoundException("Nota non trovata: " + noteId);

        return note;
    }

    @Override
    public Note update(String userId, String noteId, UpdateNoteRequest request) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Nota non trovata: " + noteId));

        if (note.getDeletedAt() != null) {
            throw new ResourceNotFoundException("Nota non trovata (eliminata)");
        }

        // ANTI-IDOR: check context access (even the owner must still have access)
        verifyContextAccess(userId, note.getParentType(), note.getParentId());

        // OWNERSHIP: only the owner can edit
        if (!note.getOwner().getId().equals(userId)) {
            throw new OwnershipViolationException("Non puoi modificare una nota di un altro utente");
        }
        requireNoteWrite(userId, note.getParentType(), note.getParentId());

        // REVISION: Save current state before modifying (PRD-02-FR-006)
        boolean contentChanging = (request.title() != null && !request.title().equals(note.getTitle()))
                || (request.content() != null && !request.content().equals(note.getContent()));
        if (contentChanging && !note.isFrozen()) {
            saveRevision(note, userId);
        }

        // FROZEN CHECK: frozen notes cannot be edited (except to unfreeze)
        if (note.isFrozen()) {
            // Only allow unfreezing via the frozen field
            if (request.frozen() != null && !request.frozen()) {
                note.setFrozen(false);
                note.setFrozenAt(null);
                return noteRepository.save(note);
            }
            throw new ForbiddenException("Cannot edit a frozen note. Unfreeze it first.");
        }

        String previousContent = note.getContent();
        // WHITELIST UPDATE: title, content, and typed note fields
        if (request.title() != null) note.setTitle(request.title());
        if (request.content() != null) note.setContent(request.content());

        // Note type fields (PRD-02-FR-003)
        if (request.noteType() != null) {
            note.setNoteType(Note.NoteType.valueOf(request.noteType()));
        }
        if (request.evidence() != null) {
            note.setEvidence(request.evidence());
        }
        if (request.frozen() != null && request.frozen()) {
            note.setFrozen(true);
            note.setFrozenAt(Instant.now());
        }
        if (request.visibility() != null || request.restrictedRoles() != null) {
            applyVisibility(note, request.visibility(), request.restrictedRoles());
        }

        if (request.tagIds() != null) {
            Set<Tag> tags = loadTagsForUser(userId, request.tagIds());
            note.setTags(tags);
        }

        Note saved = noteRepository.save(note);
        notifyMentioned(saved, previousContent, userId);
        return saved;
    }

    @Override
    public void delete(String userId, String noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Nota non trovata: " + noteId));

        if (note.getDeletedAt() != null) {
            return; // Already deleted
        }

        // The note is reachable only through a context the caller may read.
        verifyContextAccess(userId, note.getParentType(), note.getParentId());

        // OWNERSHIP: only the owner can delete
        if (!note.getOwner().getId().equals(userId)) {
            throw new OwnershipViolationException("Non puoi eliminare una nota di un altro utente");
        }
        // Someone now only reading the project no longer deletes, not even their own notes.
        requireNoteWrite(userId, note.getParentType(), note.getParentId());

        // Soft delete
        note.setDeletedAt(Instant.now());
        noteRepository.save(note);
        notificationService.itemRemoved("NOTE", note.getId());
    }

    // =================================================================================
    // FEED E RICERCA
    // =================================================================================

    @Override
    @Transactional(readOnly = true)
    public List<Note> search(String userId, String query) {
        if (query == null || query.isBlank()) {
            return noteRepository.findByOwnerIdAndDeletedAtIsNullOrderByUpdatedAtDesc(userId);
        }
        String pattern = "%" + query.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        return noteRepository.searchOwnedNotes(userId, pattern);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Note> getFeed(String userId, String scope, String parentType, String parentId) {
        List<String> projectIds = List.copyOf(permissions.readableProjects(userId));
        
        if (projectIds.isEmpty()) {
            return new ArrayList<>();
        }

        if ("INBOX".equalsIgnoreCase(scope)) {
            return readable(userId, noteRepository.findByProjectIdInAndOwnerIdNotAndDeletedAtIsNullOrderByUpdatedAtDesc(projectIds, userId));
        } else if ("SENT".equalsIgnoreCase(scope)) {
            return noteRepository.findByOwnerIdAndDeletedAtIsNullOrderByUpdatedAtDesc(userId);
        } else {
            return readable(userId, noteRepository.findByProjectIdInAndDeletedAtIsNullOrderByUpdatedAtDesc(projectIds));
        }
    }

    // =================================================================================
    // REVISIONS (PRD-02-FR-006)
    // =================================================================================

    @Override
    @Transactional(readOnly = true)
    public List<NoteRevision> getRevisions(String userId, String noteId) {
        // Verify access
        get(userId, noteId);
        return noteRevisionRepository.findByNoteIdOrderByRevisionNumberDesc(noteId);
    }

    // =================================================================================
    // BACKLINKS (PRD-02-FR-005)
    // =================================================================================

    @Override
    @Transactional(readOnly = true)
    public List<Note> getBacklinks(String userId, String entityType, String entityId) {
        NoteLink.LinkedEntityType type = NoteLink.LinkedEntityType.valueOf(entityType.toUpperCase());
        // ANTI-IDOR: on a shared database only notes from projects the caller reads are visible
        Set<String> projectIds = permissions.readableProjects(userId);
        return noteRepository.findByLinkedEntity(type, entityId).stream()
                .filter(note -> projectIds.contains(note.getProjectId()))
                .filter(visibility.readableBy(userId))
                .collect(Collectors.toList());
    }

    // =================================================================================
    // METODI DEPRECATI / COMPATIBILITÀ
    // =================================================================================

    @Override
    public Note create(String userId, String parentTypeStr, String parentId, CreateNoteRequest request) {
        Note.ParentType parentType = Note.ParentType.valueOf(parentTypeStr);
        return createInternal(userId, parentType, parentId, request);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Note> list(String userId, String parentType, String parentId) {
        if (parentType != null && parentId != null) {
            Note.ParentType type = Note.ParentType.valueOf(parentType);
            verifyContextAccess(userId, type, parentId);
            return readable(userId, noteRepository.findByParentTypeAndParentIdAndDeletedAtIsNullOrderByCreatedAtAsc(type, parentId));
        }
        // Fallback legacy
        return noteRepository.findByOwnerIdAndDeletedAtIsNullOrderByUpdatedAtDesc(userId);
    }

    // =================================================================================
    // HELPER PRIVATI
    // =================================================================================

    private Note createInternal(String userId, Note.ParentType parentType, String parentId, CreateNoteRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User non trovato: " + userId));

        String projectId = resolveProjectIdAndVerifyAccess(userId, parentType, parentId);
        permissions.requirePermission(userId, projectId, "NOTE_WRITE");

        // 2. Creazione Nota
        Note note = new Note();
        note.setTitle(request.title());
        note.setContent(request.content());
        note.setParentType(parentType);
        note.setParentId(parentId);
        note.setOwner(user);
        note.setProjectId(projectId); // Denormalized field

        // Note type fields (PRD-02-FR-003)
        if (request.noteType() != null) {
            note.setNoteType(Note.NoteType.valueOf(request.noteType()));
        }
        if (request.evidence() != null) {
            note.setEvidence(request.evidence());
        }
        if (request.visibility() != null || request.restrictedRoles() != null) {
            applyVisibility(note, request.visibility(), request.restrictedRoles());
        }

        if (request.tagIds() != null && !request.tagIds().isEmpty()) {
            Set<Tag> tags = loadTagsForUser(userId, request.tagIds());
            note.setTags(tags);
        }

        Note savedNote = noteRepository.save(note);
        
        // 3. Notifiche
triggerNotifications(savedNote, user, projectId);
        notifyMentioned(savedNote, null, userId);
        
        return savedNote;
    }

    private String resolveProjectIdAndVerifyAccess(String userId, Note.ParentType parentType, String parentId) {
        String projectId = null;
        if (parentType == Note.ParentType.TASK) {
            Task task = taskRepository.findById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Task non trovato: " + parentId));
            projectId = task.getProject().getId();
        } else if (parentType == Note.ParentType.PROJECT) {
            projectId = parentId;
        }

        if (projectId == null) {
            throw new IllegalArgumentException("Impossibile determinare il progetto per il contesto: " + parentType);
        }

        // Notes are read with the project (the report shows them so); writing also needs NOTE_WRITE.
        permissions.requirePermission(userId, projectId, "PROJECT_READ");

        return projectId;
    }

    /** Reading a project is not enough to write in it: a viewer reads the notes of a task but adds none. */
    private void requireNoteWrite(String userId, Note.ParentType parentType, String parentId) {
        permissions.requirePermission(userId, resolveProjectIdAndVerifyAccess(userId, parentType, parentId), "NOTE_WRITE");
    }

    private List<Note> readable(String userId, List<Note> notes) {
        return notes.stream().filter(visibility.readableBy(userId)).collect(Collectors.toList());
    }

    /** Who reads the note: the roles stay only for a note restricted to roles, and are checked. */
    private void applyVisibility(Note note, String requested, String restrictedRoles) {
        Note.Visibility chosen = requested != null ? NoteVisibility.visibility(requested)
                : note.getVisibility() == null ? Note.Visibility.ALL : note.getVisibility();
        note.setVisibility(chosen);
        note.setRestrictedRoles(visibility.restrictedRoles(chosen, restrictedRoles != null ? restrictedRoles : note.getRestrictedRoles()));
    }

    private void verifyContextAccess(String userId, Note.ParentType parentType, String parentId) {
        resolveProjectIdAndVerifyAccess(userId, parentType, parentId);
    }

    /** People named with @ in a project note hear of it, if they read the project and the note itself. */
    private void notifyMentioned(Note note, String previousContent, String authorId) {
        String projectId = note.getProjectId();
        if (projectId == null) return;
        mentions.notifyMentioned(note.getContent(), previousContent, authorId, projectId, "NOTE", note.getId(),
                note.getTitle(), uid -> permissions.hasPermission(uid, projectId, "PROJECT_READ") && visibility.readable(note, uid));
    }

    private void triggerNotifications(Note note, User author, String projectId) {
        if (projectId == null) return;

        List<ProjectMember> members = projectMemberRepository.findByProjectId(projectId);
        
        String contextName = (note.getParentType() == Note.ParentType.TASK) ? "un task" : "un progetto";
        
        // Who is named in the note hears of it as a mention, not twice.
        Set<String> named = mentions.extractMentions(note.getContent());
        for (ProjectMember member : members) {
            if (!member.getUser().getId().equals(author.getId())
                    && !named.contains(MentionService.key(member.getUser().getUsername()))
                    && permissions.hasPermission(member.getUser().getId(), projectId, "PROJECT_READ")
                    && visibility.readable(note, member.getUser().getId())) {
                notificationService.create(
                    member.getUser(),
                    author,
                    Notification.NotificationType.NEW_NOTE,
                    author.getDisplayName() + " ha commentato su " + contextName,
                    note.getParentType().name(),
                    note.getParentId(),
                    projectId,
                    note.getTitle()
                );
            }
        }
    }

    private void saveRevision(Note note, String authorId) {
        int nextRev = noteRevisionRepository.findMaxRevisionNumber(note.getId()).orElse(0) + 1;
        NoteRevision rev = new NoteRevision();
        rev.setNoteId(note.getId());
        rev.setRevisionNumber(nextRev);
        rev.setTitle(note.getTitle());
        rev.setContent(note.getContent());
        rev.setAuthorId(authorId);
        noteRevisionRepository.save(rev);
    }

    private Set<Tag> loadTagsForUser(String userId, List<String> tagIds) {
        Set<Tag> tags = new HashSet<>();
        for (String tagId : tagIds) {
            Tag tag = tagRepository.findById(tagId)
                    .orElseThrow(() -> new ResourceNotFoundException("Tag non trovato: " + tagId));
            if (!tag.getOwner().getId().equals(userId)) {
                throw new OwnershipViolationException("Tag non appartiene all'utente: " + tagId);
            }
            tags.add(tag);
        }
        return tags;
    }
}

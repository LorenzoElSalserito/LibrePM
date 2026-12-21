package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.Note;
import com.lorenzodm.librepm.core.entity.ProjectMember;
import com.lorenzodm.librepm.repository.ProjectMemberRepository;
import com.lorenzodm.librepm.repository.RoleRepository;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Predicate;

/**
 * Who reads a note beyond reading its project. {@code ALL}: everyone who reads the project. {@code PROJECT_MEMBERS}:
 * the project team, the members who write notes. {@code ROLE_RESTRICTED}: the members holding one of the listed roles,
 * a project role (OWNER, ADMIN, EDITOR, VIEWER) or a catalog role. The author always reads their own notes.
 */
@Component
public class NoteVisibility {

    private static final Set<String> PROJECT_ROLES = Arrays.stream(ProjectMember.Role.values()).map(Enum::name)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
    private static final ObjectMapper JSON = new ObjectMapper();

    private final PermissionChecker permissions;
    private final ProjectMemberRepository members;
    private final RoleRepository roles;

    public NoteVisibility(PermissionChecker permissions, ProjectMemberRepository members, RoleRepository roles) {
        this.permissions = permissions;
        this.members = members;
        this.roles = roles;
    }

    /** A test for many notes of one reader: what the reader holds in each project is looked up once. */
    public Predicate<Note> readableBy(String userId) {
        Map<String, Reader> readers = new HashMap<>();
        return note -> visible(note, userId, readers.computeIfAbsent(String.valueOf(note.getProjectId()), p -> reader(userId, note.getProjectId())));
    }

    public boolean readable(Note note, String userId) {
        return readableBy(userId).test(note);
    }

    /** The stored list of roles for {@code visibility}: checked, without repeats, or null when it lists none. */
    public String restrictedRoles(Note.Visibility visibility, String restrictedRoles) {
        if (visibility != Note.Visibility.ROLE_RESTRICTED) return null;
        List<String> listed = parse(restrictedRoles);
        if (listed.isEmpty()) throw new BadRequestException("Choose at least one role that reads this note");
        for (String role : listed) {
            if (!PROJECT_ROLES.contains(role) && !roles.existsById(role)) throw new BadRequestException("Unknown role: " + role);
        }
        try {
            return JSON.writeValueAsString(new LinkedHashSet<>(listed));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Note.Visibility visibility(String value) {
        try {
            return Note.Visibility.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("visibility must be one of " + Arrays.toString(Note.Visibility.values()));
        }
    }

    private record Reader(boolean team, Set<String> roles) {
    }

    private Reader reader(String userId, String projectId) {
        if (projectId == null) return new Reader(false, Set.of());
        Set<String> held = new HashSet<>();
        members.findByProjectIdAndUserId(projectId, userId).ifPresent(member -> {
            if (member.getRole() != null) held.add(member.getRole().name());
            if (member.getSystemRoleId() != null) held.add(member.getSystemRoleId());
        });
        return new Reader(permissions.hasPermission(userId, projectId, "NOTE_WRITE"), held);
    }

    private static boolean visible(Note note, String userId, Reader reader) {
        if (note.getOwner() != null && userId.equals(note.getOwner().getId())) return true;
        Note.Visibility visibility = note.getVisibility() == null ? Note.Visibility.ALL : note.getVisibility();
        return switch (visibility) {
            case ALL -> true;
            case PROJECT_MEMBERS -> reader.team();
            case ROLE_RESTRICTED -> storedRoles(note.getRestrictedRoles()).stream().anyMatch(reader.roles()::contains);
        };
    }

    /** A list stored before it was checked may be unreadable: then the note stays with its author. */
    private static List<String> storedRoles(String restrictedRoles) {
        try {
            return parse(restrictedRoles);
        } catch (BadRequestException e) {
            return List.of();
        }
    }

    private static List<String> parse(String restrictedRoles) {
        if (restrictedRoles == null || restrictedRoles.isBlank()) return List.of();
        try {
            List<String> listed = JSON.readValue(restrictedRoles, new TypeReference<List<String>>() { });
            return listed.stream().filter(Objects::nonNull).map(String::strip).filter(r -> !r.isEmpty()).toList();
        } catch (JsonProcessingException e) {
            throw new BadRequestException("restrictedRoles must be a list of role ids");
        }
    }
}

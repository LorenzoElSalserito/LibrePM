package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Note;
import com.lorenzodm.librepm.core.entity.NoteLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NoteRepository extends JpaRepository<Note, String> {
    
    // Direct ownership retrieval
    List<Note> findByOwnerIdAndDeletedAtIsNullOrderByUpdatedAtDesc(String ownerId);
    
    @Query("SELECT n FROM Note n WHERE n.owner.id = :ownerId AND n.deletedAt IS NULL AND " +
           "(LOWER(n.title) LIKE LOWER(:pattern) ESCAPE '!' OR " +
           "LOWER(n.content) LIKE LOWER(:pattern) ESCAPE '!')")
    List<Note> searchOwnedNotes(@Param("ownerId") String ownerId, @Param("pattern") String pattern);
    
    // Contextual retrieval (Task/Project specific via direct parent)
    List<Note> findByParentTypeAndParentIdAndDeletedAtIsNullOrderByCreatedAtAsc(Note.ParentType parentType, String parentId);

    // Feed queries (Project scope)
    List<Note> findByProjectIdInAndDeletedAtIsNullOrderByUpdatedAtDesc(List<String> projectIds);
    List<Note> findByProjectIdInAndOwnerIdNotAndDeletedAtIsNullOrderByUpdatedAtDesc(List<String> projectIds, String ownerId);

    /** The notes of these projects that not everyone reading the project reads. */
    List<Note> findByProjectIdInAndVisibilityNotAndDeletedAtIsNull(List<String> projectIds, Note.Visibility visibility);

    // --- PRD-02: Contextual Knowledge Retrieval via Polymorphic Links ---

    /**
     * Finds notes linked to a specific entity via NoteLink.
     * This allows retrieving notes that are "related" to an entity even if they are not directly parented by it.
     */
    @Query("SELECT DISTINCT n FROM Note n JOIN n.links l WHERE l.linkedEntityType = :type AND l.linkedEntityId = :entityId AND n.deletedAt IS NULL ORDER BY n.updatedAt DESC")
    List<Note> findByLinkedEntity(@Param("type") NoteLink.LinkedEntityType type, @Param("entityId") String entityId);
}

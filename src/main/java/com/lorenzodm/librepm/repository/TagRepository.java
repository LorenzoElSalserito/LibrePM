package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * @author Lorenzo DM
 * @since 0.2.0
 */
@Repository
public interface TagRepository extends JpaRepository<Tag, String> {

    Optional<Tag> findByNameIgnoreCase(String name);

    List<Tag> findByOwnerIdOrderByNameAsc(String ownerId);

    @Query("SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END " +
            "FROM Tag t WHERE LOWER(t.name) = LOWER(:name) AND t.owner.id = :ownerId")
    boolean existsByNameAndOwnerId(@Param("name") String name, @Param("ownerId") String ownerId);

    @Query("SELECT t FROM Tag t WHERE t.owner.id = :ownerId " +
            "AND LOWER(t.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    List<Tag> searchByName(@Param("ownerId") String ownerId, @Param("searchTerm") String searchTerm);

    @Query("SELECT COUNT(t) FROM Task t JOIN t.tags tag WHERE tag.id = :tagId")
    long countTasksByTagId(@Param("tagId") String tagId);

    @Query("SELECT t FROM Tag t WHERE t.owner.id = :ownerId AND SIZE(t.tasks) = 0")
    List<Tag> findUnusedTags(@Param("ownerId") String ownerId);

    @Query("SELECT t FROM Tag t WHERE t.owner.id = :ownerId " +
            "ORDER BY SIZE(t.tasks) DESC")
    List<Tag> findMostUsedTags(@Param("ownerId") String ownerId);
}

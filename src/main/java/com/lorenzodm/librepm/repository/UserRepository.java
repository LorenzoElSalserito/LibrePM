package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Custom queries for:
 * - Search by username/email
 * - Filter on active users
 * - Search real and ghost users by creator
 *
 * @author Lorenzo DM
 * @since 1.0.0
 */
@Repository
public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByActiveTrue();

    /**
     * Active non-ghost users (for the bootstrap profile picker).
     */
    List<User> findByActiveTrueAndIsGhostFalse();

    /** The profiles that can be entered: active, real and not waiting for activation. */
    List<User> findByActiveTrueAndIsGhostFalseAndActivationPendingFalse();

    /**
     * Searches users by name, username or email (case-insensitive).
     * Excludes ghost users (real users only).
     */
    @Query("SELECT u FROM User u WHERE u.active = true AND u.isGhost = false AND " +
           "(LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(u.displayName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<User> searchRealUsers(@Param("query") String query);

    @Query("SELECT u FROM User u WHERE u.isGhost = true AND u.createdBy.id = :ownerId AND u.active = true")
    List<User> findGhostsByCreator(@Param("ownerId") String ownerId);
}

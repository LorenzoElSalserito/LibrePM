package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.FocusSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Sessions of the running timer: at most one per person, deleted when the timer stops.
 *
 * @author Lorenzo DM
 * @since 1.0.0
 */
@Repository
public interface FocusSessionRepository extends JpaRepository<FocusSession, String> {

    /** The person's sessions, most recent first. */
    List<FocusSession> findByUserIdOrderByStartedAtDesc(String userId);
}

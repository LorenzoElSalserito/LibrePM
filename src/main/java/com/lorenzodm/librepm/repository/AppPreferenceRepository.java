package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.AppPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @author Lorenzo DM
 * @since 0.3.0
 */
@Repository
public interface AppPreferenceRepository extends JpaRepository<AppPreference, String> {

    /**
     * Alias of findById, for semantic clarity.
     */
    default Optional<AppPreference> findByKey(String key) {
        return findById(key);
    }
}
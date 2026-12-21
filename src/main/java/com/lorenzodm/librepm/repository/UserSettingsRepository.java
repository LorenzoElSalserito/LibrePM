package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @author Lorenzo DM
 * @since 0.2.0
 */
@Repository
public interface UserSettingsRepository extends JpaRepository<UserSettings, String> {

    Optional<UserSettings> findByUserId(String userId);
}

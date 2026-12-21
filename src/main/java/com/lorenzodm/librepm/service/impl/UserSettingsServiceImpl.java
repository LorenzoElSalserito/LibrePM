package com.lorenzodm.librepm.service.impl;

import com.lorenzodm.librepm.api.dto.request.UpdateUserSettingsRequest;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.core.entity.UserSettings;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.repository.UserSettingsRepository;
import com.lorenzodm.librepm.service.UserSettingsService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Implementation of UserSettingsService that is safe under concurrency.
 *
 * Race condition with @MapsId:
 *
 * With @MapsId the ID is derived from the User relation and is set in
 * the constructor. This causes:
 * 1. JPA treats the entity as detached (it already has an ID)
 * 2. repository.save() calls merge() instead of persist()
 * 3. merge() on a non-existent entity throws StaleObjectStateException
 *
 * Fix: call EntityManager.persist() directly to force an INSERT,
 * and handle conflicts with DataIntegrityViolationException.
 *
 * @author Lorenzo DM
 * @since 0.3.1
 */
@Service
@Transactional
public class UserSettingsServiceImpl implements UserSettingsService {

    private static final Logger log = LoggerFactory.getLogger(UserSettingsServiceImpl.class);

    private final UserSettingsRepository settingsRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public UserSettingsServiceImpl(
            UserSettingsRepository settingsRepository,
            UserRepository userRepository) {
        this.settingsRepository = settingsRepository;
        this.userRepository = userRepository;
    }

    /**
     * Gets or creates the settings of a user, safely under concurrency.
     *
     * Strategy:
     * 1. First read: look for existing settings
     * 2. If missing: try to create them with persist()
     * 3. On conflict (another thread created them): fetch the existing ones
     */
    @Override
    @Transactional
    public UserSettings getOrCreateSettings(String userId) {
        // Plain read first (common case: the settings already exist)
        Optional<UserSettings> existing = settingsRepository.findByUserId(userId);
        if (existing.isPresent()) {
            log.debug("Settings esistenti trovati per utente: {}", userId);
            return existing.get();
        }

        log.info("Creazione settings di default per utente: {}", userId);
        return createOrFetchSettings(userId);
    }

    /**
     * Creates the settings, or fetches the existing ones on conflict.
     *
     * Uses EntityManager.persist() to force an INSERT instead of merge().
     * If another thread already created the settings (DataIntegrityViolationException),
     * clears the cache and fetches the existing ones.
     */
    private UserSettings createOrFetchSettings(String userId) {
        try {
            return createDefaultSettings(userId);
        } catch (DataIntegrityViolationException e) {
            log.debug("Conflitto creazione settings per utente {} - recupero esistenti: {}",
                    userId, e.getMessage());

            // Clear the EntityManager cache to avoid stale data
            entityManager.flush();
            entityManager.clear();

            return settingsRepository.findByUserId(userId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Settings non trovati dopo conflitto per utente: " + userId));
        }
    }

    /**
     * Creates default settings for a user.
     *
     * IMPORTANT: uses entityManager.persist() instead of repository.save()
     * because with @MapsId the entity already has its ID and save() would use
     * merge(), causing StaleObjectStateException.
     */
    private UserSettings createDefaultSettings(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User non trovato: " + userId));

        UserSettings settings = new UserSettings(user);
        settings.setTheme("dark");
        settings.setLanguage("it");
        settings.setNotificationsEnabled(true);
        settings.setFocusTimerDefaultMinutes(25);
        settings.setAutoBackupEnabled(true);
        settings.setDailyWorkCapacityMinutes(480); // 8 ore

        // CRITICAL: persist() forces an INSERT, not a merge()
        entityManager.persist(settings);
        entityManager.flush();

        log.info("Settings di default creati per utente: {} -> tema={}, lingua={}",
                userId, settings.getTheme(), settings.getLanguage());
        return settings;
    }

    @Override
    @Transactional
    public UserSettings updateSettings(String userId, UpdateUserSettingsRequest request) {
        log.debug("Aggiornamento settings per utente: {}", userId);

        UserSettings settings = getOrCreateSettings(userId);

        boolean changed = false;

        if (request.theme() != null && !request.theme().isBlank()) {
            settings.setTheme(request.theme());
            changed = true;
        }

        if (request.language() != null && !request.language().isBlank()) {
            settings.setLanguage(request.language());
            changed = true;
        }

        if (request.notificationsEnabled() != null) {
            settings.setNotificationsEnabled(request.notificationsEnabled());
            changed = true;
        }

        if (request.focusTimerDefaultMinutes() != null) {
            settings.setFocusTimerDefaultMinutes(request.focusTimerDefaultMinutes());
            changed = true;
        }

        if (request.autoBackupEnabled() != null) {
            settings.setAutoBackupEnabled(request.autoBackupEnabled());
            changed = true;
        }

        if (request.dailyWorkCapacityMinutes() != null) {
            settings.setDailyWorkCapacityMinutes(request.dailyWorkCapacityMinutes());
            changed = true;
        }

        if (changed) {
            settings = settingsRepository.save(settings);
            log.info("Settings aggiornati per utente: {} -> tema={}, lingua={}",
                    userId, settings.getTheme(), settings.getLanguage());
        }

        return settings;
    }

    @Override
    @Transactional
    public UserSettings resetToDefaults(String userId) {
        log.info("Reset settings ai default per utente: {}", userId);

        UserSettings settings = getOrCreateSettings(userId);

        settings.setTheme("dark");
        settings.setLanguage("it");
        settings.setNotificationsEnabled(true);
        settings.setFocusTimerDefaultMinutes(25);
        settings.setAutoBackupEnabled(true);
        settings.setDailyWorkCapacityMinutes(480);

        return settingsRepository.save(settings);
    }

    @Override
    @Transactional
    public void updateLastBackup(String userId) {
        UserSettings settings = getOrCreateSettings(userId);
        settings.setLastBackupAt(Instant.now());
        settingsRepository.save(settings);
        log.debug("Last backup aggiornato per utente: {}", userId);
    }
}

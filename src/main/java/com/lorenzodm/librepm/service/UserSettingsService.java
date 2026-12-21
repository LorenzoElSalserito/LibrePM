package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.UpdateUserSettingsRequest;
import com.lorenzodm.librepm.core.entity.UserSettings;

/**
 * @author Lorenzo DM
 * @since 0.2.0
 */
public interface UserSettingsService {

    /**
     * Returns the user settings, creating them if missing.
     */
    UserSettings getOrCreateSettings(String userId);

    UserSettings updateSettings(String userId, UpdateUserSettingsRequest request);

    UserSettings resetToDefaults(String userId);

    void updateLastBackup(String userId);
}

package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.CreateLocalProfileRequest;
import com.lorenzodm.librepm.api.dto.request.UpdateAppPreferencesRequest;
import com.lorenzodm.librepm.api.dto.response.BootstrapResponse;
import com.lorenzodm.librepm.core.entity.User;

/**
 * @author Lorenzo DM
 * @since 0.3.0
 * @version 0.5.3
 */
public interface BootstrapService {

    /**
     * Returns the data the app needs at startup.
     *
     * @return users, preferences and system info
     */
    BootstrapResponse getBootstrapData();

    /**
     * Creates a local profile (no password).
     *
     * @param request new profile data
     * @return the created user
     */
    User createLocalProfile(CreateLocalProfileRequest request);

    /**
     * Selects a profile as active and updates lastLoginAt.
     *
     * @param userId profile ID
     * @return the selected user with the updated lastLoginAt
     */
    User selectProfile(String userId);

    /**
     * Logs in with a password and selects the profile.
     *
     * @param userId profile ID
     * @param password plain-text password
     * @return the authenticated user
     */
    User login(String userId, String password);

    /**
     * Deactivates a local profile.
     *
     * @param userId profile ID
     */
    void deleteProfile(String userId);

    /**
     * Updates the global app preferences.
     *
     * @param request preferences to update
     * @return the updated preferences
     */
    BootstrapResponse.AppPreferencesResponse updatePreferences(UpdateAppPreferencesRequest request);

    /**
     * Returns only the global preferences.
     *
     * @return the current preferences
     */
    BootstrapResponse.AppPreferencesResponse getPreferences();

    /**
     * Checks whether a userId is valid for autologin.
     *
     * @param userId ID to check
     * @return true if the user exists and is active
     */
    boolean isValidForAutologin(String userId);

    /**
     * Detects existing data (e.g. after connecting to an external DB)
     * and prepares the environment.
     */
    void autoDetectData();
}
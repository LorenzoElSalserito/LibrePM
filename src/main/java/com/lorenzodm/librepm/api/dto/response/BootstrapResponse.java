package com.lorenzodm.librepm.api.dto.response;

import java.util.List;

/**
 * Contains all the information needed to initialize
 * the application on first start or after a reload.
 *
 * @author Lorenzo DM
 * @since 0.3.0
 */
public record BootstrapResponse(
        List<UserResponse> users,

        AppPreferencesResponse preferences,

        SystemInfoResponse systemInfo
) {

    public record AppPreferencesResponse(
            /**
             * ID of the last user who logged in
             */
            String lastUserId,

            /**
             * If true, logs in automatically with lastUserId
             */
            boolean autologinEnabled
    ) {}

    public record SystemInfoResponse(
            String version,

            /**
             * Run mode (desktop, web, mobile)
             */
            String mode,

            /**
             * True if the database was just created (first start)
             */
            boolean freshInstall,

            int totalProfiles
    ) {}
}
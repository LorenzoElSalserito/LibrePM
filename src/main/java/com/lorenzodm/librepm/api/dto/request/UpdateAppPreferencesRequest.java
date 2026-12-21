package com.lorenzodm.librepm.api.dto.request;

/**
 * @author Lorenzo DM
 * @since 0.3.0
 */
public record UpdateAppPreferencesRequest(
        /**
         * ID of the last selected user.
         * Can be null to reset it.
         */
        String lastUserId,

        /**
         * Enables or disables autologin.
         * If null, the value is not changed.
         */
        Boolean autologinEnabled
) {}
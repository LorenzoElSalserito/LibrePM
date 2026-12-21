package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * Changes to the settings of a person; a field left null keeps its value.
 *
 * @author Lorenzo DM
 * @since 0.2.0
 */
public record UpdateUserSettingsRequest(
        @Pattern(regexp = "^(dark|light)$", message = "Theme must be dark or light")
        String theme,

        @Pattern(regexp = "^(it|en|de|es|fr|nl|pl|pt)$", message = "Language must be one of it, en, de, es, fr, nl, pl, pt")
        String language,

        Boolean notificationsEnabled,

        @Min(value = 1, message = "The focus timer lasts at least 1 minute")
        @Max(value = 240, message = "The focus timer lasts at most 240 minutes")
        Integer focusTimerDefaultMinutes,

        Boolean autoBackupEnabled,

        @Min(value = 60, message = "The daily capacity is at least 1 hour")
        @Max(value = 1440, message = "The daily capacity is at most 24 hours")
        Integer dailyWorkCapacityMinutes
) {
}

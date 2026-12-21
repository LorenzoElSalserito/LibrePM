package com.lorenzodm.librepm.api.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A reminder that has just come due: shown once, then switched off on its task, or marked as given for the current
 * deadline of its obligation ({@code obligationId} and {@code deadline} are set only for obligations). {@code inApp}
 * and {@code desktop} say whether the person keeps deadline notifications on in the window and as system notifications.
 */
public record ReminderResponse(String taskId, String projectId, String title, LocalDateTime reminderDate,
                               boolean inApp, boolean desktop, String obligationId, LocalDate deadline) {}

package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.dto.request.StopFocusSessionRequest;
import com.lorenzodm.librepm.core.entity.FocusSession;
import com.lorenzodm.librepm.core.entity.TimeEntry;

import java.util.List;
import java.util.Optional;

/**
 * The running timer of a person: at most one, kept on the server so it survives a restart. Stopping it records a
 * time entry only when the person confirms; either way the session is then gone.
 */
public interface FocusSessionService {
    FocusSession start(String actor, String userId, String taskId);

    /** The time entry saved, or empty when the person discarded the time. */
    Optional<TimeEntry> stop(String actor, String userId, String sessionId, StopFocusSessionRequest req);

    /** The running timer, as a list of at most one, only while its project is still readable. */
    List<FocusSession> running(String actor, String userId);
}

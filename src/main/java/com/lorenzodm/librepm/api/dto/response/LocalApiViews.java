package com.lorenzodm.librepm.api.dto.response;

import org.springframework.lang.Nullable;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * What the local API answers about the areas of a project. The OpenAPI document is built from these records, whose
 * schemas take their names without {@code View}. They name no other person: who takes part in a meeting, owns a
 * document or logged time stays in LibrePM.
 */
public final class LocalApiViews {

    private LocalApiViews() {}

    public record MeetingView(String id, String title, LocalDateTime startsAt, LocalDateTime endsAt, @Nullable String location,
                              String status) {}

    public record MeetingDetailView(String id, String title, LocalDateTime startsAt, LocalDateTime endsAt,
                                    @Nullable String location, String status, @Nullable String description,
                                    @Nullable String minutes, int participants, List<AgendaSectionView> agenda,
                                    List<DecisionView> decisions, List<MeetingActionView> actions) {}

    public record AgendaSectionView(String id, String title, List<AgendaItemView> items) {}

    public record AgendaItemView(String id, String title, @Nullable Integer durationMinutes, @Nullable String notes,
                                 @Nullable String minutes, @Nullable String taskId) {}

    public record DecisionView(String id, String title, @Nullable String decision, @Nullable String rationale,
                               @Nullable Instant decidedAt) {}

    /** An action of a meeting is a task of the project. */
    public record MeetingActionView(String id, @Nullable String agendaItemId, String taskId, String title,
                                    @Nullable String status, boolean done, @Nullable LocalDate deadline) {}

    public record WikiPageSummaryView(String id, @Nullable String parentId, String title, int revision, @Nullable Instant updatedAt) {}

    public record WikiPageView(String id, @Nullable String parentId, String title, int revision, @Nullable Instant updatedAt,
                               @Nullable String content) {}

    public record DocumentView(String id, String title, @Nullable String type, @Nullable String status,
                               @Nullable String versionLabel, @Nullable LocalDate dueDate, @Nullable String description,
                               @Nullable String fileName, @Nullable String requirement, @Nullable Boolean requirementMet,
                               @Nullable Instant updatedAt) {}

    public record IterationView(String id, String name, @Nullable String goal, @Nullable LocalDate startDate,
                                @Nullable LocalDate endDate, String status, @Nullable Double capacityHours, int tasks, int doneTasks,
                                int estimatedMinutes, int doneMinutes, @Nullable String retrospective) {}

    /** The time logged on a project: totals of everyone, single entries only of the token's profile. */
    public record LoggedTimeView(int totalMinutes, int myMinutes, List<TaskTimeView> tasks, List<TimeEntryView> myEntries) {}

    public record TaskTimeView(String taskId, String title, int minutes) {}

    public record TimeEntryView(String id, String taskId, LocalDate date, int minutes, @Nullable String activity,
                                @Nullable String description) {}

    public enum GrantDeadlineKind { CALL, OBLIGATION, REPORT }

    /** The deadline of a grant call, of an obligation towards the funder or of a report to hand in. */
    public record GrantDeadlineView(GrantDeadlineKind kind, String id, String title, LocalDate date, @Nullable String status) {}
}

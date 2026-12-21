package com.lorenzodm.librepm.service.events;

/**
 * Something happened in a project that other programs may hear of: the suite channel and the outbound webhooks
 * listen to it, each with its own rules on who receives it. Published inside the transaction of the change, so a
 * change that rolls back sends nothing.
 *
 * @param type      {@code project.created}, {@code task.created}, {@code task.completed}, {@code deliverable.completed}
 *                  or {@code report.published}
 * @param projectId the project of the change
 * @param entityId  the record the event is about: the project, the task, the deliverable or the reporting period
 */
public record ActivityEvent(String type, String projectId, String entityId) {
    public static final String PROJECT_CREATED = "project.created";
    public static final String TASK_CREATED = "task.created";
    public static final String TASK_COMPLETED = "task.completed";
    public static final String DELIVERABLE_COMPLETED = "deliverable.completed";
    public static final String REPORT_PUBLISHED = "report.published";
}

// Board helpers: which column a task belongs to, what moving it changes, the status changes its type allows,
// WIP limits and sprint load. The board reads tasks; nothing here copies them.

export const TASK_TYPES = [
    "TASK", "MILESTONE", "MEETING", "CALL", "APPOINTMENT",
    "DEADLINE", "REMINDER", "TASK_BLOCK", "SUMMARY_TASK",
    "DELIVERABLE_TASK", "REVIEW_TASK", "FINANCE_TASK", "BUG", "FEATURE",
];

export const BOARD_FIELDS = ["status", "assignee", "priority", "sprint", "version", "type"];
export const LANE_FIELDS = ["none", "assignee", "priority", "type"];

// Keys of the columns with no value: a task with no assignee, in no sprint, planned for no version.
export const UNASSIGNED = "none";
export const BACKLOG = "backlog";
export const NO_VERSION = "noversion";

/** The column (or lane) key of a task for a field. */
export function columnKey(task, field) {
    switch (field) {
        case "status": return task.statusId ?? null;
        case "assignee": return task.assignedToId || UNASSIGNED;
        case "priority": return task.priorityId ?? null;
        case "sprint": return task.sprintId || BACKLOG;
        case "version": return task.versionId || NO_VERSION;
        case "type": return task.type || "TASK";
        default: return "all";
    }
}

/** The change that moves a task to a column (or lane) of a field, as a task update. */
export function fieldChange(field, key) {
    switch (field) {
        case "status": return { statusId: key };
        case "assignee": return { assignedToId: key === UNASSIGNED ? "" : key };
        case "priority": return { priorityId: key };
        case "sprint": return { sprintId: key === BACKLOG ? "" : key };
        case "version": return { versionId: key === NO_VERSION ? "" : key };
        case "type": return { type: key };
        default: return {};
    }
}

/** Whether a task's type may go from one status to another. A type with no transitions goes anywhere. */
export function transitionAllowed(transitions, type, fromStatusId, toStatusId) {
    if (!fromStatusId || fromStatusId === toStatusId) return true;
    const own = (transitions || []).filter((item) => item.taskType === (type || "TASK"));
    return own.length === 0 || own.some((item) => item.fromStatusId === fromStatusId && item.toStatusId === toStatusId);
}

/** "over" past the limit, "at" on it, null without a limit or below it. */
export function wipState(count, limit) {
    if (!limit) return null;
    if (count > limit) return "over";
    return count === limit ? "at" : null;
}

/** Tasks shown for a sprint filter: "all", "active" (the active sprint), BACKLOG, or a sprint id. */
export function filterBySprint(tasks, filter, sprints) {
    if (!filter || filter === "all") return tasks;
    if (filter === BACKLOG) return tasks.filter((task) => !task.sprintId);
    const id = filter === "active" ? (sprints || []).find((sprint) => sprint.status === "ACTIVE")?.id : filter;
    return id ? tasks.filter((task) => task.sprintId === id) : [];
}

/** Hours committed to a sprint against its capacity; ratio is null without a capacity. */
export function sprintLoad(sprint) {
    const committed = Math.round(((sprint.estimatedMinutes || 0) / 60) * 10) / 10;
    const capacity = sprint.capacityHours ?? null;
    return { committed, capacity, ratio: capacity ? committed / capacity : null };
}

/** Backlog items: open tasks in no sprint, summary tasks left out. */
export function backlogTasks(tasks, statuses) {
    const doneIds = new Set((statuses || []).filter((status) => ["DONE", "ARCHIVED"].includes(status.category)).map((status) => status.id));
    return tasks.filter((task) => !task.sprintId && !task.archived && task.type !== "SUMMARY_TASK" && !doneIds.has(task.statusId));
}

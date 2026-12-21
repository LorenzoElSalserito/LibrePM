// Built-in workflow statuses and priorities are stored by name (TaskStatus.name, TaskPriority.name) and translated;
// custom ones are user data and are shown as typed, never used as translation keys.
const STATUS_LABEL_KEYS = Object.freeze({
    TODO: "To Do",
    IN_PROGRESS: "In Progress",
    REVIEW: "Review",
    BLOCKED: "Blocked",
    DONE: "Done",
    CANCELLED: "Cancelled",
});

/**
 * @param {(key: string) => string} t
 * @param {string | null | undefined} statusName
 * @returns {string}
 */
export function statusLabel(t, statusName) {
    if (!statusName) return t(STATUS_LABEL_KEYS.TODO);
    const key = STATUS_LABEL_KEYS[statusName];
    return key ? t(key) : statusName;
}

const PRIORITY_LABEL_KEYS = Object.freeze({
    LOW: "Low",
    MEDIUM: "Medium",
    HIGH: "High",
    CRITICAL: "Critical",
    URGENT: "Urgent",
});

/**
 * @param {(key: string) => string} t
 * @param {string | null | undefined} priorityName
 * @returns {string}
 */
export function priorityLabel(t, priorityName) {
    if (!priorityName) return "";
    const key = PRIORITY_LABEL_KEYS[priorityName.toUpperCase()];
    return key ? t(key) : priorityName;
}

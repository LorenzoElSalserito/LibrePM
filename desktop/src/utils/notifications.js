// How a notification reads and where it leads. The server stores what happened (type, who, about what, in which
// project); the words come from the reader's language. Older notifications without a subject keep the text they were
// saved with.

/** Reasons the notification center filters by, each with the notification types it gathers. */
export const REASONS = [
    { key: "mention", types: ["MENTION"], icon: "bi-at" },
    { key: "assigned", types: ["TASK_ASSIGNED"], icon: "bi-person-check" },
    { key: "watched", types: ["WATCHED"], icon: "bi-eye" },
    { key: "reminder", types: ["DEADLINE_APPROACHING"], icon: "bi-alarm" },
    { key: "responsible", types: ["BUDGET_THRESHOLD"], icon: "bi-person-badge" },
    { key: "file", types: ["FILE_ADDED"], icon: "bi-paperclip" },
    { key: "note", types: ["NEW_NOTE"], icon: "bi-chat-square-text" },
    { key: "review", types: ["REVIEW_REQUESTED", "APPROVAL_REQUESTED", "APPROVAL_RESOLVED"], icon: "bi-patch-check" },
    { key: "contact", types: ["CONNECTION_REQUEST", "CONNECTION_ACCEPTED"], icon: "bi-person-plus" },
    { key: "code", types: ["CODE_MERGED"], icon: "bi-sign-merge-left" },
];

const REASON_OF = Object.fromEntries(REASONS.flatMap((reason) => reason.types.map((type) => [type, reason])));

export function reasonOf(type) {
    return REASON_OF[type] ?? { key: "other", types: [type], icon: "bi-info-circle" };
}

// Notification types whose sentence names what they are about; the others are whole without it.
const NEEDS_SUBJECT = new Set(["MENTION", "TASK_ASSIGNED", "WATCHED", "DEADLINE_APPROACHING", "FILE_ADDED", "NEW_NOTE", "REVIEW_REQUESTED",
    "CODE_MERGED", "BUDGET_THRESHOLD"]);
// Notification types whose sentence names who caused them. An answered approval keeps its saved text, which says how
// it was answered.
const NEEDS_ACTOR = new Set(["MENTION", "TASK_ASSIGNED", "WATCHED", "FILE_ADDED", "NEW_NOTE", "REVIEW_REQUESTED",
    "APPROVAL_REQUESTED", "CONNECTION_REQUEST", "CONNECTION_ACCEPTED"]);

function actorOf(notification) {
    const sender = notification.sender;
    return sender ? (sender.displayName || sender.username || "") : "";
}

/** The sentence of a notification in the reader's language, or the saved text when it lacks what the sentence needs. */
export function notificationText(notification, t) {
    const type = notification.type;
    const subject = notification.subject;
    const actor = actorOf(notification);
    const known = NEEDS_SUBJECT.has(type) || NEEDS_ACTOR.has(type);
    if (!known || (NEEDS_SUBJECT.has(type) && !subject) || (NEEDS_ACTOR.has(type) && !actor)) {
        return notification.message || "";
    }
    return t(`notifications.text.${type}`, { actor, subject });
}

/** The short heading of a notification. */
export function notificationTitle(notification, t) {
    return t(`notifications.reason.${reasonOf(notification.type).key}`);
}

/**
 * Where a notification leads: the page, what to open there and the project to select first; null when there is
 * nothing to open.
 */
export function notificationTarget(notification) {
    const { type, referenceType: kind, referenceId: id } = notification;
    const projectId = notification.projectId || null;
    if (!id) return null;
    if (kind === "OBLIGATIONS") return { page: "grants", context: { tab: "obligations" }, projectId: projectId || id };
    if (type === "NEW_NOTE") {
        return { page: "notes", context: kind === "TASK" ? { taskId: id } : { projectId: id }, projectId };
    }
    switch (kind) {
        case "NOTE": return { page: "notes", context: { noteId: id }, projectId };
        case "WIKI_PAGE": return { page: "notes", context: { mode: "wiki", pageId: id }, projectId };
        case "DOCUMENT": return { page: "notes", context: { mode: "documents", documentId: id }, projectId };
        case "BUDGET": return { page: "finance", context: { tab: "budget" }, projectId };
        case "GRANT_CALL": return { page: "grants", context: { tab: "calls", callId: id }, projectId };
        case "TASK": return { page: "planner", context: { taskId: id }, projectId };
        case "PROJECT": return { page: "dashboard", context: { projectId: id }, projectId: projectId || id };
        default: return null;
    }
}

/** The label of the button that follows a notification. */
export function openLabel(notification, t) {
    return notification.type === "FILE_ADDED" ? t("Open files") : t("Open");
}

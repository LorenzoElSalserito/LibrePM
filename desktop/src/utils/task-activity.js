import { statusLabel } from "./status-labels.js";
import { linkLabel } from "./code.js";

const FIELD_LABELS = {
    title: "Title",
    type: "Type",
    priority: "Priority",
    assignee: "Assignee",
    deadline: "Deadline",
    plannedStart: "Planned start",
    plannedFinish: "Planned finish",
    schedulingMode: "Scheduling",
    estimatedEffort: "Estimated effort",
    parent: "Parent task",
    sprint: "Iteration",
    version: "Version",
};

const RELATION_LABELS = {
    RELATES: "Relates to",
    DUPLICATES: "Duplicates",
    DUPLICATED_BY: "Duplicated by",
    BLOCKS: "Blocks",
    BLOCKED_BY: "Blocked by",
};

function value(t, field, raw, locale) {
    if (raw === null || raw === undefined || raw === "") return "—";
    if (field === "type") return t(raw);
    if (field === "schedulingMode") return t(raw === "MANUAL" ? "Manual" : "Automatic");
    if (field === "status" || field === "priority") return statusLabel(t, raw);
    if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/.test(raw)) {
        return new Date(raw).toLocaleString(locale, { dateStyle: "medium", timeStyle: "short" });
    }
    if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
        return new Date(`${raw}T00:00:00`).toLocaleDateString(locale, { dateStyle: "medium" });
    }
    return String(raw);
}

/** One sentence for an activity entry from `GET …/tasks/{id}/activity`. */
export function activityText(t, entry, locale) {
    const d = entry.details || {};
    switch (entry.action) {
        case "CREATED":
            return t("Created the task");
        case "STATUS_CHANGED":
            return t("Changed status from {{from}} to {{to}}", {
                from: value(t, "status", d.oldValue, locale), to: value(t, "status", d.newValue, locale),
            });
        case "UPDATED":
            if (d.field === "description") return t("Changed the description");
            if (d.field === "project") return t("Moved to another project");
            if (FIELD_LABELS[d.field]) {
                return t("Changed {{field}} from {{from}} to {{to}}", {
                    field: t(FIELD_LABELS[d.field]),
                    from: value(t, d.field, d.oldValue, locale),
                    to: value(t, d.field, d.newValue, locale),
                });
            }
            return t("Updated the task");
        case "COMMENTED":
            return t("Added a comment");
        // Without taskTitle the other task is one this reader cannot open: its title is not shown.
        case "RELATION_ADDED":
            if (d.taskTitle == null) return t("activity.relationAddedHidden", { relation: t(RELATION_LABELS[d.relation] || d.relation) });
            return t("Added relation {{relation}} {{title}}", { relation: t(RELATION_LABELS[d.relation] || d.relation), title: d.taskTitle });
        case "RELATION_REMOVED":
            if (d.taskTitle == null) return t("activity.relationRemovedHidden", { relation: t(RELATION_LABELS[d.relation] || d.relation) });
            return t("Removed relation {{relation}} {{title}}", { relation: t(RELATION_LABELS[d.relation] || d.relation), title: d.taskTitle });
        case "ARCHIVED":
            return t("Archived the task");
        case "RESTORED":
            return t("Restored the task");
        case "CODE_LINKED":
            return t("code.activity.linked", { what: linkLabel(t, { kind: d.kind, ref: String(d.ref ?? "") }), repository: d.repository });
        case "CODE_MERGED":
            return t("code.activity.merged", { what: linkLabel(t, { kind: d.kind, ref: String(d.ref ?? "") }), repository: d.repository });
        default:
            return t("Updated the task");
    }
}

/** How a relation from `GET …/tasks/{id}/relations` reads from the task being viewed. */
export function relationLabel(t, relation) {
    if (relation.type === "DUPLICATES") {
        return relation.direction === "OUTGOING" ? t("Duplicates") : t("Duplicated by");
    }
    return t("Relates to");
}

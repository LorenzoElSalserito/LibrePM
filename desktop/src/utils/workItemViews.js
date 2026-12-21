/**
 * Filtering, sorting and grouping of a project's tasks for the table view, and the saved form of a view.
 * Pure functions: the page passes the tasks it loaded and the labels it shows.
 */

export const COLUMNS = ["reference", "title", "type", "status", "priority", "assignee", "deadline", "estimate"];
export const DEFAULT_COLUMNS = ["reference", "title", "status", "priority", "assignee", "deadline"];
export const GROUPS = ["status", "type", "priority", "assignee"];
/** Translation keys of the column headings. */
export const COLUMN_LABELS = Object.freeze({
    reference: "Code", title: "Title", type: "Type", status: "Status", priority: "Priority",
    assignee: "Assignee", deadline: "Deadline", estimate: "Estimate",
});

export const EMPTY_FILTERS = Object.freeze({ text: "", types: [], statuses: [], priorities: [], assignees: [], overdue: false });
export const DEFAULT_VIEW = Object.freeze({ filters: EMPTY_FILTERS, sort: { key: "reference", direction: "asc" }, group: null, columns: DEFAULT_COLUMNS });

/** Late as the server counts it (deadline passed, status not completed); archived tasks never are. */
export function isOverdue(task) {
    return Boolean(task.isOverdue) && !task.archived;
}

/** The value a task shows, and is sorted and grouped by, in a column; assignees come from `names` (id → name). */
export function valueOf(task, key, names = {}) {
    switch (key) {
        case "reference": return task.referenceNumber ?? null;
        case "title": return task.title ?? "";
        case "type": return task.type ?? null;
        case "status": return task.statusName ?? null;
        case "priority": return task.priorityName ?? null;
        case "assignee": return task.assignedToId ? (names[task.assignedToId] ?? null) : null;
        case "deadline": return task.deadline ?? null;
        case "estimate": return estimateHours(task);
        default: return null;
    }
}

/**
 * Estimated hours of a task: the advanced planning hours when set, otherwise the main estimate, which the server
 * keeps in minutes (also computed from the dates).
 */
export function estimateHours(task) {
    if (task.estimatedEffortHours != null) return task.estimatedEffortHours;
    return task.estimatedEffort != null ? task.estimatedEffort / 60 : null;
}

/** The estimate as "N h" (one decimal at most), or a dash. */
export function formatHours(t, task, locale) {
    const hours = estimateHours(task);
    return hours == null ? "—" : t("{{hours}} h", { hours: hours.toLocaleString(locale, { maximumFractionDigits: 1 }) });
}

export function hasFilters(filters) {
    return Boolean(filters.text.trim()) || filters.overdue
        || ["types", "statuses", "priorities", "assignees"].some((key) => filters[key].length > 0);
}

/** Tasks matching every active filter; an empty list in a filter means «any». "" in assignees means «unassigned». */
export function filterTasks(tasks, filters) {
    const text = filters.text.trim().toLocaleLowerCase();
    return tasks.filter((task) =>
        (!text || `${task.title ?? ""} ${task.description ?? ""}`.toLocaleLowerCase().includes(text))
        && (filters.types.length === 0 || filters.types.includes(task.type))
        && (filters.statuses.length === 0 || filters.statuses.includes(task.statusName))
        && (filters.priorities.length === 0 || filters.priorities.includes(task.priorityName))
        && (filters.assignees.length === 0 || filters.assignees.includes(task.assignedToId ?? ""))
        && (!filters.overdue || isOverdue(task)));
}

/** Priority sorts by level, not by name; empty values always go last, whatever the direction. */
function compare(a, b, key, names, collator) {
    if (key === "priority") return (a.priorityLevel ?? 0) - (b.priorityLevel ?? 0);
    const left = valueOf(a, key, names);
    const right = valueOf(b, key, names);
    if (typeof left === "number" && typeof right === "number") return left - right;
    return collator.compare(String(left), String(right));
}

export function sortTasks(tasks, sort, names = {}, locale = undefined) {
    const collator = { compare: (x, y) => x.localeCompare(y, locale, { numeric: true, sensitivity: "base" }) };
    const sign = sort.direction === "desc" ? -1 : 1;
    return [...tasks].sort((a, b) => {
        const emptyA = valueOf(a, sort.key, names) === null;
        const emptyB = valueOf(b, sort.key, names) === null;
        if (emptyA !== emptyB) return emptyA ? 1 : -1;
        return (emptyA ? 0 : sign * compare(a, b, sort.key, names, collator)) || (a.sortOrder ?? 0) - (b.sortOrder ?? 0);
    });
}

/**
 * Groups in the order their first task appears (so a sorted list keeps its order inside and across groups),
 * tasks without a value last. Each group: { key, value (null when empty), tasks }.
 */
export function groupTasks(tasks, key, names = {}) {
    const groups = new Map();
    for (const task of tasks) {
        const value = valueOf(task, key, names);
        const id = value === null ? "\u0000none" : String(value);
        if (!groups.has(id)) groups.set(id, { key: id, value, tasks: [] });
        groups.get(id).tasks.push(task);
    }
    const all = [...groups.values()];
    return [...all.filter((group) => group.value !== null), ...all.filter((group) => group.value === null)];
}

/** A view as the server stores it (JSON strings), and back; unknown or broken parts fall back to the defaults. */
export function toSavedView(view, name, projectId) {
    return {
        name,
        projectId,
        viewType: "TABLE",
        filtersJson: JSON.stringify(view.filters),
        sortJson: JSON.stringify(view.sort),
        groupingJson: JSON.stringify(view.group),
        columnsJson: JSON.stringify(view.columns),
    };
}

function parse(text, fallback) {
    try { return text ? JSON.parse(text) : fallback; } catch { return fallback; }
}

const listOf = (value) => (Array.isArray(value) ? value.filter((item) => typeof item === "string") : []);

export function fromSavedView(saved) {
    const filters = parse(saved.filtersJson, {});
    const sort = parse(saved.sortJson, {});
    const group = parse(saved.groupingJson, null);
    const columns = listOf(parse(saved.columnsJson, [])).filter((column) => COLUMNS.includes(column));
    return {
        filters: {
            text: typeof filters.text === "string" ? filters.text : "",
            types: listOf(filters.types),
            statuses: listOf(filters.statuses),
            priorities: listOf(filters.priorities),
            assignees: listOf(filters.assignees),
            overdue: filters.overdue === true,
        },
        sort: { key: COLUMNS.includes(sort.key) ? sort.key : DEFAULT_VIEW.sort.key, direction: sort.direction === "desc" ? "desc" : "asc" },
        group: GROUPS.includes(group) ? group : null,
        columns: columns.includes("title") ? columns : ["title", ...columns],
    };
}

/** Width of the table side of the split view, kept per user on this computer. */
export const SPLIT = Object.freeze({ min: 30, max: 75, initial: 60, step: 5 });

export function splitKey(userId) {
    return `librepm_split_width:${userId}`;
}

export function clampSplit(value) {
    const number = value === null || value === undefined || value === "" ? NaN : Number(value);
    if (!Number.isFinite(number)) return SPLIT.initial;
    return Math.min(SPLIT.max, Math.max(SPLIT.min, Math.round(number)));
}

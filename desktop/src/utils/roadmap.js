// Roadmap and calendar helpers: they arrange records read from the backend and copy nothing.

/** Roadmap items grouped by the month they start in, in date order; undated items last. */
export function roadmapMonths(items, locale, undatedLabel) {
    const groups = new Map();
    for (const item of items || []) {
        const key = item.start ? item.start.slice(0, 7) : "undated";
        if (!groups.has(key)) groups.set(key, []);
        groups.get(key).push(item);
    }
    return [...groups.keys()]
        .sort((a, b) => (a === "undated") - (b === "undated") || a.localeCompare(b))
        .map((key) => ({
            key,
            label: key === "undated" ? undatedLabel
                : new Date(`${key}-01T00:00:00`).toLocaleDateString(locale, { month: "long", year: "numeric" }),
            items: groups.get(key),
        }));
}

const day = (iso) => new Date(`${iso}T00:00:00`);
const nextDay = (date) => new Date(date.getFullYear(), date.getMonth(), date.getDate() + 1);

/**
 * Calendar events from tasks and from the versions of the roadmap. A milestone is a task of type MILESTONE and is
 * marked as such; a version shows on its release day, or on its planned day until it is released. With
 * {@code projectNames} each title starts with its project's name.
 */
export function calendarEvents(tasks, roadmapItems, { now = new Date(), projectNames = null, versionLabel = "Version" } = {}) {
    const prefix = (projectId) => (projectNames ? `${projectNames[projectId] || ""}: ` : "");
    // A deadline is missed once its day is over: a task due today is not late yet.
    const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const events = [];
    for (const task of tasks || []) {
        if (task.archived) continue;
        const closed = task.statusName === "DONE" || task.statusName === "CANCELLED";
        const deadline = task.deadline ? day(task.deadline) : null;
        const milestone = task.type === "MILESTONE";
        const base = {
            id: task.id,
            title: `${milestone ? "◆ " : ""}${prefix(task.projectId)}${task.title}`,
            allDay: true,
            resource: task,
            kind: milestone ? "milestone" : "task",
            isOverdue: Boolean(deadline && deadline < startOfToday && !closed),
        };
        if (task.plannedStart && (task.plannedFinish || milestone)) {
            const start = new Date(task.plannedStart);
            const finish = milestone ? start : new Date(task.plannedFinish);
            // react-big-calendar treats the end of an all-day event as exclusive.
            events.push({ ...base, start, end: nextDay(finish) });
        } else if (deadline) {
            events.push({ ...base, start: deadline, end: nextDay(deadline) });
        }
    }
    for (const item of roadmapItems || []) {
        if (item.kind !== "VERSION" || !item.start) continue;
        const date = day(item.start);
        events.push({
            id: `version-${item.id}`,
            title: `${prefix(item.projectId)}${versionLabel} ${item.name}`,
            start: date,
            end: nextDay(date),
            allDay: true,
            resource: item,
            kind: "version",
            isOverdue: false,
        });
    }
    return events;
}

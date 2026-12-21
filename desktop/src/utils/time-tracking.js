/** Kinds of work a time entry records, in the order the forms offer them (TimeEntry.Activity on the server). */
export const ACTIVITIES = ["WORK", "MEETING", "REVIEW", "TRAVEL", "TRAINING", "SUPPORT", "OTHER"];

/** Past this many minutes a running timer was probably forgotten: the stop dialog says so. */
export const FORGOTTEN_MINUTES = 12 * 60;

/** The longest entry the server accepts. */
export const MAX_ENTRY_MINUTES = 24 * 60;

/** The person's local day as YYYY-MM-DD (not the UTC day, which differs around midnight). */
export function localDay(date = new Date()) {
    const pad = (n) => String(n).padStart(2, "0");
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** Whole minutes since a start instant, at least one. */
export function elapsedMinutes(startedAt, now = Date.now()) {
    return Math.max(1, Math.round((now - new Date(startedAt).getTime()) / 60000));
}

/** HH:MM:SS of a running timer. */
export function clock(startedAt, now = Date.now()) {
    const seconds = Math.max(0, Math.floor((now - new Date(startedAt).getTime()) / 1000));
    const pad = (n) => String(n).padStart(2, "0");
    return `${pad(Math.floor(seconds / 3600))}:${pad(Math.floor((seconds % 3600) / 60))}:${pad(seconds % 60)}`;
}

/** "2 h 05 min", "45 min": a duration in the words of the interface. */
export function formatMinutes(minutes, t) {
    const total = Math.max(0, Math.round(minutes || 0));
    const h = Math.floor(total / 60);
    const m = total % 60;
    if (h === 0) return t("{{m}} min", { m });
    return t("{{h}} h {{m}} min", { h, m: String(m).padStart(2, "0") });
}

/** Minutes per kind of work, in catalogue order, leaving out the kinds with nothing recorded. */
export function totalsByActivity(entries) {
    const totals = new Map(ACTIVITIES.map((a) => [a, 0]));
    for (const entry of entries) {
        const kind = totals.has(entry.activity) ? entry.activity : "OTHER";
        totals.set(kind, totals.get(kind) + (entry.durationMinutes || 0));
    }
    return ACTIVITIES.filter((a) => totals.get(a) > 0).map((activity) => ({ activity, minutes: totals.get(activity) }));
}

/** Entries grouped by day, newest day first. */
export function groupByDay(entries) {
    const days = new Map();
    for (const entry of entries) {
        const day = entry.entryDate || "";
        if (!days.has(day)) days.set(day, []);
        days.get(day).push(entry);
    }
    return [...days.entries()].sort(([a], [b]) => b.localeCompare(a)).map(([day, items]) => ({
        day, entries: items, minutes: items.reduce((sum, e) => sum + (e.durationMinutes || 0), 0),
    }));
}

/** Estimated work still to do: the part of the estimate the progress has not covered. */
export function remainingHours(estimateHours, progress) {
    const estimate = Number(estimateHours);
    if (estimateHours === "" || estimateHours == null || !(estimate > 0)) return null;
    const done = Math.max(0, Math.min(100, Number(progress) || 0));
    return Math.round(estimate * (100 - done)) / 100;
}

/** The progress a task shows: 100 once done, otherwise what was set (0 when nobody set it). */
export function displayProgress(task) {
    if (task?.statusName === "DONE" || task?.statusName === "COMPLETED") return 100;
    return Math.min(100, Math.max(0, Math.round(task?.progress ?? 0)));
}

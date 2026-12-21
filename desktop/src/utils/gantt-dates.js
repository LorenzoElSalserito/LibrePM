const pad = (value) => String(value).padStart(2, "0");
const localDate = (date) => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;

function timeOf(value, fallback) {
    const match = typeof value === "string" ? /T(\d{2}:\d{2})(:\d{2})?/.exec(value) : null;
    return match ? `${match[1]}${match[2] || ":00"}` : fallback;
}

/**
 * Dates to save after a bar was moved or stretched on the chart. The chart works in whole days: the new days are
 * kept with the times of day the task already had (9:00 and 17:00 when it had none), so a move does not change the
 * hours of the working day.
 * @param {{plannedStart?: string|null, plannedFinish?: string|null}} saved the dates stored on the server
 * @param {Date} start first day of the bar
 * @param {Date} end last moment of the bar (the library reports one second before the next day)
 */
export function draggedDates(saved, start, end) {
    const first = localDate(start);
    const last = localDate(end < start ? start : end);
    return {
        plannedStart: `${first}T${timeOf(saved?.plannedStart, "09:00:00")}`,
        plannedFinish: `${last}T${timeOf(saved?.plannedFinish, "17:00:00")}`,
    };
}

/** Approved start and finish of each task in a baseline, by task id. */
export function baselineDates(baseline) {
    return new Map((baseline?.taskSnapshots || [])
        .filter((snapshot) => snapshot.taskId)
        .map((snapshot) => [String(snapshot.taskId), { start: snapshot.plannedStart, finish: snapshot.plannedFinish }]));
}

/** Minutes of one working day: the server counts lag in working days of eight hours. */
export const DAY_MINUTES = 480;

/** Link types and the label each one shows. */
export const LINK_TYPES = {
    FINISH_TO_START: "Finish to start",
    START_TO_START: "Start to start",
    FINISH_TO_FINISH: "Finish to finish",
    START_TO_FINISH: "Start to finish",
};

/** Lag of a link in working days; negative when the successor overlaps its predecessor. */
export const lagDays = (link) => Math.round(((link?.lag || 0) - (link?.lead || 0)) / DAY_MINUTES);

// Meeting helpers: times as typed in the app (local, to the minute), the calendar events and the agenda's length.

/** The tone of each meeting state in a status chip. */
export const MEETING_TONES = { PLANNED: "primary", HELD: "success", CANCELLED: "neutral" };

/** A local date-time string (YYYY-MM-DDTHH:MM[:SS]) as a Date in the reader's time zone. */
export function localDate(value) {
    const [day, time = "00:00"] = String(value).split("T");
    const [y, m, d] = day.split("-").map(Number);
    const [hh, mm] = time.split(":").map(Number);
    return new Date(y, m - 1, d, hh, mm);
}

/** { date: "YYYY-MM-DD", time: "HH:MM" } from a local date-time string; empty parts for none. */
export function splitLocal(value) {
    if (!value) return { date: "", time: "" };
    const [date, time = ""] = String(value).split("T");
    return { date, time: time.slice(0, 5) };
}

/** A day moved by as many days as another day moved from `from` to `to` (YYYY-MM-DD, calendar days). */
export function shiftDay(day, from, to) {
    const moved = Date.parse(`${day}T00:00Z`) + Date.parse(`${to}T00:00Z`) - Date.parse(`${from}T00:00Z`);
    return Number.isNaN(moved) ? to : new Date(moved).toISOString().slice(0, 10);
}

/** When a meeting takes place, as the reader's locale writes it: "Monday 1 March 2027, 10:00–11:30". */
export function meetingWhen(meeting, locale) {
    const start = localDate(meeting.startsAt);
    const end = localDate(meeting.endsAt);
    const day = (date) => date.toLocaleDateString(locale, { dateStyle: "full" });
    const time = (date) => date.toLocaleTimeString(locale, { timeStyle: "short" });
    const sameDay = start.toDateString() === end.toDateString();
    return `${day(start)}, ${time(start)}–${sameDay ? "" : `${day(end)}, `}${time(end)}`;
}

/** Upcoming meetings (not yet over) first in time order, then the past ones from the latest. */
export function meetingGroups(meetings, now = new Date()) {
    const upcoming = [];
    const past = [];
    for (const meeting of meetings || []) (localDate(meeting.endsAt) >= now ? upcoming : past).push(meeting);
    upcoming.sort((a, b) => a.startsAt.localeCompare(b.startsAt));
    past.sort((a, b) => b.startsAt.localeCompare(a.startsAt));
    return { upcoming, past };
}

/** Minutes planned in the agenda, and how many the meeting lasts. */
export function agendaLength(meeting) {
    const planned = (meeting.sections || []).flatMap((s) => s.items || [])
        .reduce((sum, item) => sum + (item.durationMinutes || 0), 0);
    const available = Math.round((localDate(meeting.endsAt) - localDate(meeting.startsAt)) / 60000);
    return { planned, available };
}

/** Calendar events for meetings, at their times; with project names, each title says which project. */
export function meetingEvents(meetings, { projectNames = null } = {}) {
    return (meetings || []).map((meeting) => ({
        id: `meeting-${meeting.id}`,
        title: `${projectNames ? `${projectNames[meeting.projectId] || ""}: ` : ""}${meeting.title}`,
        start: localDate(meeting.startsAt),
        end: localDate(meeting.endsAt),
        allDay: false,
        resource: meeting,
        kind: "meeting",
        isOverdue: false,
    }));
}

/** The body of a new meeting from the form: with a repetition, a series. */
export function newMeetingBody(form) {
    const body = {
        title: form.title.trim(),
        startsAt: `${form.date}T${form.start}`,
        endsAt: `${form.date}T${form.end}`,
        location: form.location.trim() || null,
    };
    if (form.repeat) {
        const [frequency, interval] = form.repeat.split(":");
        body.recurrence = { frequency, interval: Number(interval) };
        if (form.ends === "until") body.recurrence.until = form.until;
        else body.recurrence.count = Number(form.count);
    }
    return body;
}

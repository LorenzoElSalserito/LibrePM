import test from "node:test";
import assert from "node:assert/strict";
import { agendaLength, localDate, meetingEvents, meetingGroups, meetingWhen, newMeetingBody, shiftDay, splitLocal } from "../src/utils/meetings.js";

test("meeting times stay local and to the minute", () => {
    const date = localDate("2027-03-01T10:30");
    assert.equal(date.getHours(), 10);
    assert.equal(date.getMinutes(), 30);
    assert.equal(date.getDate(), 1);
    assert.deepEqual(splitLocal("2027-03-01T10:30:00"), { date: "2027-03-01", time: "10:30" });
    assert.deepEqual(splitLocal(null), { date: "", time: "" });
});

test("when a meeting takes place is written in the reader's language", () => {
    const meeting = { startsAt: "2027-03-01T10:00", endsAt: "2027-03-01T11:30" };
    assert.match(meetingWhen(meeting, "en-GB"), /^Monday,? 1 March 2027, 10:00–11:30$/);
    assert.match(meetingWhen(meeting, "it-IT"), /^lunedì,? 1 marzo 2027, 10:00–11:30$/);
    assert.match(meetingWhen({ startsAt: "2027-03-01T22:00", endsAt: "2027-03-02T01:00" }, "en-GB"), /–Tuesday,? 2 March 2027, 01:00$/);
});

test("upcoming meetings come in time order, past ones from the latest", () => {
    const now = new Date(2027, 2, 10, 12, 0);
    const { upcoming, past } = meetingGroups([
        { id: "a", startsAt: "2027-03-01T10:00", endsAt: "2027-03-01T11:00" },
        { id: "b", startsAt: "2027-03-20T10:00", endsAt: "2027-03-20T11:00" },
        { id: "c", startsAt: "2027-03-10T11:00", endsAt: "2027-03-10T13:00" },
        { id: "d", startsAt: "2027-03-05T10:00", endsAt: "2027-03-05T11:00" },
    ], now);
    assert.deepEqual(upcoming.map((m) => m.id), ["c", "b"], "a meeting still going on is upcoming");
    assert.deepEqual(past.map((m) => m.id), ["d", "a"]);
    assert.deepEqual(meetingGroups(null, now), { upcoming: [], past: [] });
});

test("the agenda's minutes are compared with the meeting's length", () => {
    assert.deepEqual(agendaLength({ startsAt: "2027-03-01T10:00", endsAt: "2027-03-01T11:30", sections: [
        { items: [{ durationMinutes: 30 }, { durationMinutes: null }] }, { items: [{ durationMinutes: 75 }] }] }),
    { planned: 105, available: 90 });
    assert.deepEqual(agendaLength({ startsAt: "2027-03-01T10:00", endsAt: "2027-03-01T10:15" }), { planned: 0, available: 15 });
});

test("meetings are calendar events at their times, named by project when asked", () => {
    const [event] = meetingEvents([{ id: "m", projectId: "p", title: "Avvio", startsAt: "2027-03-01T10:00", endsAt: "2027-03-01T11:00" }],
        { projectNames: { p: "Biblioteca" } });
    assert.equal(event.id, "meeting-m");
    assert.equal(event.title, "Biblioteca: Avvio");
    assert.equal(event.kind, "meeting");
    assert.equal(event.allDay, false);
    assert.equal(event.end.getHours(), 11);
    assert.equal(meetingEvents([{ id: "m", title: "Avvio", startsAt: "2027-03-01T10:00", endsAt: "2027-03-01T11:00" }])[0].title, "Avvio");
});

test("a new meeting is one meeting or a series ending on a day or after a number of meetings", () => {
    const form = { title: " Punto ", date: "2027-03-01", start: "09:30", end: "10:00", location: " ", repeat: "", ends: "count", count: "4", until: "" };
    assert.deepEqual(newMeetingBody(form), { title: "Punto", startsAt: "2027-03-01T09:30", endsAt: "2027-03-01T10:00", location: null });
    assert.deepEqual(newMeetingBody({ ...form, repeat: "WEEKLY:2" }).recurrence, { frequency: "WEEKLY", interval: 2, count: 4 });
    assert.deepEqual(newMeetingBody({ ...form, repeat: "MONTHLY:1", ends: "until", until: "2027-12-31" }).recurrence,
        { frequency: "MONTHLY", interval: 1, until: "2027-12-31" });
});

test("moving a meeting to another day moves its end by as many days", () => {
    assert.equal(shiftDay("2027-03-01", "2027-03-01", "2027-03-08"), "2027-03-08");
    assert.equal(shiftDay("2027-03-02", "2027-03-01", "2027-03-08"), "2027-03-09", "past midnight it still ends the day after");
    assert.equal(shiftDay("2027-03-31", "2027-03-30", "2027-10-30"), "2027-10-31", "calendar days, across a clock change");
    assert.equal(shiftDay("2027-03-01", "2027-03-01", ""), "", "an empty day is left to the server to refuse");
});

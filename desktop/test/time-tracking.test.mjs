import test from "node:test";
import assert from "node:assert/strict";
import { ACTIVITIES, clock, displayProgress, elapsedMinutes, formatMinutes, groupByDay, localDay, remainingHours, totalsByActivity } from "../src/utils/time-tracking.js";

const t = (key, values = {}) => key.replace(/\{\{(\w+)\}\}/g, (_, name) => String(values[name]));

test("the local day is the calendar day of the person, not the UTC one", () => {
    assert.equal(localDay(new Date(2026, 11, 31, 23, 50)), "2026-12-31");
    assert.equal(localDay(new Date(2027, 0, 1, 0, 5)), "2027-01-01");
});

test("a running timer counts whole minutes, at least one, and shows its clock", () => {
    const start = new Date(2026, 11, 12, 9, 0, 0).getTime();
    assert.equal(elapsedMinutes(start, start + 10_000), 1);
    assert.equal(elapsedMinutes(start, start + 89 * 60_000 + 40_000), 90);
    assert.equal(clock(start, start + 3_725_000), "01:02:05");
    assert.equal(clock(start, start - 5_000), "00:00:00");
});

test("durations read as hours and minutes", () => {
    assert.equal(formatMinutes(45, t), "45 min");
    assert.equal(formatMinutes(125, t), "2 h 05 min");
    assert.equal(formatMinutes(0, t), "0 min");
});

test("totals by kind follow the catalogue and leave out empty kinds", () => {
    const totals = totalsByActivity([
        { activity: "MEETING", durationMinutes: 30 }, { activity: "WORK", durationMinutes: 60 },
        { activity: "MEETING", durationMinutes: 15 }, { activity: "UNKNOWN", durationMinutes: 5 },
    ]);
    assert.deepEqual(totals, [{ activity: "WORK", minutes: 60 }, { activity: "MEETING", minutes: 45 }, { activity: "OTHER", minutes: 5 }]);
    assert.equal(ACTIVITIES.length, 7);
});

test("entries group by day, newest first, with the day total", () => {
    const days = groupByDay([
        { id: "a", entryDate: "2026-12-10", durationMinutes: 20 },
        { id: "b", entryDate: "2026-12-12", durationMinutes: 30 },
        { id: "c", entryDate: "2026-12-10", durationMinutes: 40 },
    ]);
    assert.deepEqual(days.map((d) => [d.day, d.minutes, d.entries.length]), [["2026-12-12", 30, 1], ["2026-12-10", 60, 2]]);
});

test("a done task shows complete; otherwise the progress set, within 0-100", () => {
    assert.equal(displayProgress({ statusName: "DONE", progress: 20 }), 100);
    assert.equal(displayProgress({ statusName: "IN_PROGRESS", progress: 42.4 }), 42);
    assert.equal(displayProgress({ statusName: "TODO", progress: null }), 0);
    assert.equal(displayProgress({ progress: 140 }), 100);
});

test("remaining work is the part of the estimate the progress has not covered", () => {
    assert.equal(remainingHours(10, 40), 6);
    assert.equal(remainingHours("7.5", ""), 7.5);
    assert.equal(remainingHours(8, 100), 0);
    assert.equal(remainingHours("", 50), null);
    assert.equal(remainingHours(0, 50), null);
});

import test from "node:test";
import assert from "node:assert/strict";
import { calendarEvents, roadmapMonths } from "../src/utils/roadmap.js";
import { NO_VERSION, columnKey, fieldChange } from "../src/utils/board.js";

test("roadmap months follow the dates, undated items come last", () => {
    const months = roadmapMonths([
        { kind: "VERSION", id: "v", start: "2027-03-10" },
        { kind: "MILESTONE", id: "m", start: null },
        { kind: "ITERATION", id: "i", start: "2027-01-05", end: "2027-01-19" },
        { kind: "MILESTONE", id: "m2", start: "2027-03-01" },
    ], "en-GB", "No date");
    assert.deepEqual(months.map((m) => m.key), ["2027-01", "2027-03", "undated"]);
    assert.equal(months[0].label, "January 2027");
    assert.equal(months[2].label, "No date");
    assert.deepEqual(months[1].items.map((i) => i.id), ["v", "m2"]);
    assert.deepEqual(roadmapMonths(null, "en-GB", "-"), []);
});

test("calendar events mark milestones and versions, skip archived tasks and name projects when asked", () => {
    const now = new Date("2027-02-01T00:00:00");
    const events = calendarEvents([
        { id: "a", title: "Late", deadline: "2027-01-10", statusName: "TODO", projectId: "p1" },
        { id: "b", title: "Done late", deadline: "2027-01-10", statusName: "DONE", projectId: "p1" },
        { id: "c", title: "Gate", type: "MILESTONE", plannedStart: "2027-02-03T09:00:00", projectId: "p2" },
        { id: "d", title: "Hidden", deadline: "2027-02-03", archived: true, projectId: "p1" },
        { id: "e", title: "Span", plannedStart: "2027-02-01T09:00:00", plannedFinish: "2027-02-04T17:00:00", projectId: "p1" },
        { id: "f", title: "Undated", projectId: "p1" },
        { id: "g", title: "Due today", deadline: "2027-02-01", statusName: "TODO", projectId: "p1" },
    ], [
        { kind: "VERSION", id: "v1", name: "1.0", start: "2027-02-20", projectId: "p2" },
        { kind: "VERSION", id: "v2", name: "2.0", start: null, projectId: "p2" },
        { kind: "MILESTONE", id: "c", name: "Gate", start: "2027-02-03", projectId: "p2" },
    ], { now, projectNames: { p1: "Alpha", p2: "Beta" }, versionLabel: "Version" });
    const byId = Object.fromEntries(events.map((e) => [e.id, e]));
    assert.deepEqual(Object.keys(byId).sort(), ["a", "b", "c", "e", "g", "version-v1"]);
    assert.equal(byId.a.isOverdue, true);
    assert.equal(byId.b.isOverdue, false);
    assert.equal(byId.g.isOverdue, false, "a task due today is not late yet");
    assert.equal(byId.c.kind, "milestone");
    assert.equal(byId.c.title, "◆ Beta: Gate");
    assert.equal(byId.c.end.getDate(), 4);
    assert.equal(byId.e.end.getDate(), 5, "the end of an all-day event is exclusive");
    assert.equal(byId["version-v1"].kind, "version");
    assert.equal(byId["version-v1"].title, "Beta: Version 1.0");
    assert.equal(calendarEvents([{ id: "x", title: "T", deadline: "2027-02-03" }], [])[0].title, "T");
});

test("the board groups by version and moving a card sets or clears it", () => {
    assert.equal(columnKey({ versionId: "v1" }, "version"), "v1");
    assert.equal(columnKey({ versionId: null }, "version"), NO_VERSION);
    assert.deepEqual(fieldChange("version", "v2"), { versionId: "v2" });
    assert.deepEqual(fieldChange("version", NO_VERSION), { versionId: "" });
});

test("the task history names the version a task moved to", async () => {
    const { activityText } = await import("../src/utils/task-activity.js");
    const t = (key, values) => (values ? key.replace(/\{\{(\w+)\}\}/g, (_, name) => values[name]) : key);
    assert.equal(activityText(t, { action: "UPDATED", details: { field: "version", oldValue: null, newValue: "Alfa 1" } }, "en-GB"),
        "Changed Version from — to Alfa 1");
});

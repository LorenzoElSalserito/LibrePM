import { test } from "node:test";
import assert from "node:assert/strict";
import {
    DEFAULT_VIEW, EMPTY_FILTERS, clampSplit, estimateHours, filterTasks, formatHours, fromSavedView, groupTasks, hasFilters, isOverdue, sortTasks, splitKey, toSavedView,
} from "../src/utils/workItemViews.js";

const tasks = [
    { id: "a", referenceNumber: 3, title: "Bando regionale", type: "MILESTONE", statusName: "TODO", priorityName: "High", priorityLevel: 3, assignedToId: "u1", deadline: "2026-01-10", isOverdue: true, sortOrder: 2 },
    { id: "b", referenceNumber: 1, title: "Verbale", description: "riunione direttivo", type: "TASK", statusName: "DONE", priorityName: "Low", priorityLevel: 1, assignedToId: null, deadline: "2026-01-05", isOverdue: false, sortOrder: 0 },
    { id: "c", referenceNumber: 2, title: "Consegna finale", type: "MILESTONE", statusName: "IN_PROGRESS", priorityName: "Medium", priorityLevel: 2, assignedToId: "u2", deadline: null, isOverdue: false, sortOrder: 1 },
    { id: "d", referenceNumber: 4, title: "Archiviato", type: "MILESTONE", statusName: "TODO", priorityName: "High", priorityLevel: 3, assignedToId: "u1", deadline: "2025-12-01", isOverdue: true, archived: true, sortOrder: 3 },
];
const names = { u1: "Anna", u2: "Bruno" };
const ids = (list) => list.map((task) => task.id);

test("late means what the server says, and archived tasks are never late", () => {
    assert.deepEqual(tasks.filter(isOverdue).map((task) => task.id), ["a"]);
});

test("filters combine; empty lists mean any, '' means unassigned, text searches title and description", () => {
    assert.deepEqual(ids(filterTasks(tasks, EMPTY_FILTERS)), ["a", "b", "c", "d"]);
    assert.deepEqual(ids(filterTasks(tasks, { ...EMPTY_FILTERS, types: ["MILESTONE"], overdue: true })), ["a"]);
    assert.deepEqual(ids(filterTasks(tasks, { ...EMPTY_FILTERS, assignees: [""] })), ["b"]);
    assert.deepEqual(ids(filterTasks(tasks, { ...EMPTY_FILTERS, text: "  DIRETTIVO " })), ["b"]);
    assert.deepEqual(ids(filterTasks(tasks, { ...EMPTY_FILTERS, statuses: ["TODO", "DONE"], priorities: ["High"] })), ["a", "d"]);
    assert.equal(hasFilters(EMPTY_FILTERS), false);
    assert.equal(hasFilters({ ...EMPTY_FILTERS, text: "   " }), false);
    assert.equal(hasFilters({ ...EMPTY_FILTERS, overdue: true }), true);
});

test("sorting: numbers as numbers, priority by level, assignee by name, empty values last in both directions", () => {
    assert.deepEqual(ids(sortTasks(tasks, { key: "reference", direction: "asc" })), ["b", "c", "a", "d"]);
    assert.deepEqual(ids(sortTasks(tasks, { key: "priority", direction: "desc" })), ["a", "d", "c", "b"]);
    assert.deepEqual(ids(sortTasks(tasks, { key: "deadline", direction: "asc" })), ["d", "b", "a", "c"]);
    assert.deepEqual(ids(sortTasks(tasks, { key: "deadline", direction: "desc" })), ["a", "b", "d", "c"]);
    assert.deepEqual(ids(sortTasks(tasks, { key: "assignee", direction: "desc" }, names)), ["c", "a", "d", "b"]);
});

test("grouping keeps the sorted order and puts the tasks without a value last", () => {
    const sorted = sortTasks(tasks, { key: "reference", direction: "asc" });
    const groups = groupTasks(sorted, "assignee", names);
    assert.deepEqual(groups.map((group) => [group.value, ids(group.tasks)]), [["Bruno", ["c"]], ["Anna", ["a", "d"]], [null, ["b"]]]);
    assert.deepEqual(groupTasks(sorted, "type").map((group) => group.value), ["TASK", "MILESTONE"]);
});

test("a saved view round-trips, and broken or unknown parts fall back to safe defaults", () => {
    const view = { filters: { ...EMPTY_FILTERS, types: ["MILESTONE"], overdue: true }, sort: { key: "deadline", direction: "desc" }, group: "status", columns: ["title", "deadline"] };
    const saved = toSavedView(view, "Milestone in ritardo", "p1");
    assert.equal(saved.viewType, "TABLE");
    assert.equal(saved.projectId, "p1");
    assert.deepEqual(fromSavedView(saved), view);

    const broken = fromSavedView({ filtersJson: "{", sortJson: '{"key":"password","direction":"sideways"}', groupingJson: '"owner"', columnsJson: '["deadline","<img>"]' });
    assert.deepEqual(broken, { filters: EMPTY_FILTERS, sort: DEFAULT_VIEW.sort, group: null, columns: ["title", "deadline"] });
});

test("the split width is kept per user and always stays usable", () => {
    assert.equal(splitKey("u1"), "librepm_split_width:u1");
    assert.equal(clampSplit("62.4"), 62);
    assert.equal(clampSplit(10), 30);
    assert.equal(clampSplit(99), 75);
    assert.equal(clampSplit("abc"), 60);
    assert.equal(clampSplit(null), 60);
    assert.equal(clampSplit(""), 60);
});

test("the estimate uses the main estimate (minutes) unless planning hours are set, and sorts as hours", () => {
    const withEstimates = [
        { id: "x", sortOrder: 0, estimatedEffort: 90 },
        { id: "y", sortOrder: 1, estimatedEffortHours: 1 },
        { id: "z", sortOrder: 2 },
        { id: "w", sortOrder: 3, estimatedEffort: 600, estimatedEffortHours: 0.5 },
    ];
    assert.deepEqual(withEstimates.map(estimateHours), [1.5, 1, null, 0.5]);
    assert.deepEqual(ids(sortTasks(withEstimates, { key: "estimate", direction: "asc" }, {}, "en")), ["w", "y", "x", "z"]);
    assert.deepEqual(ids(sortTasks(withEstimates, { key: "estimate", direction: "desc" }, {}, "en")), ["x", "y", "w", "z"]);
    const t = (key, values) => key.replace("{{hours}}", values.hours);
    assert.equal(formatHours(t, { estimatedEffort: 100 }, "en"), "1.7 h");
    assert.equal(formatHours(t, {}, "en"), "—");
});

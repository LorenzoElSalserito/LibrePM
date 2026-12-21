import test from "node:test";
import assert from "node:assert/strict";
import {
    BACKLOG, UNASSIGNED, backlogTasks, columnKey, fieldChange, filterBySprint, sprintLoad, transitionAllowed, wipState,
} from "../src/utils/board.js";

const task = { id: "t1", statusId: "ts-todo", priorityId: "p-high", assignedToId: null, sprintId: null, type: null };

test("a task falls in the column of its field, with keys for no assignee and no sprint", () => {
    assert.equal(columnKey(task, "status"), "ts-todo");
    assert.equal(columnKey(task, "assignee"), UNASSIGNED);
    assert.equal(columnKey({ ...task, assignedToId: "u1" }, "assignee"), "u1");
    assert.equal(columnKey(task, "priority"), "p-high");
    assert.equal(columnKey(task, "sprint"), BACKLOG);
    assert.equal(columnKey({ ...task, sprintId: "s1" }, "sprint"), "s1");
    assert.equal(columnKey(task, "type"), "TASK");
});

test("moving a card changes only the field of its column; empty values clear it", () => {
    assert.deepEqual(fieldChange("status", "ts-done"), { statusId: "ts-done" });
    assert.deepEqual(fieldChange("assignee", UNASSIGNED), { assignedToId: "" });
    assert.deepEqual(fieldChange("assignee", "u2"), { assignedToId: "u2" });
    assert.deepEqual(fieldChange("priority", "p-low"), { priorityId: "p-low" });
    assert.deepEqual(fieldChange("sprint", BACKLOG), { sprintId: "" });
    assert.deepEqual(fieldChange("sprint", "s1"), { sprintId: "s1" });
    assert.deepEqual(fieldChange("type", "BUG"), { type: "BUG" });
});

test("a type with transitions moves only along them; other types and the same status stay free", () => {
    const transitions = [{ taskType: "BUG", fromStatusId: "ts-todo", toStatusId: "ts-in-progress" }];
    assert.equal(transitionAllowed(transitions, "BUG", "ts-todo", "ts-in-progress"), true);
    assert.equal(transitionAllowed(transitions, "BUG", "ts-todo", "ts-done"), false);
    assert.equal(transitionAllowed(transitions, "BUG", "ts-todo", "ts-todo"), true);
    assert.equal(transitionAllowed(transitions, "FEATURE", "ts-todo", "ts-done"), true);
    assert.equal(transitionAllowed(transitions, null, "ts-todo", "ts-done"), true);
});

test("WIP limits warn at and over the limit only", () => {
    assert.equal(wipState(3, 0), null);
    assert.equal(wipState(1, 2), null);
    assert.equal(wipState(2, 2), "at");
    assert.equal(wipState(3, 2), "over");
});

test("sprint filter, sprint load and backlog read the same tasks", () => {
    const sprints = [{ id: "s1", status: "ACTIVE", estimatedMinutes: 150, capacityHours: 5 }, { id: "s2", status: "PLANNED" }];
    const tasks = [{ id: "a", sprintId: "s1", statusId: "ts-todo" }, { id: "b", sprintId: null, statusId: "ts-todo" },
        { id: "c", sprintId: null, statusId: "ts-done" }, { id: "d", sprintId: null, statusId: "ts-todo", type: "SUMMARY_TASK" },
        { id: "e", sprintId: "s2", statusId: "ts-todo" }];
    assert.deepEqual(filterBySprint(tasks, "active", sprints).map((t) => t.id), ["a"]);
    assert.deepEqual(filterBySprint(tasks, BACKLOG, sprints).map((t) => t.id), ["b", "c", "d"]);
    assert.deepEqual(filterBySprint(tasks, "s2", sprints).map((t) => t.id), ["e"]);
    assert.equal(filterBySprint(tasks, "all", sprints).length, 5);
    assert.deepEqual(filterBySprint(tasks, "active", [{ id: "s2", status: "PLANNED" }]), []);
    assert.deepEqual(sprintLoad(sprints[0]), { committed: 2.5, capacity: 5, ratio: 0.5 });
    assert.equal(sprintLoad(sprints[1]).ratio, null);
    const statuses = [{ id: "ts-todo", category: "TODO" }, { id: "ts-done", category: "DONE" }];
    assert.deepEqual(backlogTasks(tasks, statuses).map((t) => t.id), ["b"]);
});

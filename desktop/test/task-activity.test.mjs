import { test } from "node:test";
import assert from "node:assert/strict";
import { activityText, relationLabel } from "../src/utils/task-activity.js";

const t = (key, vars = {}) => key.replace(/{{(\w+)}}/g, (_, name) => vars[name]);

test("field changes read as a sentence with translated labels and values", () => {
    assert.equal(activityText(t, { action: "UPDATED", details: { field: "type", oldValue: "TASK", newValue: "BUG" } }),
        "Changed Type from TASK to BUG");
    assert.equal(activityText(t, { action: "UPDATED", details: { field: "assignee", oldValue: null, newValue: "Ada" } }),
        "Changed Assignee from — to Ada");
    assert.equal(activityText(t, { action: "UPDATED", details: { field: "description" } }), "Changed the description");
});

test("status, comments and relations have their own sentences", () => {
    assert.equal(activityText(t, { action: "STATUS_CHANGED", details: { field: "status", oldValue: "Da fare", newValue: "Bloccato da cliente" } }),
        "Changed status from Da fare to Bloccato da cliente");
    assert.equal(activityText(t, { action: "COMMENTED", details: { noteId: "n1" } }), "Added a comment");
    assert.equal(activityText(t, { action: "RELATION_ADDED", details: { relation: "DUPLICATED_BY", taskTitle: "Login lento" } }),
        "Added relation Duplicated by Login lento");
    assert.equal(activityText(t, { action: "RELATION_REMOVED", details: { relation: "BLOCKS", taskTitle: "Rilascio" } }),
        "Removed relation Blocks Rilascio");
});

test("events without details and unknown actions stay readable", () => {
    assert.equal(activityText(t, { action: "CREATED" }), "Created the task");
    assert.equal(activityText(t, { action: "SYNCED", details: {} }), "Updated the task");
    assert.equal(activityText(t, { action: "UPDATED", details: { field: "fundingContext" } }), "Updated the task");
});

test("a duplicate reads differently from each side; relates reads the same", () => {
    assert.equal(relationLabel(t, { type: "DUPLICATES", direction: "OUTGOING" }), "Duplicates");
    assert.equal(relationLabel(t, { type: "DUPLICATES", direction: "INCOMING" }), "Duplicated by");
    assert.equal(relationLabel(t, { type: "RELATES", direction: "INCOMING" }), "Relates to");
});


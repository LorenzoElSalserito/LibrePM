import { test } from "node:test";
import assert from "node:assert/strict";
import { statusLabel } from "../src/utils/status-labels.js";

const t = (key) => `«${key}»`;

test("built-in statuses are translated, custom ones are shown exactly as typed", () => {
    assert.equal(statusLabel(t, "IN_PROGRESS"), "«In Progress»");
    assert.equal(statusLabel(t, "DONE"), "«Done»");
    // A custom name that happens to be an existing i18n key must not be translated.
    assert.equal(statusLabel(t, "Delete"), "Delete");
    assert.equal(statusLabel(t, "In attesa cliente"), "In attesa cliente");
    assert.equal(statusLabel(t, null), "«To Do»");
});

import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

// The chart library writes English months; the page replaces each one with the name Intl gives for the reader's language.
test("every English month of the chart library has a name to take its place", () => {
    const source = fs.readFileSync(new URL("../node_modules/frappe-gantt/src/date_utils.js", import.meta.url), "utf8");
    const english = /\n {4}en: \[([^\]]+)\]/.exec(source)[1].match(/[A-Z][a-z]+/g);
    const names = Array.from({ length: 12 }, (_, index) => new Date(Date.UTC(2026, index, 1)).toLocaleDateString("en", { month: "long", timeZone: "UTC" }));
    assert.deepEqual(english, names);
});

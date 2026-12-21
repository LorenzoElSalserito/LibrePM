import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const meta = require("../scripts/lib/release-meta.cjs");

const CHANGELOG = `# Changelog

## [Unreleased]

- Added: Something new.

## [1.0.1] - 2026-01-02

- Fixed: A crash
  when saving.
- Changed: Faster start.

## [1.0.0] - 2026-01-01

### Added
- First release.
`;

test("a version's entries come from its own CHANGELOG section, wrapped lines joined and categories kept", () => {
    assert.deepEqual(meta.sectionEntries(CHANGELOG, "1.0.1"), ["Fixed: A crash when saving.", "Changed: Faster start."]);
    assert.deepEqual(meta.sectionEntries(CHANGELOG, "1.0.0"), ["Added: First release."]);
    assert.equal(meta.sectionEntries(CHANGELOG, "9.9.9"), null);
    // The dots of a version are literal: 1.0.0 must not match a heading like 1x0y0.
    assert.equal(meta.sectionEntries("## [1x0y0] - 2026-01-01\n\n- Fixed: No.\n", "1.0.0"), null);
});

test("every released version is compared, not only the current one", () => {
    const history = { releases: [
        { version: "1.0.1", entries: ["Fixed: A crash when saving.", "Changed: Faster start."] },
        { version: "1.0.0", entries: ["Added: First release, edited later."] },
        { version: "0.9.0", entries: ["Added: Missing section."] },
    ] };
    assert.deepEqual(meta.historyMismatches(CHANGELOG, history), ["1.0.0", "0.9.0"]);
});

test("the project's release history matches its CHANGELOG for every version", () => {
    const changelog = readFileSync(meta.paths.changelog, "utf8");
    assert.deepEqual(meta.historyMismatches(changelog, meta.history()), []);
});

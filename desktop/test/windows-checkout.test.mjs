import { test } from "node:test";
import assert from "node:assert/strict";
import fs, { mkdirSync, mkdtempSync, readFileSync, realpathSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import path from "node:path";
import Module, { createRequire } from "node:module";
import { fileURLToPath } from "node:url";

const require = createRequire(import.meta.url);

// The Windows packages are built from a checkout with CRLF line endings.
test("a CHANGELOG with Windows line endings gives the same entries", () => {
    const meta = require("../scripts/lib/release-meta.cjs");
    const changelog = "# Changelog\n\n## [1.0.1] - 2026-01-02\n\n- Fixed: A crash\n  when saving.\n\n## [1.0.0] - 2026-01-01\n\n### Added\n- First release.\n";
    const crlf = changelog.replaceAll("\n", "\r\n");
    assert.deepEqual(meta.sectionEntries(crlf, "1.0.1"), ["Fixed: A crash when saving."]);
    assert.deepEqual(meta.sectionEntries(crlf, "1.0.0"), ["Added: First release."]);
    assert.deepEqual(meta.historyMismatches(crlf, { releases: [{ version: "1.0.1", entries: ["Fixed: A crash when saving."] }] }), []);
});

/** A module of the app as Windows loads it, where node:path is path.win32. */
function loadOnWindows(file, root = "../electron/") {
    const filename = fileURLToPath(new URL(root + file, import.meta.url));
    const loaded = new Module(filename);
    loaded.filename = filename;
    loaded.require = (id) => id === "node:path" || id === "path" ? path.win32 : createRequire(filename)(id);
    loaded._compile(readFileSync(filename, "utf8"), filename);
    return loaded.exports;
}

test("paths keep the style of the folder they start from, on Windows too", () => {
    const { suggestedFolders } = loadOnWindows("remote-storage.cjs");
    assert.deepEqual(suggestedFolders({ platform: "linux", home: "/home/u", exists: (p) => p === "/home/u/Dropbox" }), ["/home/u/Dropbox"]);
    assert.deepEqual(suggestedFolders({ platform: "darwin", home: "/Users/u", exists: () => true, list: () => ["OneDrive-Personal"] }),
        ["/Users/u/Library/CloudStorage/OneDrive-Personal", "/Users/u/Library/Mobile Documents/com~apple~CloudDocs", "/Users/u/Dropbox"]);

    const { mcpLaunch } = loadOnWindows("mcp-launch.cjs");
    const fs = { mkdirSync() {}, copyFileSync() {} };
    assert.deepEqual(mcpLaunch({ userData: "/home/u/.config/LibrePM", execPath: "/opt/LibrePM/librepm", source: "/s", fs }).args,
        ["/home/u/.config/LibrePM/mcp/mcp-server.cjs"]);
    assert.deepEqual(mcpLaunch({ userData: "C:\\Users\\u\\LibrePM", execPath: "C:\\LibrePM.exe", source: "C:\\app", fs }).args,
        ["C:\\Users\\u\\LibrePM\\mcp\\mcp-server.cjs"]);

    const { apiAddress } = loadOnWindows("mcp-tools.cjs");
    const files = { "/home/u/.librepm/config/backend.port": 41234, "C:\\Users\\u\\.librepm\\config\\backend.port": 42999 };
    const readFile = (file) => JSON.stringify({ port: files[file], pid: 7 });
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/home/u/.librepm" }, readFile), "http://127.0.0.1:41234/api/local/v1");
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "C:\\Users\\u\\.librepm" }, readFile), "http://127.0.0.1:42999/api/local/v1");
});

// Windows gives a folder two names, such as RUNNER~1 and runneradmin: only the native lookup turns one into the other.
test("a pre-upgrade copy is found when its folder also has a short name", (t) => {
    const { restorableBackup } = require("../electron/startup-recovery.cjs");
    const data = realpathSync(mkdtempSync(path.join(tmpdir(), "librepm-short-")));
    t.after(() => rmSync(data, { recursive: true, force: true }));
    mkdirSync(path.join(data, "backups"));
    const backup = path.join(data, "backups", "pre-migration_v68_20261211_120000.db");
    writeFileSync(backup, "SQLite format 3\0copy");
    const outside = path.join(data, path.basename(backup));
    writeFileSync(outside, "SQLite format 3\0copy");
    t.mock.method(fs.realpathSync, "native", (file) => realpathSync(file).replace(data, `${data}-long-name`));
    assert.equal(restorableBackup(data, { backup }), backup);
    assert.equal(restorableBackup(data, { backup: outside }), null);
});

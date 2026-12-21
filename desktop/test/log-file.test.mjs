import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { EventEmitter } from "node:events";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const { installFileLogging, pruneDailyLogs, logFileFor } = require("../electron/log-file.cjs");
const tempDir = () => fs.mkdtempSync(path.join(os.tmpdir(), "librepm-logs-"));

test("console output and crashes land in the daily file as [ISO] [LEVEL] lines", () => {
    const dir = tempDir();
    const target = { log() {}, info() {}, warn() {}, error() {} };
    const proc = new EventEmitter();
    const restore = installFileLogging(dir, { target, processRef: proc });
    target.log("[Main] start %d", 1);
    target.warn("careful");
    target.error(new Error("boom"));
    proc.emit("uncaughtExceptionMonitor", new Error("fatal one"));
    restore();
    target.log("not recorded");
    const lines = fs.readFileSync(logFileFor(dir), "utf8").trim().split("\n");
    assert.match(lines[0], /^\[\d{4}-\d{2}-\d{2}T[\d:.]+Z\] \[INFO\] \[Main\] start 1$/);
    assert.match(lines[1], /\[WARN\] careful$/);
    assert.match(lines[2], /\[ERROR\] Error: boom/);
    assert.ok(lines.some(line => /\[FATAL\] Error: fatal one/.test(line)));
    assert.ok(!lines.some(line => line.includes("not recorded")));
});

test("only daily main-process logs older than 30 days are removed", () => {
    const dir = tempDir();
    const now = new Date("2026-12-11T10:00:00Z");
    for (const name of ["electron-main-2026-11-11.log", "electron-main-2026-11-10.log", "electron-main-2026-01-01.log", "librepm.log", "electron-main-notes.log"])
        fs.writeFileSync(path.join(dir, name), "x");
    fs.mkdirSync(path.join(dir, "electron-main-2025-01-01.log"));
    assert.deepEqual(pruneDailyLogs(dir, { days: 30, now }).sort(), ["electron-main-2026-01-01.log", "electron-main-2026-11-10.log"]);
    assert.deepEqual(fs.readdirSync(dir).sort(), ["electron-main-2025-01-01.log", "electron-main-2026-11-11.log", "electron-main-notes.log", "librepm.log"]);
    assert.deepEqual(pruneDailyLogs(path.join(dir, "missing")), []);
});

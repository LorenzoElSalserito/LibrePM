"use strict";
/**
 * Main-process log file shared in shape with AssociaGo: one file a day, electron-main-YYYY-MM-DD.log (UTC),
 * lines "[ISO] [LEVEL] message", uncaught errors as FATAL, files older than 30 days removed at startup.
 * Logs can hold personal data, so they are kept no longer than needed.
 */
const fs = require("node:fs");
const path = require("node:path");
const { format } = require("node:util");

const DAILY_LOG = /^electron-main-(\d{4}-\d{2}-\d{2})\.log$/;
const DAY_MS = 24 * 60 * 60 * 1000;

function logFileFor(directory, date = new Date()) {
    return path.join(directory, `electron-main-${date.toISOString().slice(0, 10)}.log`);
}

function pruneDailyLogs(directory, { days = 30, now = new Date() } = {}) {
    const removed = [];
    let names = [];
    try { names = fs.readdirSync(directory); } catch { return removed; }
    const today = Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate());
    for (const name of names) {
        const match = DAILY_LOG.exec(name);
        if (!match) continue;
        const day = Date.parse(`${match[1]}T00:00:00Z`);
        if (Number.isNaN(day) || today - day <= days * DAY_MS) continue;
        const file = path.join(directory, name);
        try {
            if (!fs.lstatSync(file).isFile()) continue;
            fs.unlinkSync(file);
            removed.push(name);
        } catch { /* a log that cannot be removed is not a reason to stop starting */ }
    }
    return removed;
}

function installFileLogging(directory, { days = 30, target = console, processRef = process } = {}) {
    try { fs.mkdirSync(directory, { recursive: true }); } catch { return () => {}; }
    pruneDailyLogs(directory, { days });
    const write = (level, args) => {
        const now = new Date();
        try { fs.appendFileSync(logFileFor(directory, now), `[${now.toISOString()}] [${level}] ${format(...args)}\n`); }
        catch { /* never let logging break the app */ }
    };
    const original = { log: target.log, info: target.info, warn: target.warn, error: target.error };
    for (const [method, level] of [["log", "INFO"], ["info", "INFO"], ["warn", "WARN"], ["error", "ERROR"]]) {
        target[method] = (...args) => { write(level, args); original[method].apply(target, args); };
    }
    // The monitor records the crash without changing what Electron does with it.
    const fatal = (error) => write("FATAL", [error?.stack || String(error)]);
    const rejected = (reason) => { fatal(reason); original.error.call(target, "Unhandled rejection:", reason); };
    processRef.on("uncaughtExceptionMonitor", fatal);
    processRef.on("unhandledRejection", rejected);
    return () => {
        Object.assign(target, original);
        processRef.off("uncaughtExceptionMonitor", fatal);
        processRef.off("unhandledRejection", rejected);
    };
}

module.exports = { installFileLogging, pruneDailyLogs, logFileFor };

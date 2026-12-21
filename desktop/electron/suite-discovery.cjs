/**
 * Discovery of the apps of the suite on the same computer. Each app, once its backend answers, writes
 * <appData>/associago-librepm-suite/<app>.json (mode 0600, no token) with the address of its suite routes and its
 * process id, and removes it when it quits. A file whose process is gone counts as the app being off.
 */
const fs = require("node:fs");
const path = require("node:path");

const FOLDER = "associago-librepm-suite";
const APP = /^[a-z0-9_.]{1,32}$/;

function discoveryFile(appData, app) {
    if (!APP.test(app)) throw new Error("Unsupported app name");
    return path.join(appData, FOLDER, `${app}.json`);
}

function writeDiscovery(appData, app, port, pid = process.pid, now = new Date()) {
    const file = discoveryFile(appData, app);
    fs.mkdirSync(path.dirname(file), { recursive: true, mode: 0o700 });
    const record = { schema: 1, app, suiteBaseUrl: `http://127.0.0.1:${port}/api/suite/v1`, pid, updatedAt: now.toISOString() };
    const temporary = `${file}.${pid}.tmp`;
    fs.writeFileSync(temporary, JSON.stringify(record), { mode: 0o600 });
    fs.chmodSync(temporary, 0o600);
    fs.renameSync(temporary, file);
    return record;
}

/** Removes this process's own file only: another instance may have written it since. */
function removeDiscovery(appData, app, pid = process.pid) {
    const file = discoveryFile(appData, app);
    try {
        const record = JSON.parse(fs.readFileSync(file, "utf8"));
        if (record.pid === pid) fs.rmSync(file, { force: true });
    } catch { /* Nothing written, or already gone. */ }
}

function alive(pid) {
    if (!Number.isInteger(pid) || pid <= 0) return false;
    try {
        process.kill(pid, 0);
        return true;
    } catch (error) {
        return error.code === "EPERM";
    }
}

/** The other app's address when its file is well formed, on this computer and its process runs; otherwise null. */
function readDiscovery(appData, app, isAlive = alive) {
    try {
        const record = JSON.parse(fs.readFileSync(discoveryFile(appData, app), "utf8"));
        const url = new URL(record.suiteBaseUrl);
        const loopback = ["127.0.0.1", "localhost", "[::1]"].includes(url.hostname);
        if (record.schema !== 1 || record.app !== app || url.protocol !== "http:" || !loopback
            || !url.pathname.endsWith("/api/suite/v1") || !isAlive(record.pid)) return null;
        return { app, suiteBaseUrl: url.toString(), updatedAt: record.updatedAt ?? null };
    } catch {
        return null;
    }
}

module.exports = { FOLDER, discoveryFile, writeDiscovery, removeDiscovery, readDiscovery };

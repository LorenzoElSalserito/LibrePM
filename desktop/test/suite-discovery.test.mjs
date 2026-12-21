import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const { FOLDER, discoveryFile, writeDiscovery, removeDiscovery, readDiscovery } = require("../electron/suite-discovery.cjs");

function scratch() {
    return fs.mkdtempSync(path.join(os.tmpdir(), "librepm-suite-"));
}

test("the discovery file carries the address and process, never a token, and only its owner reads it", () => {
    const appData = scratch();
    const record = writeDiscovery(appData, "librepm", 18080, 4242, new Date("2026-12-19T10:00:00Z"));
    const file = path.join(appData, FOLDER, "librepm.json");
    const written = JSON.parse(fs.readFileSync(file, "utf8"));
    assert.deepEqual(written, { schema: 1, app: "librepm", suiteBaseUrl: "http://127.0.0.1:18080/api/suite/v1", pid: 4242, updatedAt: "2026-12-19T10:00:00.000Z" });
    assert.deepEqual(record, written);
    if (process.platform !== "win32") assert.equal(fs.statSync(file).mode & 0o777, 0o600);
    assert.deepEqual(fs.readdirSync(path.join(appData, FOLDER)), ["librepm.json"]);
});

test("a quitting instance removes only the file it wrote", () => {
    const appData = scratch();
    writeDiscovery(appData, "librepm", 18080, 1111);
    removeDiscovery(appData, "librepm", 2222);
    assert.ok(fs.existsSync(discoveryFile(appData, "librepm")));
    removeDiscovery(appData, "librepm", 1111);
    assert.ok(!fs.existsSync(discoveryFile(appData, "librepm")));
    assert.doesNotThrow(() => removeDiscovery(appData, "librepm", 1111));
});

test("the other app is read only while its process runs and its address stays on this computer", () => {
    const appData = scratch();
    assert.equal(readDiscovery(appData, "associago", () => true), null);
    writeDiscovery(appData, "associago", 8090, 77);
    assert.deepEqual(readDiscovery(appData, "associago", (pid) => pid === 77)?.suiteBaseUrl, "http://127.0.0.1:8090/api/suite/v1");
    assert.equal(readDiscovery(appData, "associago", () => false), null);

    const file = discoveryFile(appData, "associago");
    const forged = { schema: 1, app: "associago", suiteBaseUrl: "http://192.168.1.20:8090/api/suite/v1", pid: 77 };
    fs.writeFileSync(file, JSON.stringify(forged));
    assert.equal(readDiscovery(appData, "associago", () => true), null);
    fs.writeFileSync(file, JSON.stringify({ ...forged, suiteBaseUrl: "http://127.0.0.1:8090/elsewhere" }));
    assert.equal(readDiscovery(appData, "associago", () => true), null);
    fs.writeFileSync(file, JSON.stringify({ ...forged, suiteBaseUrl: "http://127.0.0.1:8090/api/suite/v1", app: "librepm" }));
    assert.equal(readDiscovery(appData, "associago", () => true), null);
    fs.writeFileSync(file, "not json");
    assert.equal(readDiscovery(appData, "associago", () => true), null);
    assert.throws(() => discoveryFile(appData, "../escape"));
});

test("a process that still runs counts as alive", () => {
    const appData = scratch();
    writeDiscovery(appData, "associago", 8090, process.pid);
    assert.ok(readDiscovery(appData, "associago"));
});

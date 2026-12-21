import { test } from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);

test("a port file left by a crash is not trusted: the token goes only to a running LibrePM", () => {
    const { apiAddress, processAlive } = require("../electron/mcp-tools.cjs");
    const files = {
        "/self/config/backend.port": JSON.stringify({ port: 41234, pid: process.pid }),
        "/crashed/config/backend.port": JSON.stringify({ port: 41234, pid: 99 }),
        "/nopid/config/backend.port": JSON.stringify({ port: 41234 }),
    };
    const readFile = (file) => files[file];
    const running = (pid) => pid === process.pid;
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/self" }, readFile, running), "http://127.0.0.1:41234/api/local/v1");
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/crashed" }, readFile, running), null);
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/nopid" }, readFile, running), null);
    // The check the server uses: this test's own process runs, a process id that cannot exist does not.
    assert.equal(processAlive(process.pid), true);
    assert.equal(processAlive(2 ** 31 - 1), false);
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/self" }, readFile, processAlive), "http://127.0.0.1:41234/api/local/v1");
});

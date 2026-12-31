import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createServer } from "node:http";
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";

const { annotation, uninstallCommand, withoutJava } = createRequire(import.meta.url)("../scripts/installed-smoke.cjs");

test("the uninstall command Windows keeps is split into program and options", () => {
    assert.deepEqual(uninstallCommand('"C:\\Program Files\\LibrePM\\Uninstall librepm.exe" /allusers /S'),
        { file: "C:\\Program Files\\LibrePM\\Uninstall librepm.exe", args: ["/allusers", "/S"] });
    assert.throws(() => uninstallCommand(""), /Unexpected uninstall command/);
});

test("the installed app starts without the Java of the computer", () => {
    const env = { Path: "C:\\jdk\\bin", JAVA_HOME: "C:\\jdk", JAVA_HOME_21_X64: "C:\\jdk", SystemRoot: "C:\\Windows", TEMP: "C:\\t" };
    assert.deepEqual(withoutJava(env, "win32"), { SystemRoot: "C:\\Windows", TEMP: "C:\\t", PATH: "C:\\Windows\\System32;C:\\Windows" });
    assert.deepEqual(withoutJava({ PATH: "/opt/jdk/bin", JAVA_HOME: "/opt/jdk", HOME: "/h" }, "darwin"), { HOME: "/h", PATH: "/usr/bin:/bin:/usr/sbin:/sbin" });
});

test("a failure is one line for GitHub, with the end of the app log", () => {
    const line = annotation({ stack: "Error: 100%\nat x" }, "first\r\nlast");
    assert.equal(line, "::error title=Installed package::Error: 100%25%0Aat x%0A--- app log ---%0Afirst%0Alast");
});

test("Windows and macOS packages are started before they are offered for download", () => {
    const workflow = readFileSync(new URL("../../.github/workflows/build-desktop.yml", import.meta.url), "utf8");
    const smoke = workflow.indexOf("node scripts/installed-smoke.cjs");
    assert.ok(smoke > workflow.indexOf("- name: Build & Package Electron App"));
    assert.ok(smoke < workflow.indexOf("- name: Upload Desktop Artifacts"));
    assert.match(workflow.slice(0, smoke).split("- name:").at(-1), /if: runner\.os != 'Linux'/);
});

test("the server for AI assistants is asked as an assistant does, and a refusal is a failure", async () => {
    const { askAssistantServer } = createRequire(import.meta.url)("../scripts/installed-smoke.cjs");
    const api = createServer((request, response) => {
        const allowed = request.headers.authorization === "Bearer lpm_good";
        response.writeHead(allowed ? 200 : 401, { "Content-Type": "application/json" });
        response.end(JSON.stringify(!allowed ? { error: "UNAUTHORIZED", message: "Unknown token" } : request.url.endsWith("/me") ? { displayName: "Ada", scopes: ["projects:read"] } : []));
    });
    await new Promise((resolve) => api.listen(0, "127.0.0.1", resolve));
    const launch = (token) => ({
        command: process.execPath, args: [fileURLToPath(new URL("../electron/mcp-server.cjs", import.meta.url))],
        env: { LIBREPM_API_URL: `http://127.0.0.1:${api.address().port}/api/local/v1/`, LIBREPM_TOKEN: token },
    });
    try {
        assert.deepEqual(await askAssistantServer(launch("lpm_good")), ["whoami", "list_projects", "get_project"]);
        await assert.rejects(askAssistantServer(launch("lpm_bad")), /Assistants' server, tools\/(list|call)/);
    } finally {
        api.close();
    }
});

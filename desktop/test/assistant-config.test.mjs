import { test } from "node:test";
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdirSync, mkdtempSync, realpathSync, rmSync, symlinkSync } from "node:fs";
import { createRequire } from "node:module";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { ASSISTANTS, assistantConfig } from "../src/utils/assistantConfig.js";

const launch = {
    command: "/home/u/My apps/LibrePM d'oro.AppImage",
    args: ["/home/u/.config/LibrePM/mcp/mcp-server.cjs"],
    env: { ELECTRON_RUN_AS_NODE: "1", LIBREPM_DATA_PATH: "/home/u/$dati", LIBREPM_TOKEN: "lpm_a-b_c" },
};

test("the command for a terminal passes every word as it is", { skip: process.platform === "win32" }, () => {
    const command = assistantConfig("claude-code", launch, "linux");
    const words = execFileSync("sh", ["-c", `claude() { printf '%s\\n' "$@"; }; ${command}`], { encoding: "utf8" }).trim().split("\n");
    assert.deepEqual(words, ["mcp", "add", "--scope", "user", "librepm", "-e", "ELECTRON_RUN_AS_NODE=1", "-e", "LIBREPM_DATA_PATH=/home/u/$dati",
        "-e", "LIBREPM_TOKEN=lpm_a-b_c", "--", launch.command, ...launch.args]);
});

test("the command for a Windows terminal quotes spaces, trailing backslashes and dollar signs", () => {
    const windows = (command) => assistantConfig("claude-code", { command, args: [], env: {} }, "win32").split(" -- ")[1];
    assert.equal(windows("C:\\Users\\Ada Rossi\\LibrePM.exe"), '"C:\\Users\\Ada Rossi\\LibrePM.exe"');
    assert.equal(windows("C:\\My data\\"), '"C:\\My data\\\\"');
    assert.equal(windows("C:\\$dati d'oro\\LibrePM.exe"), "'C:\\$dati d''oro\\LibrePM.exe'");
});

test("Codex gets TOML, with backslashes and quotes escaped", () => {
    assert.equal(assistantConfig("codex", { command: "C:\\Apps\\LibrePM.exe", args: ["C:\\a \"b\"\\s.cjs"], env: { A: "1", B: "x" } }, "win32"), [
        "[mcp_servers.librepm]", 'command = "C:\\\\Apps\\\\LibrePM.exe"', 'args = ["C:\\\\a \\"b\\"\\\\s.cjs"]', 'env = { A = "1", B = "x" }'].join("\n"));
});

test("the other assistants get the same JSON", () => {
    for (const assistant of ASSISTANTS.filter((name) => name !== "claude-code" && name !== "codex")) {
        assert.deepEqual(JSON.parse(assistantConfig(assistant, launch, "linux")), { mcpServers: { librepm: launch } }, assistant);
    }
});

test("an AppImage gets the option its starter would otherwise put first, where Node mode refuses it", () => {
    const { assistantLaunch } = createRequire(import.meta.url)("../electron/mcp-launch.cjs");
    const fs = { mkdirSync() {}, copyFileSync() {} };
    const options = { userData: "/home/u/.config/LibrePM", dataPath: "/home/u/.librepm", execPath: "/opt/LibrePM/librepm", source: "/s", fs };
    const server = "/home/u/.config/LibrePM/mcp/mcp-server.cjs";
    assert.deepEqual(assistantLaunch(options).args, [server]);
    const launched = assistantLaunch({ ...options, appImage: "/home/u/LibrePM.AppImage" });
    assert.deepEqual([launched.command, ...launched.args], ["/home/u/LibrePM.AppImage", server, "--no-sandbox"]);
});

test("an AppImage that started this program is not taken for its own", () => {
    const { ownAppImage } = createRequire(import.meta.url)("../electron/mcp-launch.cjs");
    const env = { APPDIR: "/tmp/.mount_ab", APPIMAGE: "/home/u/LibrePM.AppImage" };
    assert.equal(ownAppImage({ env, execPath: "/tmp/.mount_ab/librepm" }), "/home/u/LibrePM.AppImage");
    assert.equal(ownAppImage({ env, execPath: "/opt/LibrePM/librepm" }), undefined);
    assert.equal(ownAppImage({ env: {}, execPath: "/opt/LibrePM/librepm" }), undefined);
});

test("an AppImage is found when the temporary folder is a link", { skip: process.platform === "win32" }, (t) => {
    const { ownAppImage } = createRequire(import.meta.url)("../electron/mcp-launch.cjs");
    const folder = realpathSync(mkdtempSync(join(tmpdir(), "librepm-appimage-")));
    t.after(() => rmSync(folder, { recursive: true, force: true }));
    mkdirSync(join(folder, "mount"));
    symlinkSync(join(folder, "mount"), join(folder, "link"));
    const env = { APPDIR: join(folder, "link"), APPIMAGE: "/home/u/LibrePM.AppImage" };
    assert.equal(ownAppImage({ env, execPath: join(folder, "mount", "librepm") }), "/home/u/LibrePM.AppImage");
});

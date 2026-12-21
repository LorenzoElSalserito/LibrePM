import { test } from "node:test";
import assert from "node:assert/strict";
import { EventEmitter } from "node:events";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const { locatePeer, launchPeer, parseExec, readRegistry, WINDOWS_GUID } = require("../electron/suite-peer.cjs");
const { UUID } = require("builder-util-runtime");

/** A computer with only the given files and folders. */
function computer(files = {}) {
    return {
        exists: (file) => file in files,
        readFile: (file) => { if (typeof files[file] !== "string") throw new Error("ENOENT"); return files[file]; },
        readdir: (dir) => {
            const names = Object.keys(files).filter((file) => file.startsWith(`${dir}/`)).map((file) => file.slice(dir.length + 1));
            if (names.length === 0) throw new Error("ENOENT");
            return names;
        },
    };
}

test("the Windows registry key is the one electron-builder derives from AssociaGo's appId", () => {
    const namespace = UUID.parse("50e065bc-3134-11e6-9bab-38c9862bdaf3");
    assert.equal(WINDOWS_GUID, UUID.v5("com.lorenzodm.associago.desktop", namespace));
});

test("an associago link left behind by an uninstaller does not count: only a program on disk does", () => {
    for (const platform of ["win32", "darwin", "linux"]) {
        const found = locatePeer({ platform, home: "/home/a", env: {}, fs: computer(), protocolHandler: () => "AssociaGo" });
        assert.equal(found, null, platform);
    }
});

test("Windows: the folder chosen at install time, then the Start menu shortcut, then the default folder", () => {
    const env = { ProgramData: "C:\\ProgramData", ProgramFiles: "C:\\Program Files", LOCALAPPDATA: "C:\\Users\\a\\AppData\\Local" };
    const registry = (key, value) => (key === `HKLM\\Software\\${WINDOWS_GUID}` && value === "InstallLocation" ? "D:\\Apps\\AssociaGo" : null);
    const chosen = locatePeer({ platform: "win32", env, registry, fs: computer({ "D:\\Apps\\AssociaGo\\AssociaGo.exe": "" }) });
    assert.deepEqual(chosen, { how: "run", command: "D:\\Apps\\AssociaGo\\AssociaGo.exe", args: [] });

    const shortcut = "C:\\ProgramData\\Microsoft\\Windows\\Start Menu\\Programs\\AssociaGo\\AssociaGo.lnk";
    assert.deepEqual(locatePeer({ platform: "win32", env, fs: computer({ [shortcut]: "" }) }), { how: "open", target: shortcut });

    const program = "C:\\Program Files\\AssociaGo\\AssociaGo.exe";
    assert.deepEqual(locatePeer({ platform: "win32", env, fs: computer({ [program]: "" }) }), { how: "run", command: program, args: [] });
    assert.equal(locatePeer({ platform: "win32", env, fs: computer() }), null);
});

test("macOS: AssociaGo.app in the system or the personal Applications folder", () => {
    assert.deepEqual(locatePeer({ platform: "darwin", home: "/Users/a", fs: computer({ "/Applications/AssociaGo.app": "" }) }),
        { how: "open", target: "/Applications/AssociaGo.app" });
    assert.deepEqual(locatePeer({ platform: "darwin", home: "/Users/a", fs: computer({ "/Users/a/Applications/AssociaGo.app": "" }) }),
        { how: "open", target: "/Users/a/Applications/AssociaGo.app" });
    assert.equal(locatePeer({ platform: "darwin", home: "/Users/a", fs: computer() }), null);
});

test("Linux: the package's desktop entry, an integrated AppImage, then /opt", () => {
    const deb = "[Desktop Entry]\nName=AssociaGo\nExec=/opt/AssociaGo/associago-desktop %U\nType=Application\n";
    assert.deepEqual(
        locatePeer({ platform: "linux", home: "/home/a", env: {}, fs: computer({ "/usr/share/applications/associago-desktop.desktop": deb, "/opt/AssociaGo/associago-desktop": "" }) }),
        { how: "run", command: "/opt/AssociaGo/associago-desktop", args: [] });

    const appImage = "[Desktop Entry]\nName=AssociaGo\nExec=\"/home/a/Applications/AssociaGo 0.2.8.AppImage\" --no-sandbox %U\n";
    assert.deepEqual(
        locatePeer({ platform: "linux", home: "/home/a", env: {}, fs: computer({ "/home/a/.local/share/applications/appimagekit_1-AssociaGo.desktop": appImage, "/home/a/Applications/AssociaGo 0.2.8.AppImage": "" }) }),
        { how: "run", command: "/home/a/Applications/AssociaGo 0.2.8.AppImage", args: ["--no-sandbox"] });

    const hidden = "[Desktop Entry]\nName=AssociaGo\nHidden=true\nExec=/opt/AssociaGo/associago-desktop %U\n";
    const other = "[Desktop Entry]\nName=Associago helper\nExec=/usr/bin/helper\n";
    const files = {
        "/usr/share/applications/associago-desktop.desktop": hidden,
        "/usr/share/applications/associago-helper.desktop": other,
    };
    assert.equal(locatePeer({ platform: "linux", home: "/home/a", env: {}, fs: computer(files) }), null);
    // An entry left behind by an AppImage that was moved or deleted does not count.
    assert.equal(locatePeer({ platform: "linux", home: "/home/a", env: {}, fs: computer({ "/home/a/.local/share/applications/appimagekit_1-AssociaGo.desktop": appImage }) }), null);
    assert.deepEqual(locatePeer({ platform: "linux", home: "/home/a", env: {}, fs: computer({ "/opt/AssociaGo/associago-desktop": "" }) }),
        { how: "run", command: "/opt/AssociaGo/associago-desktop", args: [] });
});

test("Linux: a desktop entry counts only when the program it starts is on disk", () => {
    const entry = (exec) => ({ "/usr/share/applications/associago.desktop": `[Desktop Entry]\nName=AssociaGo\nExec=${exec}\n` });
    const env = { PATH: "/usr/local/bin:/usr/bin" };
    // An AppImage's own entry copied by hand starts AppRun, which exists only inside the mounted image.
    assert.equal(locatePeer({ platform: "linux", env, fs: computer(entry("AppRun %U")) }), null);
    assert.deepEqual(locatePeer({ platform: "linux", env, fs: computer({ ...entry("associago-desktop %U"), "/usr/bin/associago-desktop": "" }) }),
        { how: "run", command: "associago-desktop", args: [] });
    assert.equal(locatePeer({ platform: "linux", env, fs: computer({ ...entry("associago-desktop %U") }) }), null);
    const throughEnv = "env ELECTRON_OZONE_PLATFORM_HINT=auto /home/a/AssociaGo.AppImage %U";
    assert.equal(locatePeer({ platform: "linux", env, fs: computer({ ...entry(throughEnv), "/usr/bin/env": "" }) }), null);
    assert.deepEqual(locatePeer({ platform: "linux", env, fs: computer({ ...entry(throughEnv), "/usr/bin/env": "", "/home/a/AssociaGo.AppImage": "" }) }),
        { how: "run", command: "env", args: ["ELECTRON_OZONE_PLATFORM_HINT=auto", "/home/a/AssociaGo.AppImage"] });
});

test("desktop-entry Exec lines lose their field codes and keep quoted paths whole", () => {
    assert.deepEqual(parseExec("/opt/AssociaGo/associago-desktop %U"), { how: "run", command: "/opt/AssociaGo/associago-desktop", args: [] });
    assert.deepEqual(parseExec("\"/a b/App\" --flag %f"), { how: "run", command: "/a b/App", args: ["--flag"] });
    assert.equal(parseExec("   "), null);
});

test("the registry reader runs the system's reg.exe, never one found in the current folder, in the 64-bit view", () => {
    let call;
    const spawnSync = (command, args) => {
        call = [command, ...args];
        return { status: 0, stdout: "\r\nHKEY_LOCAL_MACHINE\\Software\\x\r\n    InstallLocation    REG_SZ    D:\\Apps\\AssociaGo\r\n\r\n" };
    };
    assert.equal(readRegistry(spawnSync, "HKLM\\Software\\x", "InstallLocation", "C:\\Windows"), "D:\\Apps\\AssociaGo");
    assert.deepEqual(call, ["C:\\Windows\\System32\\reg.exe", "query", "HKLM\\Software\\x", "/v", "InstallLocation", "/reg:64"]);
    assert.equal(readRegistry(() => ({ status: 1, stdout: "" }), "HKLM\\Software\\x", "InstallLocation"), null);
});

test("opening uses the shell for shortcuts and bundles, or starts the program without a shell", async () => {
    const opened = [];
    const shell = { openPath: async (file) => (opened.push(file), "") };
    assert.equal(await launchPeer({ how: "open", target: "/Applications/AssociaGo.app" }, { shell }), true);
    assert.deepEqual(opened, ["/Applications/AssociaGo.app"]);
    assert.equal(await launchPeer(null, { shell }), false);

    let options;
    const spawn = (command, args, given) => {
        options = given;
        const child = new EventEmitter();
        child.unref = () => {};
        queueMicrotask(() => child.emit(command.includes("missing") ? "error" : "spawn"));
        return child;
    };
    assert.equal(await launchPeer({ how: "run", command: "/opt/AssociaGo/associago-desktop", args: [] }, { shell, spawn }), true);
    assert.equal(options.shell, false);
    assert.equal(options.detached, true);
    assert.equal(await launchPeer({ how: "run", command: "/missing/app", args: [] }, { shell, spawn }), false);
});

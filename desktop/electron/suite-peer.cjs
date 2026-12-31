/**
 * Finds the suite's other app (AssociaGo) on this computer and opens it, on Windows, macOS and Linux.
 *
 * LibrePM looks where AssociaGo's installers put it, and only a program that is still on disk counts: a registered
 * associago:// link proves nothing, because uninstallers leave it behind. Those places follow from AssociaGo's
 * package.json (productName "AssociaGo", appId "com.lorenzodm.associago.desktop", executableName "associago", "associago-desktop" until 0.2.27, NSIS perMachine with a changeable
 * folder and menuCategory "AssociaGo") through electron-builder's rules:
 * - Windows: the program is AssociaGo.exe in any case, associago-desktop.exe until 0.2.27; the folder chosen at install time is in HKLM|HKCU\Software\<guid>
 *   InstallLocation (64-bit view), the guid being UUID v5 of the appId; then the Start menu shortcut
 *   Programs\<menuCategory>\<shortcutName>.lnk; then the default folders.
 * - macOS: <productName>.app in /Applications or ~/Applications.
 * - Linux: the desktop entry <executableName>.desktop of the deb/rpm, or one an AppImage integration wrote, in the
 *   XDG application folders; then /opt/<productName>/<executableName>.
 * Only those fixed places are read, and a found program is started directly, never through a shell.
 */
const path = require("node:path");

const PRODUCT = "AssociaGo";
const EXECUTABLES = ["associago", "associago-desktop"];
/** Windows ignores the case: this is also associago.exe. */
const WINDOWS_NAMES = [PRODUCT, "associago-desktop"];
/** electron-builder's NSIS key for appId com.lorenzodm.associago.desktop (checked in test/suite-peer.test.mjs). */
const WINDOWS_GUID = "d11466d0-94fc-535e-9d95-6a0e64bea99e";

function windowsCandidates(env, registry) {
    const join = path.win32.join;
    const chosen = ["HKLM", "HKCU"]
        .map((hive) => { try { return registry(`${hive}\\Software\\${WINDOWS_GUID}`, "InstallLocation"); } catch { return null; } })
        .filter(Boolean)
        .flatMap((folder) => WINDOWS_NAMES.map((name) => join(folder, `${name}.exe`)));
    const shortcuts = [env.ProgramData, env.APPDATA]
        .filter(Boolean)
        .map((root) => join(root, "Microsoft", "Windows", "Start Menu", "Programs", PRODUCT, `${PRODUCT}.lnk`));
    const defaults = [env.ProgramW6432, env.ProgramFiles, env.LOCALAPPDATA && join(env.LOCALAPPDATA, "Programs")]
        .filter(Boolean)
        .flatMap((root) => WINDOWS_NAMES.map((name) => join(root, name, `${name}.exe`)));
    return [
        ...chosen.map((command) => ({ how: "run", command, args: [] })),
        ...shortcuts.map((target) => ({ how: "open", target })),
        ...defaults.map((command) => ({ how: "run", command, args: [] })),
    ];
}

function macCandidates(home) {
    return ["/Applications", home && path.posix.join(home, "Applications")]
        .filter(Boolean)
        .map((root) => ({ how: "open", target: path.posix.join(root, `${PRODUCT}.app`) }));
}

/** Splits a desktop-entry Exec line into program and arguments, dropping the %f/%U-style field codes. */
function parseExec(line) {
    const words = [];
    const pattern = /"((?:[^"\\]|\\.)*)"|(\S+)/g;
    let match;
    while ((match = pattern.exec(line)) !== null) {
        const word = match[1] !== undefined ? match[1].replace(/\\(.)/g, "$1") : match[2];
        if (/^%[a-zA-Z]$/.test(word)) continue;
        words.push(word.replace(/%%/g, "%"));
    }
    return words.length > 0 ? { how: "run", command: words[0], args: words.slice(1) } : null;
}

function linuxDesktopEntries(env, home, fs) {
    const dataHome = env.XDG_DATA_HOME || (home && path.posix.join(home, ".local", "share"));
    const dataDirs = (env.XDG_DATA_DIRS || "/usr/local/share:/usr/share").split(":");
    const found = [];
    for (const dir of [dataHome, ...dataDirs].filter(Boolean).map((root) => path.posix.join(root, "applications"))) {
        let names = [];
        try { names = fs.readdir(dir); } catch { continue; }
        for (const name of names.filter((file) => /associago/i.test(file) && file.endsWith(".desktop")).sort()) {
            let text = "";
            try { text = fs.readFile(path.posix.join(dir, name)); } catch { continue; }
            const entry = text.split(/\r?\n/);
            const start = entry.indexOf("[Desktop Entry]");
            const end = entry.findIndex((line, index) => index > start && line.startsWith("["));
            const section = start < 0 ? [] : entry.slice(start + 1, end < 0 ? undefined : end);
            if (!section.includes(`Name=${PRODUCT}`) || section.includes("Hidden=true")) continue;
            const exec = section.find((line) => line.startsWith("Exec="));
            const candidate = exec && parseExec(exec.slice("Exec=".length));
            if (candidate) found.push(candidate);
        }
    }
    return found;
}

/**
 * The program a desktop entry really starts, as a path on disk, or null. A bare name is looked up in PATH, and
 * `env VAR=value program` is followed to the program; a name not in PATH (an AppImage's own AppRun) is not there.
 */
function programOnDisk(candidate, env, fs) {
    let [command, ...args] = [candidate.command, ...candidate.args];
    if (command === "env" || command.endsWith("/env")) {
        // Options with a value (env -u NAME, -C DIR, -S STRING) are not the program: give up rather than guess.
        if (args.some((arg) => /^-[uCS]$|^--(unset|chdir|split-string)$/.test(arg))) return null;
        command = args.find((arg) => !arg.includes("=") && !arg.startsWith("-"));
    }
    if (!command) return null;
    if (path.posix.isAbsolute(command)) return command;
    if (command.includes("/")) return null;
    return (env.PATH || "").split(":").filter(Boolean).map((dir) => path.posix.join(dir, command)).find((file) => fs.exists(file)) ?? null;
}

/**
 * Where AssociaGo is, or null. `system` carries the platform, environment, home folder, a registry reader and
 * synchronous file access, so every platform can be checked from any machine.
 */
function locatePeer(system) {
    const { platform, env = {}, home, fs, registry = () => null } = system;
    let candidates = [];
    if (platform === "win32") candidates = windowsCandidates(env, registry);
    else if (platform === "darwin") candidates = macCandidates(home);
    else if (platform === "linux") {
        candidates = [...linuxDesktopEntries(env, home, fs), ...EXECUTABLES.map((name) => ({ how: "run", command: `/opt/${PRODUCT}/${name}`, args: [] }))];
    }
    return candidates.find((candidate) => {
        if (candidate.how !== "run") return fs.exists(candidate.target);
        if (platform === "win32") return fs.exists(candidate.command);
        const program = programOnDisk(candidate, env, fs);
        return program !== null && fs.exists(program);
    }) ?? null;
}

/** Opens what locatePeer found. Resolves true when the system accepted the request. */
async function launchPeer(found, { shell, spawn }) {
    if (!found) return false;
    if (found.how === "open") return (await shell.openPath(found.target)) === "";
    return new Promise((resolve) => {
        const child = spawn(found.command, found.args, { detached: true, stdio: "ignore", shell: false });
        child.once("error", () => resolve(false));
        child.once("spawn", () => { child.unref(); resolve(true); });
    });
}

/** Reads one string value from the 64-bit registry view with the system's own reg.exe (Windows only). */
function readRegistry(spawnSync, key, value, systemRoot = process.env.SystemRoot || "C:\\Windows") {
    const result = spawnSync(path.win32.join(systemRoot, "System32", "reg.exe"), ["query", key, "/v", value, "/reg:64"], { encoding: "utf8", timeout: 3000, windowsHide: true });
    if (result.status !== 0 || typeof result.stdout !== "string") return null;
    const line = result.stdout.split(/\r?\n/).find((row) => row.trim().startsWith(`${value} `));
    const match = line && line.match(/REG_(?:EXPAND_)?SZ\s+(.+?)\s*$/);
    return match ? match[1] : null;
}

module.exports = { locatePeer, launchPeer, parseExec, readRegistry, WINDOWS_GUID };

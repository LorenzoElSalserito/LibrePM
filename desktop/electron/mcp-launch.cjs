"use strict";

const { realpathSync } = require("node:fs");
const path = require("node:path");

const FILES = ["mcp-server.cjs", "mcp-tools.cjs", "mcp-catalog.cjs"];

/** Paths keep the style of the folder they start from, whatever the system. */
const joinIn = (folder) => (path.posix.isAbsolute(folder) ? path.posix : path).join;

/**
 * How an AI assistant starts the LibrePM MCP server on this computer. The server files are copied to a stable folder
 * of the app's data (an AppImage is mounted somewhere else at every start), and the command is the installed app in
 * Node mode: the AppImage file itself, or the executable of the other packages.
 */
function mcpLaunch({ userData, dataPath, execPath, appImage, source, fs }) {
    const join = joinIn(userData);
    const folder = join(userData, "mcp");
    fs.mkdirSync(folder, { recursive: true });
    for (const file of FILES) fs.copyFileSync(join(source, file), join(folder, file));
    return {
        command: appImage || execPath,
        args: [join(folder, FILES[0])],
        // The data folder, not an address: the server reads there the port of LibrePM's current start.
        env: { ELECTRON_RUN_AS_NODE: "1", LIBREPM_DATA_PATH: dataPath },
    };
}

/**
 * The AppImage this very program runs from. A program started by another AppImage, such as LibrePM opened from
 * AssociaGo, inherits its variables: they count only when the program is inside the folder they name.
 */
function ownAppImage({ env, execPath }) {
    if (!env.APPDIR) return undefined;
    let folder = env.APPDIR;
    try {
        // The temporary folder may be a link; the program's own path never holds one.
        folder = realpathSync(folder);
    } catch {
        // The folder of another program, already closed.
    }
    return execPath.startsWith(`${folder}/`) ? env.APPIMAGE : undefined;
}

/**
 * The launch as an assistant has to give it. Where the system denies user namespaces (Ubuntu 24.04 and later) the
 * starter inside an AppImage puts --no-sandbox before everything else, which Node mode refuses. It leaves the arguments
 * alone when it finds the option already there: after the server file it only reaches the server, which ignores it.
 */
function assistantLaunch(options) {
    const launch = mcpLaunch(options);
    return options.appImage ? { ...launch, args: [...launch.args, "--no-sandbox"] } : launch;
}

/** Brings the copy of an earlier version up to date, for assistants already set up; without one nothing is written. */
function refreshMcpServer({ userData, source, fs }) {
    const join = joinIn(userData);
    const folder = join(userData, "mcp");
    if (!fs.existsSync(join(folder, FILES[0]))) return;
    for (const file of FILES) fs.copyFileSync(join(source, file), join(folder, file));
}

module.exports = { mcpLaunch, assistantLaunch, ownAppImage, refreshMcpServer, FILES };

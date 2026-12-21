"use strict";

const path = require("node:path");

const FILES = ["mcp-server.cjs", "mcp-tools.cjs"];

/**
 * How an AI assistant starts the LibrePM MCP server on this computer. The server files are copied to a stable folder
 * of the app's data (an AppImage is mounted somewhere else at every start), and the command is the installed app in
 * Node mode: the AppImage file itself, or the executable of the other packages.
 */
function mcpLaunch({ userData, dataPath, execPath, appImage, source, fs }) {
    // Paths keep the style of the folder they start from, whatever the system.
    const { join } = path.posix.isAbsolute(userData) ? path.posix : path;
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

module.exports = { mcpLaunch, FILES };

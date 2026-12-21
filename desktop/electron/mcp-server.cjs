"use strict";

/**
 * LibrePM MCP server over stdio, for an AI assistant on this computer. It is started by the assistant, not by
 * LibrePM, with the app's own executable in Node mode:
 *   ELECTRON_RUN_AS_NODE=1 <LibrePM executable> <this file>
 * and the environment LIBREPM_DATA_PATH (LibrePM's data folder, where the app writes the port of each start) or
 * LIBREPM_API_URL (a fixed address), and LIBREPM_TOKEN (a personal token). One JSON-RPC message per line on stdin and
 * stdout; diagnostics go to stderr only.
 */

const fs = require("node:fs");
const readline = require("node:readline");
const { createMcpServer, apiAddress, processAlive } = require("./mcp-tools.cjs");

const server = createMcpServer({
    baseUrl: () => apiAddress(process.env, fs.readFileSync, processAlive),
    token: process.env.LIBREPM_TOKEN || "",
    fetch: globalThis.fetch,
});

const lines = readline.createInterface({ input: process.stdin, terminal: false });
let queue = Promise.resolve();

lines.on("line", (line) => {
    if (!line.trim()) return;
    queue = queue.then(async () => {
        let message;
        try {
            message = JSON.parse(line);
        } catch {
            process.stdout.write(JSON.stringify({ jsonrpc: "2.0", id: null, error: { code: -32700, message: "Parse error" } }) + "\n");
            return;
        }
        const answer = await server.handle(message);
        if (answer) process.stdout.write(JSON.stringify(answer) + "\n");
    }).catch((error) => process.stderr.write(`[LibrePM MCP] ${error?.message || error}\n`));
});
lines.on("close", () => { queue.then(() => process.exit(0)); });

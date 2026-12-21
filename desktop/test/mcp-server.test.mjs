import { test } from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";
import { createServer } from "node:http";
import { spawn } from "node:child_process";
import { fileURLToPath } from "node:url";

const require = createRequire(import.meta.url);
const { createMcpServer, TOOLS } = require("../electron/mcp-tools.cjs");

/** A local API that answers `/me` with the given scopes and records every other request. */
function fakeApi(scopes, { status = 200 } = {}) {
    const requests = [];
    const fetch = async (url, init) => {
        const { pathname, searchParams } = new URL(url);
        requests.push({ method: init.method, path: pathname, query: Object.fromEntries(searchParams), body: init.body ? JSON.parse(init.body) : undefined, auth: init.headers.Authorization });
        const reply = (code, data, type = "application/json") => ({ status: code, headers: { get: () => type }, text: async () => (typeof data === "string" ? data : JSON.stringify(data)) });
        if (pathname.endsWith("/me")) return status === 200 ? reply(200, { profileId: "p1", displayName: "Owner", scopes }) : reply(status, { error: "LOCAL_API_OFF", message: "off" });
        if (pathname.endsWith("/reports/budget")) return reply(200, "line;amount\nTravel;100\n", "text/csv;charset=UTF-8");
        if (init.method === "PATCH") return reply(403, { error: "FORBIDDEN", message: "You cannot change this project" });
        return reply(200, pathname.endsWith("/projects") ? [{ id: "pr1", name: "Fair" }] : { id: "x" });
    };
    return { requests, fetch };
}

async function started(scopes, options) {
    const api = fakeApi(scopes, options);
    const server = createMcpServer({ baseUrl: "http://127.0.0.1:9/api/local/v1/", token: "lpm_secret", fetch: api.fetch });
    const init = await server.handle({ jsonrpc: "2.0", id: 1, method: "initialize", params: { protocolVersion: "2025-03-26", capabilities: {}, clientInfo: { name: "test" } } });
    return { server, api, init };
}

const names = async (server) => (await server.handle({ jsonrpc: "2.0", id: 2, method: "tools/list" })).result.tools.map((t) => t.name);
const call = (server, name, args, id = 3) => server.handle({ jsonrpc: "2.0", id, method: "tools/call", params: { name, arguments: args } });

test("the tools offered are exactly those the token's scopes allow", async () => {
    const reader = await started(["projects:read"]);
    assert.equal(reader.init.result.protocolVersion, "2025-03-26");
    assert.deepEqual(reader.init.result.capabilities, { tools: { listChanged: false } });
    assert.deepEqual(await names(reader.server), ["whoami", "list_projects", "get_project"]);

    const all = await started(["projects:read", "workitems:read", "workitems:write", "reports:read"]);
    assert.deepEqual(await names(all.server), TOOLS.map((t) => t.name));
    const tools = (await all.server.handle({ jsonrpc: "2.0", id: 2, method: "tools/list" })).result.tools;
    assert.equal(tools.find((t) => t.name === "create_work_item").annotations.readOnlyHint, false);
    assert.equal(tools.find((t) => t.name === "list_projects").annotations.readOnlyHint, true);
    assert.deepEqual(tools.find((t) => t.name === "create_work_item").inputSchema.required, ["projectId", "title"]);

    // A tool outside the scopes is refused before reaching LibrePM.
    const before = reader.api.requests.length;
    const refused = await call(reader.server, "create_work_item", { projectId: "pr1", title: "x" });
    assert.equal(refused.error.code, -32602);
    assert.match(refused.error.message, /needs the scope workitems:write/);
    assert.equal(reader.api.requests.length, before);
});

test("a call becomes one local API request with the token, its answer text and data", async () => {
    const { server, api } = await started(["projects:read", "workitems:read", "workitems:write", "reports:read"]);
    const projects = await call(server, "list_projects", { includeArchived: true });
    assert.equal(projects.result.isError, false);
    assert.deepEqual(projects.result.structuredContent, { items: [{ id: "pr1", name: "Fair" }] });
    const last = api.requests.at(-1);
    assert.deepEqual([last.method, last.path, last.query, last.auth], ["GET", "/api/local/v1/projects", { includeArchived: "true" }, "Bearer lpm_secret"]);

    await call(server, "create_work_item", { projectId: "pr/1", title: "Book the hall", progress: 10 });
    assert.deepEqual([api.requests.at(-1).method, api.requests.at(-1).path, api.requests.at(-1).body], ["POST", "/api/local/v1/projects/pr%2F1/workitems", { title: "Book the hall", progress: 10 }]);

    const report = await call(server, "get_project_report", { projectId: "pr1", kind: "budget" });
    assert.equal(report.result.content[0].text, "line;amount\nTravel;100\n");
    assert.equal(api.requests.at(-1).query.format, "csv");
    assert.equal(report.result.structuredContent, undefined);

    // LibrePM's refusal comes back as a tool error, with its reason.
    const forbidden = await call(server, "update_work_item", { taskId: "t1", title: "Changed" });
    assert.equal(forbidden.result.isError, true);
    assert.match(forbidden.result.content[0].text, /refused the request \(403 FORBIDDEN\): You cannot change this project/);
});

test("arguments are checked against the tool's schema", async () => {
    const { server, api } = await started(["workitems:read", "workitems:write", "reports:read"]);
    const before = api.requests.length;
    for (const [name, args, reason] of [
        ["get_work_item", {}, /taskId is required/],
        ["get_work_item", { taskId: 3 }, /taskId must be of type string/],
        ["get_work_item", { taskId: "t", extra: 1 }, /extra is not an argument/],
        ["update_work_item", { taskId: "t", progress: 101 }, /progress is at most 100/],
        ["update_work_item", { taskId: "t", progress: 1.5 }, /progress must be of type integer/],
        ["get_project_report", { projectId: "p", kind: "salaries" }, /kind is one of budget, time-cost, grants/],
    ]) {
        const answer = await call(server, name, args);
        assert.equal(answer.error.code, -32602, name);
        assert.match(answer.error.message, reason);
    }
    assert.equal(api.requests.length, before);
});

test("without a usable local API the server says why at initialize", async () => {
    const off = await started(["projects:read"], { status: 404 });
    assert.match(off.init.error.message, /local API of LibrePM is off/);
    assert.equal((await off.server.handle({ jsonrpc: "2.0", id: 2, method: "tools/list" })).error.code, -32002);
    const revoked = await started([], { status: 401 });
    assert.match(revoked.init.error.message, /not valid, has expired or was revoked/);
    const noToken = createMcpServer({ baseUrl: "http://127.0.0.1:9", token: "", fetch: async () => { throw new Error("never"); } });
    assert.match((await noToken.handle({ jsonrpc: "2.0", id: 1, method: "initialize", params: {} })).error.message, /LIBREPM_TOKEN is not set/);
    const down = createMcpServer({ baseUrl: "http://127.0.0.1:9", token: "lpm_x", fetch: async () => { throw new Error("ECONNREFUSED"); } });
    assert.match((await down.handle({ jsonrpc: "2.0", id: 1, method: "initialize", params: {} })).error.message, /does not answer/);
});

test("JSON-RPC rules: notifications get no answer, unknown methods and bad messages an error", async () => {
    const { server } = await started(["projects:read"]);
    assert.equal(await server.handle({ jsonrpc: "2.0", method: "notifications/initialized" }), null);
    assert.deepEqual(await server.handle({ jsonrpc: "2.0", id: 7, method: "ping" }), { jsonrpc: "2.0", id: 7, result: {} });
    assert.equal((await server.handle({ jsonrpc: "2.0", id: 8, method: "resources/list" })).error.code, -32601);
    assert.equal((await server.handle({ id: 9, method: "ping" })).error.code, -32600);
    assert.equal((await server.handle([])).error.code, -32600);
});

test("the stdio server answers one line per request and nothing on stdout but JSON-RPC", async () => {
    const api = createServer((req, res) => {
        if (req.headers.authorization !== "Bearer lpm_stdio") { res.writeHead(401).end(); return; }
        res.writeHead(200, { "Content-Type": "application/json" });
        res.end(JSON.stringify(req.url.endsWith("/me") ? { profileId: "p", scopes: ["projects:read"] } : [{ id: "pr1" }]));
    });
    await new Promise((resolve) => api.listen(0, "127.0.0.1", resolve));
    const script = fileURLToPath(new URL("../electron/mcp-server.cjs", import.meta.url));
    const child = spawn(process.execPath, [script], {
        env: { PATH: process.env.PATH, LIBREPM_API_URL: `http://127.0.0.1:${api.address().port}/api/local/v1`, LIBREPM_TOKEN: "lpm_stdio" },
        stdio: ["pipe", "pipe", "pipe"],
    });
    let out = "";
    child.stdout.on("data", (chunk) => { out += chunk; });
    const messages = [
        { jsonrpc: "2.0", id: 1, method: "initialize", params: { protocolVersion: "2025-06-18", capabilities: {}, clientInfo: { name: "t" } } },
        { jsonrpc: "2.0", method: "notifications/initialized" },
        { jsonrpc: "2.0", id: 2, method: "tools/list" },
        { jsonrpc: "2.0", id: 3, method: "tools/call", params: { name: "list_projects", arguments: {} } },
    ];
    child.stdin.write(messages.map((m) => JSON.stringify(m)).join("\n") + "\nnot json\n");
    child.stdin.end();
    const code = await new Promise((resolve) => child.on("exit", resolve));
    await new Promise((resolve) => api.close(resolve));
    assert.equal(code, 0);
    const answers = out.trim().split("\n").map((line) => JSON.parse(line));
    assert.deepEqual(answers.map((a) => a.id), [1, 2, 3, null]);
    assert.equal(answers[0].result.serverInfo.name, "librepm");
    assert.deepEqual(answers[1].result.tools.map((t) => t.name), ["whoami", "list_projects", "get_project"]);
    assert.deepEqual(answers[2].result.structuredContent, { items: [{ id: "pr1" }] });
    assert.equal(answers[3].error.code, -32700);
});

test("the launch copies the server to the app's data and starts the installed app in Node mode", async () => {
    const { mcpLaunch, FILES } = require("../electron/mcp-launch.cjs");
    const copied = [];
    const fs = { mkdirSync: (dir, options) => copied.push(["mkdir", dir, options.recursive]), copyFileSync: (from, to) => copied.push(["copy", from, to]) };
    const appImage = mcpLaunch({ userData: "/home/u/.config/LibrePM", dataPath: "/home/u/.librepm", execPath: "/tmp/.mount_ab12/librepm", appImage: "/home/u/Apps/LibrePM.AppImage", source: "/tmp/.mount_ab12/resources/app.asar/electron", fs });
    assert.deepEqual(appImage, { command: "/home/u/Apps/LibrePM.AppImage", args: ["/home/u/.config/LibrePM/mcp/mcp-server.cjs"], env: { ELECTRON_RUN_AS_NODE: "1", LIBREPM_DATA_PATH: "/home/u/.librepm" } });
    assert.deepEqual(copied, [
        ["mkdir", "/home/u/.config/LibrePM/mcp", true],
        ...FILES.map((f) => ["copy", `/tmp/.mount_ab12/resources/app.asar/electron/${f}`, `/home/u/.config/LibrePM/mcp/${f}`]),
    ]);
    assert.equal(mcpLaunch({ userData: "/d", execPath: "/opt/LibrePM/librepm", source: "/s", fs }).command, "/opt/LibrePM/librepm");
});

test("the server finds the local API at the port of LibrePM's current start, asked again before each call", async () => {
    const { apiAddress, createMcpServer } = require("../electron/mcp-tools.cjs");
    const files = { "/home/u/.librepm/config/backend.port": JSON.stringify({ port: 41234, pid: 7 }) };
    const readFile = (file) => {
        if (!(file in files)) throw Object.assign(new Error("ENOENT"), { code: "ENOENT" });
        return files[file];
    };
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/home/u/.librepm" }, readFile), "http://127.0.0.1:41234/api/local/v1");
    assert.equal(apiAddress({ LIBREPM_API_URL: "http://127.0.0.1:9/api/local/v1", LIBREPM_DATA_PATH: "/home/u/.librepm" }, readFile), "http://127.0.0.1:9/api/local/v1");
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/elsewhere" }, readFile), null);
    assert.equal(apiAddress({}, readFile), null);
    files["/bad/config/backend.port"] = "{\"port\":\"x\"}";
    assert.equal(apiAddress({ LIBREPM_DATA_PATH: "/bad" }, readFile), null);

    // LibrePM restarts on another port between two calls: the server follows it.
    const seen = [];
    const fetch = async (url) => {
        seen.push(new URL(url).port);
        const body = new URL(url).pathname.endsWith("/me") ? { scopes: ["projects:read"] } : [];
        return { status: 200, headers: { get: () => "application/json" }, text: async () => JSON.stringify(body) };
    };
    const env = { LIBREPM_DATA_PATH: "/home/u/.librepm" };
    const server = createMcpServer({ baseUrl: () => apiAddress(env, readFile), token: "lpm_x", fetch });
    assert.ok((await server.handle({ jsonrpc: "2.0", id: 1, method: "initialize", params: {} })).result);
    files["/home/u/.librepm/config/backend.port"] = JSON.stringify({ port: 42999, pid: 8 });
    const listed = await server.handle({ jsonrpc: "2.0", id: 2, method: "tools/call", params: { name: "list_projects", arguments: {} } });
    assert.ok(listed.result, JSON.stringify(listed));
    assert.deepEqual(seen, ["41234", "42999"]);

    // Not started yet: the assistant is told, and nothing is called.
    delete files["/home/u/.librepm/config/backend.port"];
    const stopped = createMcpServer({ baseUrl: () => apiAddress(env, readFile), token: "lpm_x", fetch: async () => { throw new Error("never"); } });
    const refused = await stopped.handle({ jsonrpc: "2.0", id: 3, method: "initialize", params: {} });
    assert.equal(refused.error.code, -32002);
    assert.match(refused.error.message, /LibrePM is not running/);
});

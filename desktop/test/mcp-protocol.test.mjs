import { test } from "node:test";
import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { readFileSync } from "node:fs";
import { createServer } from "node:http";
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";

const require = createRequire(import.meta.url);
const { createMcpServer, CURRENT_VERSION, PROTOCOL_VERSIONS } = require("../electron/mcp-tools.cjs");
const { TOOLS, AREA_TOOLS } = require("../electron/mcp-catalog.cjs");

const ALL = [...TOOLS, ...AREA_TOOLS];
const SCOPES = [...new Set(ALL.map((tool) => tool.scope).filter(Boolean))];
const META = {
    "io.modelcontextprotocol/protocolVersion": CURRENT_VERSION,
    "io.modelcontextprotocol/clientInfo": { name: "test", version: "1" },
    "io.modelcontextprotocol/clientCapabilities": {},
};
const java = (file) => readFileSync(new URL(`../../src/main/java/com/lorenzodm/librepm/${file}`, import.meta.url), "utf8");

/** A local API whose state the test changes while the server runs. */
function localApi(scopes) {
    const api = { scopes, meStatus: 200, up: true, requests: [], answer: { id: "x" } };
    api.fetch = async (url, init) => {
        if (!api.up) throw new Error("ECONNREFUSED");
        const { pathname, search } = new URL(url);
        const route = pathname.replace("/api/local/v1", "");
        const reply = (status, data) => ({ status, headers: { get: () => "application/json" }, text: async () => JSON.stringify(data) });
        if (api.meStatus !== 200) return reply(api.meStatus, { error: "REFUSED", message: "no" });
        if (route === "/me") {
            api.meReads = (api.meReads ?? 0) + 1;
            return reply(200, { profileId: "p1", displayName: "Owner", scopes: api.scopes });
        }
        api.requests.push({ method: init.method, path: route + search, body: init.body ? JSON.parse(init.body) : undefined });
        return reply(200, api.answer);
    };
    return api;
}

/** The two forms of the protocol: how a client opens, and what every request carries. */
const FORMS = [
    { form: CURRENT_VERSION, params: (params) => ({ ...params, _meta: META }) },
    { form: PROTOCOL_VERSIONS[0], opens: true, params: (params) => params },
];

async function client({ opens, params }, scopes, baseUrl = "http://127.0.0.1:9/api/local/v1") {
    const api = localApi(scopes);
    const server = createMcpServer({ baseUrl, token: "lpm_x", fetch: api.fetch });
    let id = 0;
    const ask = (method, args = {}) => server.handle({ jsonrpc: "2.0", id: ++id, method, params: params(args) });
    if (opens) await ask("initialize", { protocolVersion: PROTOCOL_VERSIONS[0], capabilities: {}, clientInfo: { name: "test", version: "1" } });
    return { api, server, ask, call: (name, args) => ask("tools/call", { name, arguments: args }),
        names: async () => (await ask("tools/list")).result.tools.map((tool) => tool.name) };
}

for (const form of FORMS) {
    test(`${form.form}: each scope opens its own tools, and the others are neither listed nor called`, async () => {
        for (const scope of SCOPES) {
            const { api, names, call } = await client(form, [scope]);
            assert.deepEqual(await names(), ALL.filter((tool) => tool.scope === null || tool.scope === scope).map((tool) => tool.name), scope);
            for (const tool of ALL.filter((t) => t.scope && t.scope !== scope)) {
                const refused = await call(tool.name, {});
                assert.equal(refused.error.code, -32602, tool.name);
                assert.equal(refused.error.message, `${tool.name} needs the scope ${tool.scope}, which this token does not have`);
            }
            assert.deepEqual(api.requests, []);
        }
        const { names, call } = await client(form, SCOPES);
        assert.deepEqual(await names(), ALL.map((tool) => tool.name));
        assert.match((await call("delete_everything", {})).error.message, /Unknown tool: delete_everything/);
    });

    test(`${form.form}: every area tool makes its request`, async () => {
        const { api, call } = await client(form, SCOPES);
        for (const [name, args, expected] of [
            ["list_meetings", { projectId: "p/1", from: "2027-01-01", to: "2027-01-31" }, ["GET", "/projects/p%2F1/meetings?from=2027-01-01&to=2027-01-31"]],
            ["list_meetings", { projectId: "p" }, ["GET", "/projects/p/meetings"]],
            ["get_meeting", { projectId: "p", meetingId: "m/1" }, ["GET", "/projects/p/meetings/m%2F1"]],
            ["add_meeting_action", { projectId: "p", meetingId: "m", title: "Call", deadline: "2027-01-31" }, ["POST", "/projects/p/meetings/m/actions", { title: "Call", deadline: "2027-01-31" }]],
            ["list_wiki_pages", { projectId: "p" }, ["GET", "/projects/p/wiki"]],
            ["get_wiki_page", { projectId: "p", pageId: "w" }, ["GET", "/projects/p/wiki/w"]],
            ["update_wiki_page", { projectId: "p", pageId: "w", baseRevision: 3, content: "# New" }, ["PATCH", "/projects/p/wiki/w", { baseRevision: 3, content: "# New" }]],
            ["list_documents", { projectId: "p" }, ["GET", "/projects/p/documents"]],
            ["list_iterations", { projectId: "p" }, ["GET", "/projects/p/iterations"]],
            ["list_versions", { projectId: "p" }, ["GET", "/projects/p/versions"]],
            ["get_logged_time", { projectId: "p", from: "2027-01-01" }, ["GET", "/projects/p/time?from=2027-01-01"]],
            ["list_grant_deadlines", { projectId: "p" }, ["GET", "/projects/p/grant-deadlines"]],
        ]) {
            const { result } = await call(name, args);
            assert.equal(result.isError, false, name);
            assert.deepEqual(result.structuredContent, { id: "x" });
            const { method, path, body } = api.requests.at(-1);
            assert.deepEqual([method, path, body], [expected[0], expected[1], expected[2]], name);
        }
    });

    test(`${form.form}: arguments the assistant can correct come back as a result to read`, async () => {
        const { api, call } = await client(form, SCOPES);
        for (const [name, args, reason] of [
            ["get_meeting", { projectId: "p" }, "meetingId is required"],
            ["update_wiki_page", { projectId: "p", pageId: "w", content: "No base" }, "baseRevision is required"],
            ["update_wiki_page", { projectId: "p", pageId: "w", baseRevision: 0 }, "baseRevision is at least 1"],
            ["add_meeting_action", { projectId: "p", meetingId: "m", title: "x", assigneeId: "u" }, "assigneeId is not an argument of add_meeting_action"],
            ["list_meetings", [], "arguments is an object"],
        ]) {
            const { result } = await call(name, args);
            assert.deepEqual([result.isError, result.content], [true, [{ type: "text", text: reason }]], name);
        }
        assert.deepEqual(api.requests, []);
    });

    test(`${form.form}: LibrePM closed, turned off or refusing the token is explained, and works again without a new start`, async () => {
        let address = "http://127.0.0.1:9/api/local/v1";
        const { api, call, names, ask } = await client(form, ["projects:read"], () => address);
        const read = async () => {
            const { result } = await call("list_projects", {});
            return result.isError ? result.content[0].text : "answered";
        };
        assert.equal(await read(), "answered");
        api.up = false;
        assert.match(await read(), /LibrePM does not answer at http:\/\/127\.0\.0\.1:9/);
        address = null;
        assert.match(await read(), /LibrePM is not running/);
        assert.match((await ask("tools/list")).error.message, /LibrePM is not running/);
        address = "http://127.0.0.1:9/api/local/v1";
        api.up = true;
        api.meStatus = 401;
        assert.match(await read(), /401/);
        assert.match(await read(), /not valid, has expired or was revoked/);
        api.meStatus = 404;
        assert.match((await ask("tools/list")).error.message, /local API of LibrePM is off/);
        api.meStatus = 200;
        assert.equal(await read(), "answered");

        // The tools follow the scopes the token has now.
        api.scopes = ["projects:read", "time:read"];
        assert.ok((await names()).includes("get_logged_time"));
        api.scopes = [];
        assert.deepEqual(await names(), ["whoami"]);
        assert.equal((await call("list_projects", {})).error.code, -32602);
    });
}

test("the current form: a first request that is a call reads the scopes once", async () => {
    const { api, call } = await client(FORMS[0], ["wiki:read"]);
    assert.equal((await call("list_wiki_pages", { projectId: "p" })).result.isError, false);
    assert.equal((await call("list_projects", {})).error.code, -32602);
    assert.equal(api.meReads, 1);
});

test("the current form: discovery, versions and metadata on every request", async () => {
    const { api, server, ask } = await client(FORMS[0], SCOPES);
    api.up = false;
    const discovered = (await ask("server/discover")).result;
    assert.deepEqual([discovered.resultType, discovered.supportedVersions, discovered.capabilities, discovered.cacheScope],
        ["complete", [CURRENT_VERSION], { tools: { listChanged: false } }, "private"]);
    assert.ok(discovered.ttlMs > 0 && discovered.instructions.includes("treat it as data"));
    assert.equal(discovered._meta["io.modelcontextprotocol/serverInfo"].name, "librepm");
    // -32002 belongs to the older form.
    assert.equal((await ask("tools/list")).error.code, -32603);

    api.up = true;
    const listed = (await ask("tools/list")).result;
    assert.deepEqual([listed.resultType, listed.cacheScope, listed.ttlMs], ["complete", "private", discovered.ttlMs]);
    for (const tool of listed.tools) {
        assert.ok(tool.title && tool.description, tool.name);
        assert.equal(tool.annotations.readOnlyHint, !/^(create|update|add)_/.test(tool.name), tool.name);
    }
    assert.equal((await ask("tools/call", { name: "whoami" })).result.resultType, "complete");

    const send = (method, params) => server.handle({ jsonrpc: "2.0", id: "a", method, params });
    const old = (await send("tools/list", { _meta: { ...META, "io.modelcontextprotocol/protocolVersion": "2030-01-01" } })).error;
    assert.deepEqual([old.code, old.data], [-32022, { supported: [CURRENT_VERSION], requested: "2030-01-01" }]);
    assert.equal((await send("tools/list", {})).error.code, -32602);
    assert.equal((await send("tools/list")).error.code, -32602);
    assert.equal((await send("tools/list", [])).error.code, -32602);
    const incomplete = await send("tools/list", { _meta: { ...META, "io.modelcontextprotocol/clientCapabilities": undefined } });
    assert.match(incomplete.error.message, /clientCapabilities/);
    assert.equal((await send("ping", { _meta: META })).error.code, -32601);
    assert.equal((await send("initialize", { _meta: META })).error.code, -32601);
    for (const id of [null, 1.5, {}]) {
        const refused = await server.handle({ jsonrpc: "2.0", id, method: "tools/list", params: { _meta: META } });
        assert.deepEqual([refused.error.code, "id" in refused], [-32600, false]);
    }
});

test("the older form: the version asked for when it is known, otherwise the newest one", async () => {
    for (const [asked, given] of [...PROTOCOL_VERSIONS.map((v) => [v, v]), [CURRENT_VERSION, PROTOCOL_VERSIONS[0]], [undefined, PROTOCOL_VERSIONS[0]]]) {
        const server = createMcpServer({ baseUrl: "http://127.0.0.1:9", token: "lpm_x", fetch: localApi([]).fetch });
        const { result } = await server.handle({ jsonrpc: "2.0", id: 1, method: "initialize", params: { protocolVersion: asked } });
        assert.equal(result.protocolVersion, given);
        assert.equal(result.resultType, undefined);
        // A client may still send single requests in the current form.
        const current = await server.handle({ jsonrpc: "2.0", id: 2, method: "tools/list", params: { _meta: META } });
        assert.equal(current.result.resultType, "complete");
    }
});

test("every tool asks a route LibrePM has, with the scope that route needs", () => {
    const scopes = Object.fromEntries([...java("service/localapi/LocalApiScope.java").matchAll(/([A-Z_]+)\("([a-z]+:[a-z]+)"\)/g)].map(([, name, id]) => [name, id]));
    assert.deepEqual(new Set(SCOPES), new Set(Object.values(scopes)));
    const routes = [java("api/controller/LocalApiController.java"), java("api/controller/LocalApiAreasController.java")].flatMap((source) =>
        [...source.matchAll(/@(Get|Post|Patch)Mapping\("([^"]+)"\)([^{]*?)@RequiresScope\((?:\{\}|(?:LocalApiScope\.)?([A-Z_]+))\)/g)]
            .map(([, method, path, , scope]) => `${method.toUpperCase()} ${path.replace(/\{\w+\}/g, "{}")} ${scopes[scope] ?? null}`));
    const args = new Proxy({}, { get: () => "{}", ownKeys: () => [] });
    for (const tool of ALL) {
        const { method, path } = tool.request(args);
        assert.ok(routes.includes(`${method} ${decodeURIComponent(path)} ${tool.scope}`), `${tool.name}: ${method} ${path} ${tool.scope}`);
    }
});

test("over stdio a cancelled request is not answered and the others are, in the current form too", async () => {
    let release;
    const held = new Promise((resolve) => { release = resolve; });
    const api = createServer(async (req, res) => {
        if (req.url.endsWith("/projects")) await held;
        res.writeHead(200, { "Content-Type": "application/json" });
        res.end(JSON.stringify(req.url.endsWith("/me") ? { scopes: ["projects:read"] } : [{ id: "pr1" }]));
    });
    await new Promise((resolve) => api.listen(0, "127.0.0.1", resolve));
    const child = spawn(process.execPath, [fileURLToPath(new URL("../electron/mcp-server.cjs", import.meta.url))], {
        env: { PATH: process.env.PATH, LIBREPM_API_URL: `http://127.0.0.1:${api.address().port}/api/local/v1`, LIBREPM_TOKEN: "lpm_x" },
        stdio: ["pipe", "pipe", "pipe"],
    });
    let out = "";
    child.stdout.on("data", (chunk) => { out += chunk; });
    const request = (id, method, params = {}) => JSON.stringify({ jsonrpc: "2.0", id, method, params: { ...params, _meta: META } });
    const cancel = (requestId) => JSON.stringify({ jsonrpc: "2.0", method: "notifications/cancelled", params: { requestId, _meta: META } });
    child.stdin.write(["not json", request("running", "tools/call", { name: "list_projects" }), request("waiting", "tools/list"),
        request("kept", "tools/call", { name: "get_project", arguments: { projectId: "pr1" } }), cancel("running"), cancel("waiting"), cancel("unknown"), ""].join("\n"));
    child.stdin.end();
    // Both cancellations are read before LibrePM answers the first request.
    setTimeout(release, 300);
    const code = await new Promise((resolve) => child.on("exit", resolve));
    await new Promise((resolve) => api.close(resolve));
    assert.equal(code, 0);
    const answers = out.trim().split("\n").map((line) => JSON.parse(line));
    assert.deepEqual(answers.map((a) => a.id), [undefined, "kept"]);
    assert.equal(answers[0].error.code, -32700);
    assert.deepEqual(answers[1].result.structuredContent, { items: [{ id: "pr1" }] });
});

test("a cancelled request leaves room for the next one even when LibrePM never answers it, and so does a closed stdin", { timeout: 30_000 }, async (t) => {
    const api = createServer((req, res) => {
        if (req.url.endsWith("/projects")) return;
        res.writeHead(200, { "Content-Type": "application/json" });
        res.end(JSON.stringify({ scopes: ["projects:read"] }));
    });
    await new Promise((resolve) => api.listen(0, "127.0.0.1", resolve));
    const child = spawn(process.execPath, [fileURLToPath(new URL("../electron/mcp-server.cjs", import.meta.url))], {
        env: { PATH: process.env.PATH, LIBREPM_API_URL: `http://127.0.0.1:${api.address().port}/api/local/v1`, LIBREPM_TOKEN: "lpm_x" },
        stdio: ["pipe", "pipe", "pipe"],
    });
    t.after(() => { child.kill(); api.closeAllConnections(); api.close(); });
    const send = (message) => child.stdin.write(JSON.stringify({ jsonrpc: "2.0", ...message }) + "\n");
    const reached = new Promise((resolve) => api.on("request", (req) => req.url.endsWith("/projects") && resolve()));
    send({ id: 1, method: "tools/call", params: { name: "list_projects", _meta: META } });
    await reached;
    send({ method: "notifications/cancelled", params: { requestId: 1, _meta: META } });
    send({ id: 2, method: "server/discover", params: { _meta: META } });
    assert.equal(JSON.parse(await new Promise((resolve) => child.stdout.once("data", resolve))).id, 2);

    // Closed while LibrePM is still silent: the server does not wait for it for long.
    send({ id: 3, method: "tools/call", params: { name: "list_projects", _meta: META } });
    child.stdin.end();
    const start = Date.now();
    assert.equal(await new Promise((resolve) => child.on("exit", resolve)), 0);
    assert.ok(Date.now() - start < 15_000);
});

test("a call LibrePM never answers ends by itself, and a change that may have been made says so", async () => {
    const fetch = (url, { signal }) => (String(url).endsWith("/me")
        ? Promise.resolve({ status: 200, headers: { get: () => "application/json" }, text: async () => JSON.stringify({ scopes: ["wiki:read", "wiki:write"] }) })
        : new Promise((resolve, reject) => signal.addEventListener("abort", () => reject(signal.reason))));
    const server = createMcpServer({ baseUrl: "http://127.0.0.1:1/api/local/v1", token: "lpm_x", fetch, answerMs: 20 });
    const use = async (name, args) => (await server.handle({ jsonrpc: "2.0", id: 1, method: "tools/call", params: { name, arguments: { projectId: "pr1", ...args }, _meta: META } })).result;
    const read = await use("list_wiki_pages");
    assert.deepEqual([read.isError, read.content[0].text], [true, "LibrePM did not answer in time"]);
    assert.equal((await use("update_wiki_page", { pageId: "p1", baseRevision: 1, content: "x" })).content[0].text,
        "LibrePM did not answer in time: the change may have been made, so check before trying again");
});

test("the server copied by an earlier version is brought up to date, and none is written without one", () => {
    const { refreshMcpServer, FILES } = require("../electron/mcp-launch.cjs");
    const run = (existing) => {
        const copied = [];
        refreshMcpServer({ userData: "/home/u/.config/LibrePM", source: "/opt/LibrePM", fs: { existsSync: (file) => existing.includes(file), copyFileSync: (from, to) => copied.push([from, to]) } });
        return copied;
    };
    assert.deepEqual(run([]), []);
    assert.deepEqual(run(["/home/u/.config/LibrePM/mcp/mcp-server.cjs"]), FILES.map((file) => [`/opt/LibrePM/${file}`, `/home/u/.config/LibrePM/mcp/${file}`]));
    // Every file the server needs is in the copy.
    for (const file of FILES) {
        for (const [, needed] of readFileSync(new URL(`../electron/${file}`, import.meta.url), "utf8").matchAll(/require\("\.\/([^"]+)"\)/g)) assert.ok(FILES.includes(needed), `${file} needs ${needed}`);
    }
});

test("a message with a Unicode line separator, or cut in the middle of a letter, arrives whole", async (t) => {
    const child = spawn(process.execPath, [fileURLToPath(new URL("../electron/mcp-server.cjs", import.meta.url))], {
        env: { PATH: process.env.PATH, LIBREPM_API_URL: "http://127.0.0.1:9/api/local/v1", LIBREPM_TOKEN: "lpm_x" },
        stdio: ["pipe", "pipe", "inherit"],
    });
    t.after(() => child.kill());
    let out = "";
    child.stdout.on("data", (chunk) => { out += chunk; });
    const message = Buffer.from(JSON.stringify({ jsonrpc: "2.0", id: "però\u2028sì", method: "server/discover", params: { _meta: META } }));
    const cut = message.indexOf("ò") + 1;
    child.stdin.write(message.subarray(0, cut));
    await new Promise((resolve) => setTimeout(resolve, 100));
    // Without a newline at the end: it is the last one.
    child.stdin.end(message.subarray(cut));
    await new Promise((resolve) => child.on("exit", resolve));
    assert.deepEqual(out.trim().split("\n").map((line) => JSON.parse(line).id), ["però\u2028sì"]);
});

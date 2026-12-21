"use strict";

/**
 * The LibrePM MCP server, without transport: JSON-RPC 2.0 messages in, answers out. It speaks only to the local API
 * of this computer with one personal token, and offers only the tools the token's scopes allow: what the token cannot
 * do is not listed, and a call to it is refused before reaching LibrePM. No dependency beyond Node.
 */

const path = require("node:path");

const PROTOCOL_VERSIONS = ["2025-06-18", "2025-03-26", "2024-11-05"];
const SERVER_INFO = { name: "librepm", title: "LibrePM", version: "1" };
const REPORT_KINDS = ["budget", "time-cost", "grants"];
const WORK_ITEM_FIELDS = {
    title: { type: "string", description: "Title of the task" },
    description: { type: "string", description: "Description of the task" },
    type: { type: "string", description: "Type of the task, one of the types listed by get_work_item_options" },
    statusId: { type: "string", description: "Status id, from get_work_item_options" },
    priorityId: { type: "string", description: "Priority id, from get_work_item_options" },
    deadline: { type: "string", description: "Deadline as YYYY-MM-DD" },
    progress: { type: "integer", minimum: 0, maximum: 100, description: "Progress in percent" },
};
const id = (name, description) => ({ [name]: { type: "string", description } });
const object = (properties, required = []) => ({ type: "object", properties, required, additionalProperties: false });

/** Every tool: the scope it needs, how it is described to the assistant and the local API request it makes. */
const TOOLS = [
    {
        name: "whoami", scope: null, readOnly: true,
        description: "The LibrePM profile this server acts as, and the scopes of its token.",
        inputSchema: object({}),
        request: () => ({ method: "GET", path: "/me" }),
    },
    {
        name: "list_projects", scope: "projects:read", readOnly: true,
        description: "The projects the profile can read, with register code, name and status.",
        inputSchema: object({ includeArchived: { type: "boolean", description: "Also archived projects" } }),
        request: (a) => ({ method: "GET", path: "/projects", query: { includeArchived: a.includeArchived } }),
    },
    {
        name: "get_project", scope: "projects:read", readOnly: true,
        description: "One project by id.",
        inputSchema: object(id("projectId", "Project id"), ["projectId"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}` }),
    },
    {
        name: "list_work_items", scope: "workitems:read", readOnly: true,
        description: "The tasks of a project, optionally filtered by status name or a search in the title.",
        inputSchema: object({ ...id("projectId", "Project id"), status: { type: "string", description: "Status name" },
            search: { type: "string", description: "Text to look for in the title" },
            includeArchived: { type: "boolean", description: "Also archived tasks" } }, ["projectId"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}/workitems`,
            query: { status: a.status, search: a.search, includeArchived: a.includeArchived } }),
    },
    {
        name: "get_work_item", scope: "workitems:read", readOnly: true,
        description: "One task by id.",
        inputSchema: object(id("taskId", "Task id"), ["taskId"]),
        request: (a) => ({ method: "GET", path: `/workitems/${encodeURIComponent(a.taskId)}` }),
    },
    {
        name: "get_work_item_options", scope: "workitems:read", readOnly: true,
        description: "The statuses, priorities and types a task can have.",
        inputSchema: object({}),
        request: () => ({ method: "GET", path: "/workitem-options" }),
    },
    {
        name: "create_work_item", scope: "workitems:write", readOnly: false,
        description: "Creates a task in a project, within what the profile may change.",
        inputSchema: object({ ...id("projectId", "Project id"), ...WORK_ITEM_FIELDS }, ["projectId", "title"]),
        request: ({ projectId, ...fields }) => ({ method: "POST", path: `/projects/${encodeURIComponent(projectId)}/workitems`, body: fields }),
    },
    {
        name: "update_work_item", scope: "workitems:write", readOnly: false,
        description: "Changes the given fields of a task; the others stay as they are.",
        inputSchema: object({ ...id("taskId", "Task id"), ...WORK_ITEM_FIELDS }, ["taskId"]),
        request: ({ taskId, ...fields }) => ({ method: "PATCH", path: `/workitems/${encodeURIComponent(taskId)}`, body: fields }),
    },
    {
        name: "get_project_metrics", scope: "reports:read", readOnly: true,
        description: "The metrics of a project: progress, schedule, effort and the others the profile may read.",
        inputSchema: object(id("projectId", "Project id"), ["projectId"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}/metrics` }),
    },
    {
        name: "get_project_report", scope: "reports:read", readOnly: true,
        description: "A report of a project as CSV text: budget, time-cost or grants.",
        inputSchema: object({ ...id("projectId", "Project id"), kind: { type: "string", enum: REPORT_KINDS, description: "Which report" } }, ["projectId", "kind"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}/reports/${encodeURIComponent(a.kind)}`, query: { format: "csv" } }),
    },
];

class RpcError extends Error {
    constructor(code, message) {
        super(message);
        this.code = code;
    }
}

/** Checks the arguments against the tool's input schema: required, known, of the declared type. */
function checkArguments(tool, args) {
    if (args === undefined || args === null) args = {};
    if (typeof args !== "object" || Array.isArray(args)) throw new RpcError(-32602, "arguments is an object");
    const { properties, required } = tool.inputSchema;
    for (const name of required) if (args[name] === undefined || args[name] === null || args[name] === "") throw new RpcError(-32602, `${name} is required`);
    for (const [name, value] of Object.entries(args)) {
        const property = properties[name];
        if (!property) throw new RpcError(-32602, `${name} is not an argument of ${tool.name}`);
        const ok = property.type === "integer" ? Number.isInteger(value) : typeof value === property.type;
        if (!ok) throw new RpcError(-32602, `${name} must be of type ${property.type}`);
        if (property.enum && !property.enum.includes(value)) throw new RpcError(-32602, `${name} is one of ${property.enum.join(", ")}`);
        if (property.minimum !== undefined && value < property.minimum) throw new RpcError(-32602, `${name} is at least ${property.minimum}`);
        if (property.maximum !== undefined && value > property.maximum) throw new RpcError(-32602, `${name} is at most ${property.maximum}`);
    }
    return args;
}

/**
 * The server for one token. `fetch` is injected (the global one in the real server). The token's scopes are read
 * once, at `initialize`, from `GET /me`: the tools follow them.
 */
function createMcpServer({ baseUrl, token, fetch }) {
    let scopes = null;
    // The desktop app listens on another port at every start: a function is asked again before each call.
    const currentBase = () => String((typeof baseUrl === "function" ? baseUrl() : baseUrl) || "").replace(/\/+$/, "");

    async function api({ method, path: route, query, body }) {
        const base = currentBase();
        if (!base) throw new RpcError(-32002, "LibrePM is not running: start it, then try again");
        const url = new URL(base + route);
        for (const [key, value] of Object.entries(query || {})) if (value !== undefined && value !== null && value !== "") url.searchParams.set(key, String(value));
        const response = await fetch(url, {
            method,
            headers: { Authorization: `Bearer ${token}`, Accept: "application/json, text/csv", ...(body ? { "Content-Type": "application/json" } : {}) },
            body: body ? JSON.stringify(body) : undefined,
        });
        const text = await response.text();
        return { status: response.status, type: response.headers.get("content-type") || "", text };
    }

    const available = () => TOOLS.filter((tool) => tool.scope === null || scopes.includes(tool.scope));

    async function initialize(params) {
        if (!token) throw new RpcError(-32002, "LIBREPM_TOKEN is not set: create a personal token in LibrePM, Settings › Local API");
        let me;
        try {
            me = await api({ method: "GET", path: "/me" });
        } catch (error) {
            if (error instanceof RpcError) throw error;
            throw new RpcError(-32002, `LibrePM does not answer at ${currentBase()}: start LibrePM and turn on the local API`);
        }
        if (me.status === 404) throw new RpcError(-32002, "The local API of LibrePM is off: turn it on in Settings › Local API");
        if (me.status === 401) throw new RpcError(-32002, "The token is not valid, has expired or was revoked");
        if (me.status !== 200) throw new RpcError(-32002, `LibrePM answered ${me.status}`);
        scopes = JSON.parse(me.text).scopes || [];
        const requested = params?.protocolVersion;
        return {
            protocolVersion: PROTOCOL_VERSIONS.includes(requested) ? requested : PROTOCOL_VERSIONS[0],
            capabilities: { tools: { listChanged: false } },
            serverInfo: SERVER_INFO,
            instructions: `LibrePM project management data of one profile. Tools follow the token's scopes: ${scopes.join(", ") || "none"}.`,
        };
    }

    async function call(params) {
        const tool = available().find((t) => t.name === params?.name);
        if (!tool) {
            const known = TOOLS.find((t) => t.name === params?.name);
            throw new RpcError(-32602, known ? `${known.name} needs the scope ${known.scope}, which this token does not have` : `Unknown tool: ${params?.name}`);
        }
        const answer = await api(tool.request(checkArguments(tool, params.arguments)));
        const ok = answer.status >= 200 && answer.status < 300;
        let text = answer.text;
        if (!ok) {
            try {
                const error = JSON.parse(answer.text);
                text = `LibrePM refused the request (${answer.status}${error.error ? " " + error.error : ""}): ${error.message || answer.text}`;
            } catch {
                text = `LibrePM refused the request (${answer.status})`;
            }
        }
        const result = { content: [{ type: "text", text }], isError: !ok };
        if (ok && answer.type.includes("json")) {
            const data = JSON.parse(answer.text);
            result.structuredContent = Array.isArray(data) ? { items: data } : data;
        }
        return result;
    }

    /** One JSON-RPC message; the answer, or null for a notification. */
    async function handle(message) {
        const isRequest = message && typeof message === "object" && message.id !== undefined && message.id !== null;
        if (!message || message.jsonrpc !== "2.0" || typeof message.method !== "string") {
            return isRequest || !message?.method ? { jsonrpc: "2.0", id: message?.id ?? null, error: { code: -32600, message: "Invalid request" } } : null;
        }
        if (!isRequest) return null;
        try {
            let result;
            switch (message.method) {
                case "initialize": result = await initialize(message.params); break;
                case "ping": result = {}; break;
                case "tools/list":
                    if (scopes === null) throw new RpcError(-32002, "Initialize first");
                    result = { tools: available().map(({ name, description, inputSchema, readOnly }) => ({
                        name, description, inputSchema, annotations: { readOnlyHint: readOnly, destructiveHint: false, openWorldHint: false },
                    })) };
                    break;
                case "tools/call":
                    if (scopes === null) throw new RpcError(-32002, "Initialize first");
                    result = await call(message.params);
                    break;
                default: throw new RpcError(-32601, `Method not found: ${message.method}`);
            }
            return { jsonrpc: "2.0", id: message.id, result };
        } catch (error) {
            return { jsonrpc: "2.0", id: message.id, error: { code: error.code ?? -32603, message: error.message } };
        }
    }

    return { handle };
}

/**
 * Where the local API answers now: LIBREPM_API_URL when it is set, otherwise the port LibrePM wrote at its last start
 * in config/backend.port of its data folder (LIBREPM_DATA_PATH), only while alive(pid) says the process that wrote it
 * still runs (a file left by a crash names a port someone else may hold, and the token is not sent there); null
 * otherwise.
 */
function apiAddress(env, readFile, alive = () => true) {
    if (env.LIBREPM_API_URL) return env.LIBREPM_API_URL;
    if (!env.LIBREPM_DATA_PATH) return null;
    try {
        const { join } = path.posix.isAbsolute(env.LIBREPM_DATA_PATH) ? path.posix : path;
        const { port, pid } = JSON.parse(readFile(join(env.LIBREPM_DATA_PATH, "config", "backend.port"), "utf8"));
        if (!Number.isInteger(port) || port < 1 || port > 65535 || !Number.isInteger(pid) || !alive(pid)) return null;
        return `http://127.0.0.1:${port}/api/local/v1`;
    } catch {
        return null;
    }
}

/** Whether a process of this user with that id runs: signal 0 checks without sending anything. */
function processAlive(pid) {
    try {
        process.kill(pid, 0);
        return true;
    } catch {
        return false;
    }
}

module.exports = { createMcpServer, apiAddress, processAlive, TOOLS, PROTOCOL_VERSIONS };

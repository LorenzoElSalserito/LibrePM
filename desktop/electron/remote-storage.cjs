"use strict";

// Remote copies of project documents, by the suite contract "Suite remote storage v1": a WebDAV server of the
// user's own (Nextcloud, ownCloud, a NAS…) or a folder that a cloud's desktop client keeps in sync. The settings
// belong to the installation and stay in the main process; the password is kept only through the operating
// system's secure storage and never leaves this module, not even towards the renderer or the backend.

const crypto = require("node:crypto");
const fs = require("node:fs");
const http = require("node:http");
const net = require("node:net");
const os = require("node:os");
const path = require("node:path");
const tls = require("node:tls");

const APP_FOLDER = "LibrePM";
const SETTINGS_FILE = "remote-storage.json";
const CONNECT_TIMEOUT = 10_000;
const REQUEST_TIMEOUT = 120_000;
const MAX_SUFFIX = 50;
const MAX_RESPONSE = 4 * 1024 * 1024;
const CODES = new Set(["unreachable", "unauthorized", "forbidden", "notWebdav", "untrustedCertificate", "certificateChanged",
    "insecureHttp", "quotaExceeded", "timeout", "verifyFailed", "keyringUnavailable", "invalidSettings", "disabled"]);

/** Helpers that only pre-fill the address, in the suite's order: labels are brand names and stay as they are. */
const PRESETS = [
    { id: "nextcloud", label: "Nextcloud", url: "https://<server>/remote.php/dav/files/<user>/" },
    { id: "owncloud", label: "ownCloud", url: "https://<server>/remote.php/webdav/" },
    { id: "pcloud", label: "pCloud (EU)", url: "https://ewebdav.pcloud.com/" },
    { id: "pcloud-us", label: "pCloud (US)", url: "https://webdav.pcloud.com/" },
    { id: "koofr", label: "Koofr", url: "https://app.koofr.net/dav/Koofr/" },
    { id: "kdrive", label: "kDrive", url: "https://<kDrive id>.connect.kdrive.infomaniak.com/" },
    { id: "yandex", label: "Yandex Disk", url: "https://webdav.yandex.com/" },
    { id: "magentacloud", label: "MagentaCLOUD", url: "https://magentacloud.de/remote.php/webdav/" },
    { id: "storagebox", label: "Hetzner Storage Box", url: "https://<user>.your-storagebox.de/" },
    { id: "nas", label: "NAS (Synology, QNAP…)", url: "https://<nas>:<port>/" },
    { id: "custom", label: null, url: "" }, // "Other WebDAV server", translated by the interface
];

class StorageError extends Error {
    constructor(code, extra = {}) {
        super(code);
        this.code = CODES.has(code) ? code : "unreachable";
        Object.assign(this, extra);
    }
}

/** ASCII lowercase words joined by "-", at most 60 characters: the slug of the document register. */
function slug(text, fallback = "document") {
    const value = String(text ?? "").normalize("NFKD").replace(/[̀-ͯ]/g, "").toLowerCase()
        .replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "").slice(0, 60).replace(/-+$/g, "");
    return value || fallback;
}

/** yyyyMMdd_HHmmss in UTC. */
function stamp(date) {
    const p = (n) => String(n).padStart(2, "0");
    return `${date.getUTCFullYear()}${p(date.getUTCMonth() + 1)}${p(date.getUTCDate())}_${p(date.getUTCHours())}${p(date.getUTCMinutes())}${p(date.getUTCSeconds())}`;
}

/** {type}_{subject}_{yyyyMMdd_HHmmss}.{ext}, the extension taken from the original file name. */
function documentName({ docType, title, fileName }, date) {
    const ext = /\.([A-Za-z0-9]{1,10})$/.exec(String(fileName ?? ""))?.[1]?.toLowerCase();
    return `${slug(docType, "other")}_${slug(title)}_${stamp(date)}${ext ? `.${ext}` : ""}`;
}

/** The n-th name for a collision: _2, _3… before the extension. */
function withSuffix(name, n) {
    if (n < 2) return name;
    const dot = name.lastIndexOf(".");
    return dot > 0 ? `${name.slice(0, dot)}_${n}${name.slice(dot)}` : `${name}_${n}`;
}

function sidecar(hex, name) {
    return `${hex}  ${name}\n`;
}

/** Loopback and private addresses, where plain http is tolerated with a warning. */
function privateHost(hostname) {
    const host = String(hostname).replace(/^\[|\]$/g, "").toLowerCase();
    if (host === "localhost" || host.endsWith(".local")) return true;
    if (net.isIPv4(host)) {
        const [a, b] = host.split(".").map(Number);
        return a === 127 || a === 10 || (a === 172 && b >= 16 && b <= 31) || (a === 192 && b === 168) || (a === 169 && b === 254);
    }
    if (net.isIPv6(host)) {
        if (host === "::1") return true;
        const first = parseInt(host.split(":")[0] || "0", 16);
        return (first & 0xfe00) === 0xfc00 || (first & 0xffc0) === 0xfe80;
    }
    return false;
}

function fingerprint(raw) {
    return `sha256:${crypto.createHash("sha256").update(raw).digest("hex")}`;
}

function normalizePin(value) {
    if (value == null || value === "") return "";
    const pin = String(value).trim().toLowerCase();
    if (!/^sha256:[0-9a-f]{64}$/.test(pin)) throw new StorageError("invalidSettings", { field: "pinnedFingerprint" });
    return pin;
}

/** The WebDAV root as given, with a final "/"; only http and https, never credentials in the address. */
function rootUrl(value) {
    let url;
    try { url = new URL(String(value ?? "").trim()); } catch { throw new StorageError("invalidSettings", { field: "url" }); }
    if (!["http:", "https:"].includes(url.protocol) || url.username || url.password || url.search || url.hash)
        throw new StorageError("invalidSettings", { field: "url" });
    if (!url.pathname.endsWith("/")) url.pathname += "/";
    return url;
}

function folderName(value) {
    const folder = String(value ?? "").trim() || "Suite";
    const control = [...folder].some((c) => c.charCodeAt(0) < 0x20);
    if (folder.length > 100 || control || /[\\/:*?"<>|]/.test(folder) || folder === "." || folder === "..")
        throw new StorageError("invalidSettings", { field: "folder" });
    return folder;
}

// ---------- WebDAV over Node's http client, on a TLS socket checked before anything is sent

function webdavClient({ username, password, pin }) {
    const auth = `Basic ${Buffer.from(`${username}:${password}`, "utf8").toString("base64")}`;
    let seenFingerprint = null;

    function connect(url) {
        return new Promise((resolve, reject) => {
            const port = Number(url.port) || (url.protocol === "https:" ? 443 : 80);
            const host = url.hostname.replace(/^\[|\]$/g, "");
            const timer = setTimeout(() => { socket.destroy(); reject(new StorageError("timeout")); }, CONNECT_TIMEOUT);
            const fail = (error) => { clearTimeout(timer); reject(error instanceof StorageError ? error : new StorageError(error?.code === "ETIMEDOUT" ? "timeout" : "unreachable")); };
            let socket;
            if (url.protocol !== "https:") {
                socket = net.connect({ host, port }, () => { clearTimeout(timer); resolve(socket); });
                socket.once("error", fail);
                return;
            }
            // The certificate is judged here, before the request (and its credentials) is written.
            socket = tls.connect({ host, port, servername: net.isIP(host) ? undefined : host, rejectUnauthorized: false }, () => {
                clearTimeout(timer);
                const certificate = socket.getPeerCertificate();
                if (!certificate?.raw) { socket.destroy(); return reject(new StorageError("untrustedCertificate")); }
                seenFingerprint = fingerprint(certificate.raw);
                if (pin) {
                    if (seenFingerprint === pin) return resolve(socket);
                    socket.destroy();
                    return reject(new StorageError("certificateChanged", { tlsFingerprint: seenFingerprint }));
                }
                const identity = tls.checkServerIdentity(host, certificate);
                if (socket.authorized && !identity) return resolve(socket);
                socket.destroy();
                reject(new StorageError("untrustedCertificate", { tlsFingerprint: seenFingerprint }));
            });
            socket.once("error", fail);
        });
    }

    async function request(method, url, { headers = {}, body } = {}) {
        const socket = await connect(url);
        return new Promise((resolve, reject) => {
            const req = http.request({
                method, host: url.hostname, port: url.port, path: url.pathname + url.search,
                createConnection: () => socket,
                headers: { Authorization: auth, "User-Agent": "LibrePM", Connection: "close", ...headers, ...(body != null ? { "Content-Length": Buffer.byteLength(body) } : {}) },
            }, (res) => {
                const chunks = [];
                let kept = 0;
                res.on("data", (chunk) => { if (kept < MAX_RESPONSE) { chunks.push(chunk); kept += chunk.length; } });
                // One connection per request: it is closed as soon as the answer is read.
                res.on("end", () => { clearTimeout(timer); socket.destroy(); resolve({ status: res.statusCode, headers: res.headers, body: Buffer.concat(chunks).toString("utf8") }); });
                res.on("error", () => { clearTimeout(timer); socket.destroy(); reject(new StorageError("unreachable")); });
            });
            const timer = setTimeout(() => { req.destroy(); socket.destroy(); reject(new StorageError("timeout")); }, REQUEST_TIMEOUT);
            req.on("error", (error) => { clearTimeout(timer); socket.destroy(); reject(error instanceof StorageError ? error : new StorageError("unreachable")); });
            if (body != null) req.write(body);
            req.end();
        });
    }

    /** Redirects are not followed: credentials never travel to another address. */
    function judge(response, accepted) {
        if (accepted.includes(response.status)) return response;
        if (response.status === 401) throw new StorageError("unauthorized");
        if (response.status === 403) throw new StorageError("forbidden");
        if (response.status === 507) throw new StorageError("quotaExceeded");
        throw new StorageError("notWebdav", { status: response.status });
    }

    const PROPFIND = '<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/><d:getcontentlength/></d:prop></d:propfind>';

    async function propfind(url, depth) {
        return request("PROPFIND", url, { headers: { Depth: String(depth), "Content-Type": "application/xml; charset=utf-8" }, body: PROPFIND });
    }

    async function exists(url) {
        const response = await propfind(url, 0);
        if (response.status === 404) return false;
        judge(response, [207]);
        return true;
    }

    async function ensureCollection(url) {
        if (await exists(url)) return;
        judge(await request("MKCOL", url), [201, 405]);
    }

    /** The names of the members of a collection, from the hrefs of a Depth 1 listing. */
    async function members(url) {
        const response = judge(await propfind(url, 1), [207]);
        const names = [];
        for (const match of response.body.matchAll(/<(?:[A-Za-z0-9]+:)?href>([^<]+)<\/(?:[A-Za-z0-9]+:)?href>/g)) {
            const href = decodeURIComponent(match[1].trim().replace(/^https?:\/\/[^/]+/, ""));
            const name = href.replace(/\/$/, "").split("/").pop();
            if (href.replace(/\/$/, "") !== decodeURIComponent(url.pathname).replace(/\/$/, "") && name) names.push(name);
        }
        return names;
    }

    async function size(url) {
        const response = judge(await propfind(url, 0), [207]);
        const value = /<(?:[A-Za-z0-9]+:)?getcontentlength>\s*(\d+)\s*</.exec(response.body)?.[1];
        return value == null ? null : Number(value);
    }

    return { request, judge, exists, ensureCollection, members, size, fingerprint: () => seenFingerprint };
}

function child(url, ...segments) {
    const next = new URL(url.href);
    next.pathname = `${url.pathname}${segments.map((s) => encodeURIComponent(s)).join("/")}/`;
    return next;
}

function file(url, name) {
    const next = new URL(url.href);
    next.pathname = url.pathname + encodeURIComponent(name);
    return next;
}

async function nextcloudSuggestion(client, root, username) {
    if (root.pathname.includes("/remote.php/")) return { nextcloud: false, suggestedUrl: null };
    try {
        const response = await client.request("GET", new URL("/status.php", root.origin));
        const status = response.status === 200 ? JSON.parse(response.body) : null;
        if (status && typeof status.installed === "boolean" && /nextcloud/i.test(String(status.productname ?? "Nextcloud")) && status.version) {
            return { nextcloud: true, suggestedUrl: `${root.origin}/remote.php/dav/files/${encodeURIComponent(username)}/` };
        }
    } catch { /* not a Nextcloud: nothing to propose */ }
    return { nextcloud: false, suggestedUrl: null };
}

async function webdavTest(settings, password) {
    const root = rootUrl(settings.url);
    const insecure = root.protocol === "http:";
    if (insecure && !privateHost(root.hostname)) throw new StorageError("insecureHttp");
    const client = webdavClient({ username: settings.username, password, pin: settings.pinnedFingerprint });
    try {
        client.judge(await client.request("PROPFIND", root, { headers: { Depth: "0" } }), [207]);
    } catch (error) {
        if (error.code === "notWebdav") Object.assign(error, await nextcloudSuggestion(client, root, settings.username));
        throw error;
    }
    const base = child(root, settings.folder);
    await client.ensureCollection(base);
    const app = child(base, APP_FOLDER);
    await client.ensureCollection(app);
    const probe = file(app, `.librepm-probe-${crypto.randomBytes(6).toString("hex")}`);
    client.judge(await client.request("PUT", probe, { body: "probe" }), [200, 201, 204]);
    client.judge(await client.request("DELETE", probe), [200, 204, 404]);
    const hint = await nextcloudSuggestion(client, root, settings.username);
    return { reachable: true, writable: true, tlsFingerprint: client.fingerprint(), insecureHttp: insecure, ...hint };
}

async function webdavCopy(settings, password, document, data, date) {
    const root = rootUrl(settings.url);
    if (root.protocol === "http:" && !privateHost(root.hostname)) throw new StorageError("insecureHttp");
    const client = webdavClient({ username: settings.username, password, pin: settings.pinnedFingerprint });
    const base = child(root, settings.folder);
    await client.ensureCollection(base);
    const app = child(base, APP_FOLDER);
    await client.ensureCollection(app);
    const prefix = `${document.projectId}_`;
    const projectFolder = (await client.members(app)).find((name) => name.startsWith(prefix)) ?? `${prefix}${slug(document.projectName, "project")}`;
    let target = child(app, projectFolder);
    await client.ensureCollection(target);
    target = child(target, "documents");
    await client.ensureCollection(target);
    target = child(target, String(date.getUTCFullYear()));
    await client.ensureCollection(target);

    const hex = crypto.createHash("sha256").update(data).digest("hex");
    const name = documentName(document, date);
    const temp = file(target, `${name}.uploading`);
    client.judge(await client.request("PUT", temp, { headers: { "OC-Checksum": `SHA256:${hex}`, "Content-Type": "application/octet-stream" }, body: data }), [200, 201, 204]);
    let finalName = null;
    try {
        for (let n = 1; n <= MAX_SUFFIX && !finalName; n++) {
            const candidate = withSuffix(name, n);
            const moved = await client.request("MOVE", temp, { headers: { Destination: file(target, candidate).href, Overwrite: "F" } });
            if (moved.status === 412) continue;
            client.judge(moved, [201, 204]);
            finalName = candidate;
        }
        if (!finalName) throw new StorageError("verifyFailed");
    } catch (error) {
        // Only the temporary copy of this very upload is removed, never anything else.
        await client.request("DELETE", temp).catch(() => {});
        throw error;
    }
    const finalUrl = file(target, finalName);
    if (await client.size(finalUrl) !== data.length) throw new StorageError("verifyFailed");
    client.judge(await client.request("PUT", file(target, `${finalName}.sha256`), { headers: { "Content-Type": "text/plain; charset=utf-8", "If-None-Match": "*" }, body: sidecar(hex, finalName) }), [200, 201, 204]);
    return { remotePath: decodeURIComponent(finalUrl.pathname.slice(root.pathname.length)) };
}

// ---------- Synced folder: plain files on a local disk that a cloud client sends on

function folderError(error) {
    if (error instanceof StorageError) return error;
    if (["ENOENT", "ENOTDIR"].includes(error?.code)) return new StorageError("unreachable");
    if (["EACCES", "EPERM", "EROFS"].includes(error?.code)) return new StorageError("forbidden");
    if (["ENOSPC", "EDQUOT"].includes(error?.code)) return new StorageError("quotaExceeded");
    return new StorageError("unreachable");
}

function syncedRoot(settings) {
    const root = String(settings.path ?? "").trim();
    if (!root || !path.isAbsolute(root)) throw new StorageError("invalidSettings", { field: "path" });
    if (!fs.statSync(root).isDirectory()) throw new StorageError("unreachable");
    return root;
}

/** Gives a file its final name only if no file has it yet: a hard link fails on an existing name; where links are not possible, a checked rename. */
function placeWithoutOverwrite(temp, target) {
    try {
        fs.linkSync(temp, target);
        fs.unlinkSync(temp);
        return true;
    } catch (error) {
        if (error.code === "EEXIST") return false;
        if (!["EPERM", "ENOTSUP", "EXDEV", "ENOSYS", "EOPNOTSUPP", "EINVAL"].includes(error.code)) throw error;
    }
    if (fs.existsSync(target)) return false;
    fs.renameSync(temp, target);
    return true;
}

function folderTest(settings) {
    try {
        const app = path.join(syncedRoot(settings), settings.folder, APP_FOLDER);
        fs.mkdirSync(app, { recursive: true });
        const probe = path.join(app, `.librepm-probe-${crypto.randomBytes(6).toString("hex")}`);
        fs.writeFileSync(probe, "probe", { flag: "wx" });
        fs.unlinkSync(probe);
        return { reachable: true, writable: true };
    } catch (error) { throw folderError(error); }
}

function folderCopy(settings, document, data, date) {
    try {
        const app = path.join(syncedRoot(settings), settings.folder, APP_FOLDER);
        fs.mkdirSync(app, { recursive: true });
        const prefix = `${document.projectId}_`;
        const projectFolder = fs.readdirSync(app, { withFileTypes: true }).find((e) => e.isDirectory() && e.name.startsWith(prefix))?.name
            ?? `${prefix}${slug(document.projectName, "project")}`;
        const target = path.join(app, projectFolder, "documents", String(date.getUTCFullYear()));
        fs.mkdirSync(target, { recursive: true });
        const hex = crypto.createHash("sha256").update(data).digest("hex");
        const name = documentName(document, date);
        const temp = path.join(target, `${name}.uploading`);
        fs.writeFileSync(temp, data, { flag: "wx" });
        let finalName = null;
        try {
            for (let n = 1; n <= MAX_SUFFIX && !finalName; n++) {
                if (placeWithoutOverwrite(temp, path.join(target, withSuffix(name, n)))) finalName = withSuffix(name, n);
            }
        } finally {
            if (!finalName) fs.rmSync(temp, { force: true });
        }
        if (!finalName) throw new StorageError("verifyFailed");
        if (fs.statSync(path.join(target, finalName)).size !== data.length) throw new StorageError("verifyFailed");
        fs.writeFileSync(path.join(target, `${finalName}.sha256`), sidecar(hex, finalName), { flag: "wx" });
        return { remotePath: path.relative(path.join(syncedRoot(settings)), path.join(target, finalName)).split(path.sep).join("/") };
    } catch (error) { throw folderError(error); }
}

/** Synced folders of the usual cloud clients that exist on this computer. */
function suggestedFolders({ platform = process.platform, home = os.homedir(), env = process.env, exists = (p) => { try { return fs.statSync(p).isDirectory(); } catch { return false; } }, list = (p) => { try { return fs.readdirSync(p); } catch { return []; } } } = {}) {
    const found = [];
    const add = (p) => { if (p && exists(p) && !found.includes(p)) found.push(p); };
    if (platform === "linux") {
        for (const name of ["Dropbox", "OneDrive", "pCloudDrive", "MEGA", "Nextcloud", "Google Drive"]) add(path.posix.join(home, name));
    } else if (platform === "darwin") {
        const cloud = path.posix.join(home, "Library", "CloudStorage");
        for (const name of list(cloud)) {
            const entry = path.posix.join(cloud, name);
            if (name.startsWith("GoogleDrive-")) add(exists(path.posix.join(entry, "My Drive")) ? path.posix.join(entry, "My Drive") : entry);
            else add(entry);
        }
        add(path.posix.join(home, "Library", "Mobile Documents", "com~apple~CloudDocs"));
        add(path.posix.join(home, "Dropbox"));
    } else if (platform === "win32") {
        const profile = env.USERPROFILE || home;
        add(env.OneDrive);
        add(env.OneDriveCommercial);
        for (const name of list(profile)) if (/^OneDrive/i.test(name)) add(path.win32.join(profile, name));
        for (const name of ["Dropbox", "iCloudDrive", "Google Drive"]) add(path.win32.join(profile, name));
        for (const letter of "DEFGHIJKLMNOPQRSTUVWXYZ") {
            for (const drive of ["My Drive", "Il mio Drive"]) add(`${letter}:\\${drive}`);
        }
    }
    return found;
}

// ---------- Settings of the installation

function createRemoteStorage({ directory, storage, platform = process.platform, now = () => new Date() }) {
    const file = path.join(directory, SETTINGS_FILE);

    function canKeepSecrets() {
        try {
            if (!storage?.isEncryptionAvailable()) return false;
            return platform !== "linux" || !["basic_text", "unknown"].includes(storage.getSelectedStorageBackend());
        } catch { return false; }
    }

    function load() {
        try { return JSON.parse(fs.readFileSync(file, "utf8")); } catch { return {}; }
    }

    function store(record) {
        fs.mkdirSync(directory, { recursive: true });
        const temp = `${file}.tmp`;
        fs.writeFileSync(temp, JSON.stringify(record, null, 2), { mode: 0o600 });
        fs.renameSync(temp, file);
    }

    function password(record) {
        if (!record.passwordEncrypted) return "";
        try { return storage.decryptString(Buffer.from(record.passwordEncrypted, "base64")); } catch { return ""; }
    }

    /** What the interface may see: never the password, only whether one is kept. */
    function read() {
        const r = load();
        return {
            enabled: r.enabled === true, provider: r.provider === "folder" ? "folder" : "webdav",
            url: r.url ?? "", username: r.username ?? "", hasPassword: Boolean(r.passwordEncrypted),
            folder: r.folder ?? "Suite", pinnedFingerprint: r.pinnedFingerprint ?? "", path: r.path ?? "",
            options: { copyDocuments: r.options?.copyDocuments === true },
            status: { lastSuccessAt: r.status?.lastSuccessAt ?? null, lastError: r.status?.lastError ?? null },
            secureStorage: canKeepSecrets(), presets: PRESETS,
        };
    }

    /** A settings record from the form; an empty password keeps the saved one only for the same address and user. */
    function candidate(input = {}) {
        const current = load();
        const provider = input.provider === "folder" ? "folder" : "webdav";
        const next = { enabled: input.enabled === true, provider, folder: folderName(input.folder),
            options: { copyDocuments: input.options?.copyDocuments === true }, status: current.status ?? {} };
        if (provider === "folder") {
            const chosen = String(input.path ?? "").trim();
            if (!chosen || !path.isAbsolute(chosen)) throw new StorageError("invalidSettings", { field: "path" });
            return { record: { ...next, path: chosen, url: "", username: "", pinnedFingerprint: "", passwordEncrypted: null }, secret: "" };
        }
        const url = rootUrl(input.url).href;
        const username = String(input.username ?? "").trim();
        if (!username || username.length > 200) throw new StorageError("invalidSettings", { field: "username" });
        const same = current.url === url && current.username === username;
        let secret = typeof input.password === "string" ? input.password : "";
        if (!secret && same) secret = password(current);
        if (!secret) throw new StorageError("invalidSettings", { field: "password" });
        return { record: { ...next, url, username, path: "", pinnedFingerprint: normalizePin(input.pinnedFingerprint),
            passwordEncrypted: same && !input.password ? current.passwordEncrypted ?? null : null }, secret };
    }

    function save(input) {
        const { record, secret } = candidate(input);
        if (record.provider === "webdav" && !record.passwordEncrypted) {
            if (!canKeepSecrets()) throw new StorageError("keyringUnavailable");
            record.passwordEncrypted = storage.encryptString(secret).toString("base64");
        }
        store(record);
        return read();
    }

    async function test(input) {
        const { record, secret } = candidate(input);
        return record.provider === "folder" ? folderTest(record) : webdavTest(record, secret);
    }

    function remember(status) {
        const record = load();
        record.status = { ...record.status, ...status };
        store(record);
    }

    /** Copies one document; the outcome is kept as the last success or the last error code. */
    async function copy(document, data) {
        const record = load();
        if (record.enabled !== true) throw new StorageError("disabled");
        const date = now();
        try {
            const result = record.provider === "folder"
                ? folderCopy({ ...record, folder: folderName(record.folder) }, document, data, date)
                : await webdavCopy({ ...record, folder: folderName(record.folder), pinnedFingerprint: record.pinnedFingerprint || "" }, password(record), document, data, date);
            remember({ lastSuccessAt: date.toISOString(), lastError: null });
            return result;
        } catch (error) {
            const failure = error instanceof StorageError ? error : new StorageError("unreachable");
            remember({ lastError: failure.code, lastErrorAt: date.toISOString() });
            throw failure;
        }
    }

    return { read, save, test, copy };
}

// ---------- The channels of the renderer

const MAX_COPY_BYTES = 512 * 1024 * 1024;

/**
 * The renderer's channels: settings (never the password), connection test, folder choice and the copy of one
 * document. The settings and the password stay here; only the trusted main frame may call.
 */
function registerRemoteStorage({ ipcMain, dialog, safeStorage, directory, window, trusted }) {
    let remote = null;
    const storage = () => (remote ??= createRemoteStorage({ directory: directory(), storage: safeStorage }));
    const invalid = () => new StorageError("invalidSettings");
    const actions = {
        "remote-storage:read": () => storage().read(),
        "remote-storage:save": (input) => storage().save(input),
        "remote-storage:test": (input) => storage().test(input),
        "remote-storage:suggested-folders": () => suggestedFolders(),
        "remote-storage:choose-folder": async () => {
            const result = await dialog.showOpenDialog(window(), { properties: ["openDirectory", "createDirectory"] });
            return result.canceled ? null : result.filePaths[0] ?? null;
        },
        "remote-storage:copy": async (input) => {
            const bytes = input?.data instanceof Uint8Array ? input.data : null;
            if (!bytes || bytes.length > MAX_COPY_BYTES) throw invalid();
            const document = {};
            for (const key of ["projectId", "projectName", "docType", "title", "fileName"]) document[key] = String(input?.[key] ?? "").slice(0, 500);
            if (!/^[A-Za-z0-9-]{1,64}$/.test(document.projectId)) throw invalid();
            return storage().copy(document, Buffer.from(bytes.buffer, bytes.byteOffset, bytes.byteLength));
        },
    };
    for (const [channel, action] of Object.entries(actions)) {
        ipcMain.handle(channel, async (event, input) => {
            if (!trusted(event)) throw new Error("Remote storage is restricted to the application main frame");
            try { return { ok: true, result: await action(input) }; } catch (error) {
                const known = error instanceof StorageError;
                return { ok: false, code: known ? error.code : "unreachable", field: error.field, tlsFingerprint: error.tlsFingerprint,
                    nextcloud: error.nextcloud, suggestedUrl: error.suggestedUrl };
            }
        });
    }
}

module.exports = { registerRemoteStorage, createRemoteStorage, suggestedFolders, fingerprint, PRESETS };

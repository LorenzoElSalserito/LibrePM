import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import http from "node:http";
import https from "node:https";
import os from "node:os";
import path from "node:path";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const { createRemoteStorage, suggestedFolders, fingerprint, PRESETS } = require("../electron/remote-storage.cjs");

// A throwaway self-signed certificate for localhost and 127.0.0.1, made only for these tests.
const here = path.dirname(require("node:url").fileURLToPath(import.meta.url));
const key = fs.readFileSync(path.join(here, "fixtures", "webdav-test.key"));
const cert = fs.readFileSync(path.join(here, "fixtures", "webdav-test.crt"));
const certFingerprint = fingerprint(Buffer.from(cert.toString().replace(/-----[^-]+-----|\s/g, ""), "base64"));

const secure = { isEncryptionAvailable: () => true, getSelectedStorageBackend: () => "gnome_libsecret",
    encryptString: (text) => Buffer.from(`sealed:${Buffer.from(text).toString("hex")}`),
    decryptString: (buffer) => Buffer.from(buffer.toString().replace(/^sealed:/, ""), "hex").toString() };

/** A small WebDAV server in memory: enough of RFC 4918 for the contract, with Basic authentication. */
function fakeDav({ tlsServer = false, user = "anna", password = "app-pass", quota = Infinity, redirect = false } = {}) {
    const entries = new Map([["/dav/", { dir: true }]]);
    const log = [];
    const handler = (req, res) => {
        const chunks = [];
        req.on("data", (c) => chunks.push(c));
        req.on("end", () => {
            const body = Buffer.concat(chunks);
            const target = decodeURIComponent(new URL(req.url, "http://x").pathname);
            log.push({ method: req.method, path: target, headers: req.headers });
            if (target === "/status.php") return res.writeHead(404).end();
            if (redirect) return res.writeHead(301, { Location: "https://elsewhere.example/dav/" }).end();
            if (req.headers.authorization !== `Basic ${Buffer.from(`${user}:${password}`).toString("base64")}`) return res.writeHead(401).end();
            const parent = target.replace(/[^/]+\/?$/, "");
            if (req.method === "PROPFIND") {
                const entry = entries.get(target);
                if (!entry) return res.writeHead(404).end();
                const rows = [[target, entry]];
                if (req.headers.depth === "1") for (const [p, e] of entries) if (p !== target && p.startsWith(target) && !p.slice(target.length).replace(/\/$/, "").includes("/")) rows.push([p, e]);
                const xml = rows.map(([p, e]) => `<d:response><d:href>${encodeURI(p)}</d:href><d:propstat><d:prop>${e.dir ? "<d:resourcetype><d:collection/></d:resourcetype>" : `<d:getcontentlength>${e.data.length}</d:getcontentlength>`}</d:prop></d:propstat></d:response>`).join("");
                return res.writeHead(207, { "Content-Type": "application/xml" }).end(`<?xml version="1.0"?><d:multistatus xmlns:d="DAV:">${xml}</d:multistatus>`);
            }
            if (!entries.get(parent)?.dir) return res.writeHead(409).end();
            if (req.method === "MKCOL") {
                if (entries.has(target)) return res.writeHead(405).end();
                entries.set(target, { dir: true });
                return res.writeHead(201).end();
            }
            if (req.method === "PUT") {
                const used = [...entries.values()].reduce((sum, e) => sum + (e.data?.length ?? 0), 0);
                if (used + body.length > quota) return res.writeHead(507).end();
                if (req.headers["if-none-match"] === "*" && entries.has(target)) return res.writeHead(412).end();
                entries.set(target, { data: body, checksum: req.headers["oc-checksum"] });
                return res.writeHead(201).end();
            }
            if (req.method === "MOVE") {
                const destination = decodeURIComponent(new URL(req.headers.destination).pathname);
                if (entries.has(destination) && req.headers.overwrite === "F") return res.writeHead(412).end();
                entries.set(destination, entries.get(target));
                entries.delete(target);
                return res.writeHead(201).end();
            }
            if (req.method === "DELETE") {
                entries.delete(target);
                return res.writeHead(204).end();
            }
            res.writeHead(405).end();
        });
    };
    const server = tlsServer ? https.createServer({ key, cert }, handler) : http.createServer(handler);
    return new Promise((resolve) => server.listen(0, "127.0.0.1", () => {
        const scheme = tlsServer ? "https" : "http";
        resolve({ entries, log, url: `${scheme}://127.0.0.1:${server.address().port}/dav/`, close: () => new Promise((r) => server.close(r)) });
    }));
}

function home() {
    return fs.mkdtempSync(path.join(os.tmpdir(), "librepm-remote-"));
}

const document = { projectId: "p-1", projectName: "Festival d'estate", docType: "PLAN", title: "Piano di comunicazione", fileName: "piano.PDF" };
const at = new Date(Date.UTC(2027, 4, 31, 8, 9, 10));

test("a WebDAV copy lands in the app folder of the project, never overwrites and carries its checksum", async () => {
    const dav = await fakeDav();
    try {
        const remote = createRemoteStorage({ directory: home(), storage: secure, platform: "linux", now: () => at });
        const settings = { enabled: true, provider: "webdav", url: dav.url, username: "anna", password: "app-pass", options: { copyDocuments: true } };
        const probe = await remote.test(settings);
        assert.deepEqual({ reachable: probe.reachable, writable: probe.writable, insecureHttp: probe.insecureHttp }, { reachable: true, writable: true, insecureHttp: true });
        assert.ok(dav.entries.has("/dav/Suite/LibrePM/"));
        assert.ok(![...dav.entries.keys()].some((p) => p.includes("probe")), "the probe file is removed");

        remote.save(settings);
        const data = Buffer.from("contenuto del piano");
        const first = await remote.copy(document, data);
        assert.equal(first.remotePath, "Suite/LibrePM/p-1_festival-d-estate/documents/2027/plan_piano-di-comunicazione_20270531_080910.pdf");
        const stored = dav.entries.get(`/dav/${first.remotePath}`);
        assert.equal(stored.data.toString(), "contenuto del piano");
        const hex = crypto.createHash("sha256").update(data).digest("hex");
        assert.equal(stored.checksum, `SHA256:${hex}`);
        assert.equal(dav.entries.get(`/dav/${first.remotePath}.sha256`).data.toString(), `${hex}  plan_piano-di-comunicazione_20270531_080910.pdf\n`);
        assert.ok(![...dav.entries.keys()].some((p) => p.endsWith(".uploading")));

        const second = await remote.copy({ ...document, projectName: "Nuovo nome" }, Buffer.from("altro"));
        assert.equal(second.remotePath, "Suite/LibrePM/p-1_festival-d-estate/documents/2027/plan_piano-di-comunicazione_20270531_080910_2.pdf",
            "the project folder is found by its id, and the existing name is kept");
        assert.equal(dav.entries.get(`/dav/${first.remotePath}`).data.toString(), "contenuto del piano");
        assert.equal(remote.read().status.lastSuccessAt, at.toISOString());
        assert.ok(dav.log.filter((r) => r.method === "MOVE").every((r) => r.headers.overwrite === "F"));
        assert.ok(dav.log.filter((r) => r.method === "PUT" && r.path.endsWith(".sha256")).every((r) => r.headers["if-none-match"] === "*"),
            "the checksum file never replaces one already there");
    } finally { await dav.close(); }
});

test("WebDAV refusals come back as the contract's codes", async () => {
    const dav = await fakeDav({ quota: 10 });
    const remote = createRemoteStorage({ directory: home(), storage: secure, platform: "linux", now: () => at });
    try {
        await assert.rejects(remote.test({ provider: "webdav", url: dav.url, username: "anna", password: "wrong" }), { code: "unauthorized" });
        remote.save({ enabled: true, provider: "webdav", url: dav.url, username: "anna", password: "app-pass" });
        await assert.rejects(remote.copy(document, Buffer.alloc(64)), { code: "quotaExceeded" });
        assert.equal(remote.read().status.lastError, "quotaExceeded");
        await assert.rejects(remote.test({ provider: "webdav", url: "http://dav.example.org/", username: "anna", password: "x" }), { code: "insecureHttp" });
        await assert.rejects(remote.test({ provider: "webdav", url: "http://127.0.0.1:1/", username: "anna", password: "x" }), { code: "unreachable" });
    } finally { await dav.close(); }

    const moved = await fakeDav({ redirect: true });
    try {
        await assert.rejects(remote.test({ provider: "webdav", url: moved.url, username: "anna", password: "app-pass" }), { code: "notWebdav" });
        assert.equal(moved.log.length >= 1 && moved.log.every((r) => r.path.startsWith("/dav/") || r.path === "/status.php"), true, "the redirect is not followed");
    } finally { await moved.close(); }
});

test("an untrusted certificate is refused before any credential is sent, and is accepted only once pinned", async () => {
    const dav = await fakeDav({ tlsServer: true });
    const remote = createRemoteStorage({ directory: home(), storage: secure, platform: "linux", now: () => at });
    try {
        const settings = { provider: "webdav", url: dav.url, username: "anna", password: "app-pass" };
        await assert.rejects(remote.test(settings), (error) => error.code === "untrustedCertificate" && error.tlsFingerprint === certFingerprint);
        assert.equal(dav.log.length, 0, "nothing reached the server");
        const pinned = await remote.test({ ...settings, pinnedFingerprint: certFingerprint.toUpperCase().replace("SHA256", "sha256") });
        assert.equal(pinned.tlsFingerprint, certFingerprint);
        assert.equal(pinned.insecureHttp, false);
        await assert.rejects(remote.test({ ...settings, pinnedFingerprint: `sha256:${"0".repeat(64)}` }), { code: "certificateChanged" });
        assert.throws(() => remote.save({ ...settings, pinnedFingerprint: "sha1:abc" }), { code: "invalidSettings" });
    } finally { await dav.close(); }
});

test("the password stays sealed in the settings and is never read back", () => {
    const directory = home();
    const remote = createRemoteStorage({ directory, storage: secure, platform: "linux" });
    const view = remote.save({ enabled: true, provider: "webdav", url: "https://cloud.example.org/remote.php/dav/files/anna", username: "anna", password: "segreta" });
    assert.equal(view.hasPassword, true);
    assert.equal(view.url, "https://cloud.example.org/remote.php/dav/files/anna/");
    assert.ok(!JSON.stringify(view).includes("segreta"));
    const file = fs.readFileSync(path.join(directory, "remote-storage.json"), "utf8");
    assert.ok(!file.includes("segreta"), "never in clear on disk");
    assert.ok(!file.includes("passwordEncrypted\": null"));

    remote.save({ enabled: true, provider: "webdav", url: "https://cloud.example.org/remote.php/dav/files/anna/", username: "anna", password: "" });
    assert.equal(remote.read().hasPassword, true, "an empty field keeps the saved password for the same address and user");
    assert.throws(() => remote.save({ provider: "webdav", url: "https://altro.example.org/", username: "anna", password: "" }), { code: "invalidSettings", field: "password" });
    assert.throws(() => remote.save({ provider: "webdav", url: "https://anna:pw@cloud.example.org/", username: "anna", password: "x" }), { code: "invalidSettings", field: "url" });
    assert.throws(() => remote.save({ provider: "webdav", url: "ftp://cloud.example.org/", username: "anna", password: "x" }), { code: "invalidSettings", field: "url" });

    const plain = createRemoteStorage({ directory: home(), storage: { ...secure, getSelectedStorageBackend: () => "basic_text" }, platform: "linux" });
    assert.throws(() => plain.save({ provider: "webdav", url: "https://cloud.example.org/", username: "anna", password: "x" }), { code: "keyringUnavailable" });
    assert.equal(plain.read().secureStorage, false);

    const folder = remote.save({ enabled: true, provider: "folder", path: directory, folder: "Archivio" });
    assert.equal(folder.hasPassword, false, "a synced folder needs no credentials");
    assert.equal(folder.url, "");
    assert.throws(() => remote.save({ provider: "folder", path: "relativa" }), { code: "invalidSettings", field: "path" });
    assert.throws(() => remote.save({ provider: "folder", path: directory, folder: "../fuori" }), { code: "invalidSettings", field: "folder" });
});

test("a synced cloud folder gets the same layout, names and checks as WebDAV", async () => {
    const cloud = home();
    const remote = createRemoteStorage({ directory: home(), storage: secure, platform: "linux", now: () => at });
    const settings = { enabled: true, provider: "folder", path: cloud, options: { copyDocuments: true } };
    assert.deepEqual(await remote.test(settings), { reachable: true, writable: true });
    assert.deepEqual(fs.readdirSync(path.join(cloud, "Suite", "LibrePM")), [], "the probe file is removed");
    remote.save(settings);
    const first = await remote.copy(document, Buffer.from("uno"));
    const second = await remote.copy(document, Buffer.from("due"));
    assert.equal(first.remotePath, "Suite/LibrePM/p-1_festival-d-estate/documents/2027/plan_piano-di-comunicazione_20270531_080910.pdf");
    assert.equal(second.remotePath, "Suite/LibrePM/p-1_festival-d-estate/documents/2027/plan_piano-di-comunicazione_20270531_080910_2.pdf");
    assert.equal(fs.readFileSync(path.join(cloud, first.remotePath), "utf8"), "uno");
    const hex = crypto.createHash("sha256").update("due").digest("hex");
    assert.equal(fs.readFileSync(path.join(cloud, `${second.remotePath}.sha256`), "utf8"), `${hex}  plan_piano-di-comunicazione_20270531_080910_2.pdf\n`);
    assert.ok(!fs.readdirSync(path.dirname(path.join(cloud, first.remotePath))).some((n) => n.endsWith(".uploading")));

    remote.save({ ...settings, path: path.join(cloud, "manca") });
    await assert.rejects(remote.copy(document, Buffer.from("tre")), { code: "unreachable" });
    await assert.rejects(remote.test({ ...settings, path: path.join(cloud, "manca") }), { code: "unreachable" });
    remote.save({ ...settings, enabled: false });
    await assert.rejects(remote.copy(document, Buffer.from("quattro")), { code: "disabled" });
});

test("synced folders are suggested only when they exist, for each system", () => {
    const present = new Set(["/home/anna/Dropbox", "/Users/anna/Library/CloudStorage/GoogleDrive-anna@example.org/My Drive",
        "/Users/anna/Library/CloudStorage/OneDrive-Personal", "/Users/anna/Library/CloudStorage/GoogleDrive-anna@example.org",
        "C:\\Users\\anna\\OneDrive - Ente", "G:\\Il mio Drive", "C:\\Users\\anna\\iCloudDrive"]);
    const exists = (p) => present.has(p);
    assert.deepEqual(suggestedFolders({ platform: "linux", home: "/home/anna", exists }), ["/home/anna/Dropbox"]);
    assert.deepEqual(suggestedFolders({ platform: "darwin", home: "/Users/anna", exists,
        list: (p) => p.endsWith("CloudStorage") ? ["GoogleDrive-anna@example.org", "OneDrive-Personal"] : [] }),
    ["/Users/anna/Library/CloudStorage/GoogleDrive-anna@example.org/My Drive", "/Users/anna/Library/CloudStorage/OneDrive-Personal"]);
    assert.deepEqual(suggestedFolders({ platform: "win32", home: "C:\\Users\\anna", env: { USERPROFILE: "C:\\Users\\anna" }, exists,
        list: () => ["OneDrive - Ente", "Documents"] }), ["C:\\Users\\anna\\OneDrive - Ente", "C:\\Users\\anna\\iCloudDrive", "G:\\Il mio Drive"]);
});

test("the WebDAV presets are the suite's list, with stable ids", () => {
    assert.deepEqual(PRESETS.map((p) => p.id),
        ["nextcloud", "owncloud", "pcloud", "pcloud-us", "koofr", "kdrive", "yandex", "magentacloud", "storagebox", "nas", "custom"]);
    assert.equal(PRESETS.find((p) => p.id === "custom").label, null, "only the custom entry is named by the interface");
});

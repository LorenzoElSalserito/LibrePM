import test from "node:test";
import assert from "node:assert/strict";
import { mkdtempSync, readFileSync, rmSync, statSync, writeFileSync } from "node:fs";
import { createRequire } from "node:module";
import { tmpdir } from "node:os";
import path from "node:path";
import { codeError, linkLabel, proposesDone, sortLinks, webhookUrl } from "../src/utils/code.js";

const require = createRequire(import.meta.url);
const { installationSecretKey, SECRET_KEY_FILE } = require("../electron/secret-key.cjs");

const italian = JSON.parse(readFileSync(new URL("../src/locales/it/translation.json", import.meta.url), "utf8"));
// A stand-in for i18next: the Italian text with its placeholders filled, the default value, or the key.
const t = (key, values = {}) => String(italian[key] ?? values.defaultValue ?? key).replace(/{{\s*(\w+)\s*}}/g, (_, name) => values[name] ?? "");

test("links read as the person knows them, merge requests first and newest first", () => {
    assert.equal(linkLabel(t, { kind: "PULL_REQUEST", ref: "12" }), "PR n. 12");
    assert.equal(linkLabel(t, { kind: "MERGE_REQUEST", ref: "7" }), "MR !7");
    assert.equal(linkLabel(t, { kind: "COMMIT", ref: "a1b2c3d4e5f6" }), "a1b2c3d");
    assert.equal(linkLabel(t, { kind: "BRANCH", ref: "lp-3-sala" }), "lp-3-sala");
    const sorted = sortLinks([
        { kind: "COMMIT", ref: "c1", occurredAt: "2026-12-16T10:00:00Z" },
        { kind: "BRANCH", ref: "b", occurredAt: "2026-12-01T10:00:00Z" },
        { kind: "MERGE_REQUEST", ref: "1", occurredAt: "2026-12-02T10:00:00Z" },
        { kind: "PULL_REQUEST", ref: "2", occurredAt: "2026-12-03T10:00:00Z" },
        { kind: "COMMIT", ref: "c2", occurredAt: "2026-12-17T10:00:00Z" },
    ]).map((link) => link.ref);
    assert.deepEqual(sorted, ["2", "1", "b", "c2", "c1"]);
    assert.deepEqual(sortLinks(null), []);
});

test("only a merged pull or merge request proposes to close the task", () => {
    assert.equal(proposesDone([{ kind: "PULL_REQUEST", state: "OPEN" }, { kind: "COMMIT", state: "MERGED" }]), false);
    assert.equal(proposesDone([{ kind: "MERGE_REQUEST", state: "MERGED" }]), true);
    assert.equal(proposesDone(undefined), false);
});

test("server refusals and webhook addresses read right", () => {
    assert.equal(codeError(t, new Error("GIT_NOT_INSTALLED")), italian["code.error.GIT_NOT_INSTALLED"]);
    assert.equal(codeError(t, new Error("SOMETHING_NEW")), italian["code.error.generic"]);
    assert.equal(codeError(t, new Error("Request failed: 500")), italian["code.error.generic"]);
    assert.equal(codeError(t, null), italian["code.error.generic"]);
    assert.equal(webhookUrl("https://pm.example.org/api", "/api/webhooks/github/1"), "https://pm.example.org/api/webhooks/github/1");
    assert.equal(webhookUrl("http://127.0.0.1:8080/api/", "/api/webhooks/gitlab/2"), "http://127.0.0.1:8080/api/webhooks/gitlab/2");
    assert.equal(webhookUrl("https://pm.example.org/api", null), "");
});

// A keychain stand-in: «encrypts» by prefixing, as safeStorage would with a real key.
const keychain = (backend = "gnome_libsecret", available = true) => ({
    isEncryptionAvailable: () => available,
    getSelectedStorageBackend: () => backend,
    encryptString: (text) => Buffer.from(`sealed:${text}`),
    decryptString: (buffer) => {
        const text = buffer.toString();
        if (!text.startsWith("sealed:")) throw new Error("cannot decrypt");
        return text.slice(7);
    },
});

test("the installation key is made once, kept encrypted and read back", () => {
    const directory = mkdtempSync(path.join(tmpdir(), "librepm-key-"));
    try {
        const key = installationSecretKey({ directory, storage: keychain(), platform: "linux" });
        assert.equal(Buffer.from(key, "base64").length, 32);
        const file = path.join(directory, SECRET_KEY_FILE);
        assert.equal(readFileSync(file, "utf8"), `sealed:${key}`, "only the encrypted form is on disk");
        if (process.platform !== "win32") assert.equal(statSync(file).mode & 0o777, 0o600);
        assert.equal(installationSecretKey({ directory, storage: keychain(), platform: "linux" }), key);

        // A keychain that cannot open the key gives none and leaves the file for a later start.
        const refusing = { ...keychain(), decryptString: () => { throw new Error("locked"); } };
        assert.equal(installationSecretKey({ directory, storage: refusing, platform: "linux" }), null);
        assert.equal(readFileSync(file, "utf8"), `sealed:${key}`);
        writeFileSync(file, "sealed:c2hvcnQ=");
        assert.equal(installationSecretKey({ directory, storage: keychain(), platform: "linux" }), null, "a wrong-sized key is no key");
    } finally {
        rmSync(directory, { recursive: true, force: true });
    }
});

test("without a real keychain there is no key and nothing is written", () => {
    const directory = mkdtempSync(path.join(tmpdir(), "librepm-key-"));
    try {
        assert.equal(installationSecretKey({ directory, storage: keychain("basic_text"), platform: "linux" }), null);
        assert.equal(installationSecretKey({ directory, storage: keychain("unknown"), platform: "linux" }), null);
        assert.equal(installationSecretKey({ directory, storage: keychain("gnome_libsecret", false), platform: "linux" }), null);
        assert.equal(installationSecretKey({ directory, storage: undefined, platform: "linux" }), null);
        assert.throws(() => statSync(path.join(directory, SECRET_KEY_FILE)));
        assert.ok(installationSecretKey({ directory, storage: keychain("basic_text"), platform: "darwin" }), "the backend name matters on Linux only");
    } finally {
        rmSync(directory, { recursive: true, force: true });
    }
});

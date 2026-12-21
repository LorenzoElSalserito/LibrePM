import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, readdirSync, statSync } from "node:fs";
import path from "node:path";

const src = path.resolve(import.meta.dirname, "../src");
const client = path.join(src, "api", "librepm.js");

function sources(dir) {
    return readdirSync(dir).flatMap((name) => {
        const file = path.join(dir, name);
        if (statSync(file).isDirectory()) return sources(file);
        return /\.(jsx?|mjs)$/.test(name) && file !== client ? [file] : [];
    });
}

test("every client function the renderer calls exists in the API client", () => {
    const defined = new Set([...readFileSync(client, "utf8").matchAll(/^\s{4}([a-zA-Z]\w*)\s*[:(]/gm)].map((m) => m[1]));
    const missing = [];
    for (const file of sources(src)) {
        const code = readFileSync(file, "utf8")
            .replace(/\/\*[\s\S]*?\*\//g, "")
            .replace(/(^|[^:])\/\/.*$/gm, "$1");
        for (const [, name] of code.matchAll(/(?<![\w./])librepm\.(?!js\b)([a-zA-Z]\w*)/g)) {
            if (!defined.has(name)) missing.push(`${path.relative(src, file)}: librepm.${name}`);
        }
    }
    assert.deepEqual([...new Set(missing)], []);
});

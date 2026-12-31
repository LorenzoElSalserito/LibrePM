import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const texts = readFileSync(new URL("../src/locales/fr/translation.json", import.meta.url), "utf8");

test("French punctuation never wraps to a line of its own", () => {
    const values = texts.split("\n").map((line) => line.replace(/^\s*"(?:[^"\\]|\\.)*": /, ""));
    assert.deepEqual(values.filter((value) => /\S [?!:;»%]|« /.test(value)), []);
});

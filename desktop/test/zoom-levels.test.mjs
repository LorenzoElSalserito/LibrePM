import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const list = (source) => JSON.parse(source.match(/ZOOM_LEVELS = (\[[^\]]+\])/)[1]);

test("renderer and main process accept the same closed list of zoom levels", () => {
    const renderer = list(read("../src/utils/zoom.js"));
    assert.deepEqual(renderer, [25, 50, 75, 100, 125, 150, 200]);
    assert.deepEqual(list(read("../electron/main.cjs")), renderer);
});

test("the main window can shrink to small screens and the frame scrolls below its floor", () => {
    const main = read("../electron/main.cjs");
    assert.match(main, /minWidth: 480,\s*minHeight: 360,/);
    const shell = read("../src/styles/shell.css");
    assert.match(shell, /html, body, #root \{ overflow: auto; \}/);
    assert.match(shell, /\.jl-root \{ min-width: 320px; min-height: 360px; \}/);
});

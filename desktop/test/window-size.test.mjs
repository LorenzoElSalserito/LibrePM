import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const { initialWindowSize } = require("../electron/window-size.cjs");

test("the main window opens at 1280x720, clamped to the work area of the primary screen", () => {
    assert.deepEqual(initialWindowSize({ width: 1920, height: 1040 }), { width: 1280, height: 720 });
    assert.deepEqual(initialWindowSize({ width: 1280, height: 680 }), { width: 1280, height: 680 });
    assert.deepEqual(initialWindowSize({ width: 1023.7, height: 600.9 }), { width: 1023, height: 600 });
    for (const area of [undefined, {}, { width: 0, height: -1 }, { width: NaN, height: Infinity }])
        assert.deepEqual(initialWindowSize(area), { width: 1280, height: 720 });
    const main = readFileSync(new URL("../electron/main.cjs", import.meta.url), "utf8");
    assert.match(main, /initialWindowSize\(screen\.getPrimaryDisplay\(\)\.workAreaSize\)/);
    assert.match(main, /center: true,/);
});

test("windows use a 256 px icon, small enough for the X11 window icon property", () => {
    const main = readFileSync(new URL("../electron/main.cjs", import.meta.url), "utf8");
    assert.equal(main.match(/icon: path\.join\(__dirname, "window-icon\.png"\)/g)?.length, 2);
    const png = readFileSync(new URL("../electron/window-icon.png", import.meta.url));
    assert.equal(png.readUInt32BE(16), 256);
    assert.equal(png.readUInt32BE(20), 256);
    assert.ok(statSync(new URL("../electron/window-icon.png", import.meta.url)).size < 200000);
});

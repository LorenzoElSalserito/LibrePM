import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

// Hardware acceleration must be off on every start, not only behind an environment variable.
test("Electron disables hardware acceleration unconditionally before the app is ready", () => {
    const main = readFileSync(new URL("../electron/main.cjs", import.meta.url), "utf8");
    const disable = main.indexOf("app.disableHardwareAcceleration();");
    assert.ok(disable > 0, "disableHardwareAcceleration call missing");
    assert.ok(main.includes('app.commandLine.appendSwitch("disable-gpu");'));
    assert.ok(!/LIBREPM_DISABLE_GPU/.test(main), "the GPU switch must not depend on an environment variable");
    const preceding = main.slice(0, disable);
    assert.ok(!/\bif\s*\([^)]*\)\s*\{\s*$/.test(preceding.trimEnd()), "the call must not sit inside a condition");
    assert.ok(disable < main.indexOf("app.whenReady"), "must run before app.whenReady");
});

import { test } from "node:test";
import assert from "node:assert/strict";
import { EventEmitter } from "node:events";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const ipcMain = new EventEmitter();
require.cache[require.resolve("electron")] = { exports: { app: new EventEmitter(), ipcMain } };
const { saveBeforeClose } = require("../electron/close-guard.cjs");

/** A window that closes unless somebody stops it. */
function guardedWindow() {
    const sent = [];
    const contents = Object.assign(new EventEmitter(), {
        isDestroyed: () => false,
        isCrashed: () => false,
        // Electron says so until the last picture of the page has arrived.
        isLoadingMainFrame: () => true,
        send: (channel) => sent.push(channel),
    });
    const window = Object.assign(new EventEmitter(), {
        webContents: contents,
        closed: false,
        close() {
            const event = { stopped: false, preventDefault() { event.stopped = true; } };
            window.emit("close", event);
            window.closed = !event.stopped;
        },
    });
    saveBeforeClose(window);
    return { window, contents, sent };
}

test("the page is asked as soon as its document is there, also while its pictures are still loading", () => {
    const { window, contents, sent } = guardedWindow();
    contents.emit("did-navigate");
    contents.emit("dom-ready");
    window.close();
    assert.equal(window.closed, false);
    assert.deepEqual(sent, ["app:closing"]);
    ipcMain.emit("app:closing-answer", { sender: contents }, true);
    assert.equal(window.closed, true);
});

test("a page that is not there yet closes at once, the first time and after a reload", () => {
    const first = guardedWindow();
    first.window.close();
    assert.equal(first.window.closed, true);

    const again = guardedWindow();
    again.contents.emit("dom-ready");
    again.contents.emit("did-navigate");
    again.window.close();
    assert.equal(again.window.closed, true);
    assert.deepEqual(again.sent, []);
});

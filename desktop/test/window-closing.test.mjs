import test, { afterEach, mock } from "node:test";
import assert from "node:assert/strict";
import { trackWrite, windowClosing } from "../src/utils/window-closing.js";

const pending = () => { const request = {}; request.promise = new Promise((resolve, reject) => Object.assign(request, { resolve, reject })); return request; };
/** A page whose focused field starts `save` when it loses the focus. */
const editing = (save) => { globalThis.document = { activeElement: { blur: save } }; };

afterEach(() => { delete globalThis.document; mock.timers.reset(); });

test("the window waits for the field being edited and for the requests already sent", async () => {
    const [sent, edited] = [pending(), pending()];
    trackWrite(sent.promise);
    editing(() => trackWrite(edited.promise));
    let answer = null;
    const closing = windowClosing(assert.fail)().then((value) => { answer = value; });
    await new Promise(setImmediate);
    assert.equal(answer, null);
    sent.resolve();
    await new Promise(setImmediate);
    assert.equal(answer, null);
    edited.resolve();
    await closing;
    assert.equal(answer, true);
});

test("a save that fails keeps the window open once, and says so", async () => {
    mock.timers.enable({ apis: ["Date"] });
    let told = 0;
    const close = windowClosing(() => { told += 1; });
    editing(() => trackWrite(Promise.reject(new Error("offline"))));
    assert.equal(await close(), false);
    mock.timers.tick(10_000);
    assert.equal(await close(), false);
    // The second half of a double click, with the field still being edited and no longer.
    mock.timers.tick(300);
    assert.equal(await close(), false);
    globalThis.document = { activeElement: null };
    assert.equal(await close(), false);
    mock.timers.tick(2_000);
    assert.equal(await close(), true);
    assert.equal(told, 2);
});

test("nothing being edited closes at once", async () => {
    globalThis.document = { activeElement: null };
    assert.equal(await windowClosing(assert.fail)(), true);
});

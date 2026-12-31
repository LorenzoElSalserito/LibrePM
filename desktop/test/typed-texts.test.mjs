import test from "node:test";
import assert from "node:assert/strict";
import { typedTexts } from "../src/utils/typed-texts.js";
import { trackWrite, windowClosing } from "../src/utils/window-closing.js";

/** A server that answers when told to. */
function server() {
    const requests = [];
    const send = (id, text) => trackWrite(new Promise((resolve, reject) => requests.push({ id, text, resolve: () => resolve({ id, text }), reject })));
    return { requests, send };
}
const turn = () => new Promise(setImmediate);

test("a text is kept until it is saved, and one that is refused stays", async () => {
    const { requests, send } = server();
    const texts = typedTexts(send);
    assert.equal(await texts.save("a"), null);
    texts.set("a", "one");
    const refused = texts.save("a");
    requests[0].reject(new Error("offline"));
    await assert.rejects(refused, /offline/);
    assert.equal(texts.get("a"), "one");
    const saved = texts.save("a");
    requests[1].resolve();
    assert.deepEqual(await saved, { id: "a", text: "one" });
    assert.equal(texts.get("a"), undefined);
});

test("what is typed during a save goes in a later request, never before the first answer", async () => {
    const { requests, send } = server();
    const texts = typedTexts(send);
    texts.set("a", "one");
    const first = texts.save("a");
    texts.set("a", "one two");
    const second = texts.save("a");
    await turn();
    assert.deepEqual(requests.map(({ text }) => text), ["one"]);
    requests[0].resolve();
    await first;
    assert.equal(texts.get("a"), "one two");
    await turn();
    assert.deepEqual(requests.map(({ text }) => text), ["one", "one two"]);
    requests[1].resolve();
    await second;
    assert.equal(texts.get("a"), undefined);
});

test("the same text is not sent twice, and a list can wait for the answer", async () => {
    const { requests, send } = server();
    const texts = typedTexts(send);
    texts.set("a", "one");
    const saves = [texts.save("a"), texts.save("a")];
    let answered = false;
    const sent = texts.sent().then(() => { answered = true; });
    await turn();
    assert.equal(answered, false);
    requests[0].resolve();
    await sent;
    assert.deepEqual(await Promise.all(saves), [{ id: "a", text: "one" }, null]);
    assert.equal(requests.length, 1);
});

test("the window waits for what is typed while the same record is being saved", async () => {
    globalThis.document = { activeElement: null };
    try {
        const { requests, send } = server();
        // Like a wiki page: something is done with the answer before the text counts as saved.
        const texts = typedTexts(async (id, text) => send(id, text));
        texts.set("a", "one");
        const pressed = texts.save("a");
        await turn();
        texts.set("a", "one two");
        let answer = null;
        const closing = windowClosing(() => {})().then((value) => { answer = value; });
        requests[0].resolve();
        await pressed;
        await turn();
        assert.equal(answer, null);
        requests[1].reject(new Error("offline"));
        await closing;
        assert.equal(answer, false);
        assert.equal(texts.get("a"), "one two");
        texts.drop("a");
    } finally {
        delete globalThis.document;
    }
});

test("the window saves the texts left before it closes, and stays open when one is refused", async () => {
    globalThis.document = { activeElement: null };
    try {
        const { requests, send } = server();
        const texts = typedTexts(send);
        texts.set("a", "one");
        let told = 0;
        const close = windowClosing(() => { told += 1; });
        const refused = close();
        await turn();
        requests[0].reject(new Error("offline"));
        assert.equal(await refused, false);
        assert.equal(told, 1);
        const saved = close();
        await turn();
        requests[1].resolve();
        assert.equal(await saved, true);
        assert.equal(texts.get("a"), undefined);
        texts.set("a", "two");
        texts.drop("a");
        assert.equal(await close(), true);
        assert.equal(requests.length, 2);
    } finally {
        delete globalThis.document;
    }
});

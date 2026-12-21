import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { notificationTarget, notificationText, notificationTitle, openLabel, REASONS, reasonOf } from "../src/utils/notifications.js";
import { matches, plainSnippet, readRecent, rememberRecent, searchItems } from "../src/utils/palette.js";
import { appendMention } from "../src/utils/mentions.js";

const italian = JSON.parse(readFileSync(new URL("../src/locales/it/translation.json", import.meta.url), "utf8"));
// A stand-in for i18next: the Italian text with its placeholders filled, or the key when there is none.
const t = (key, values = {}) => String(italian[key] ?? key).replace(/{{\s*(\w+)\s*}}/g, (_, name) => values[name] ?? "");

const anna = { id: "u-1", username: "anna", displayName: "Anna Neri" };

test("a notification reads in the reader's language, with who and what it is about", () => {
    assert.equal(notificationText({ type: "MENTION", sender: anna, subject: "Verbale", message: "@anna mentioned you" }, t),
        "Anna Neri ti ha menzionato in «Verbale»");
    assert.equal(notificationText({ type: "WATCHED", sender: anna, subject: "Budget 2027" }, t), "Anna Neri ha modificato «Budget 2027»");
    assert.equal(notificationText({ type: "DEADLINE_APPROACHING", subject: "Analisi", message: "Promemoria: Analisi" }, t), "Promemoria: Analisi");
    assert.equal(notificationText({ type: "CONNECTION_REQUEST", sender: { username: "bruno" } }, t),
        "bruno ti ha inviato una richiesta di contatto");
});

test("a notification without what its sentence needs keeps the text it was saved with", () => {
    assert.equal(notificationText({ type: "MENTION", sender: anna, message: "testo salvato" }, t), "testo salvato");
    assert.equal(notificationText({ type: "FILE_ADDED", subject: "piano.pdf", message: "file aggiunto" }, t), "file aggiunto");
    assert.equal(notificationText({ type: "APPROVAL_RESOLVED", sender: anna, message: "Your charter request was approved" }, t),
        "Your charter request was approved");
    assert.equal(notificationText({ type: "SOMETHING_NEW", message: "nuovo" }, t), "nuovo");
    assert.equal(notificationText({ type: "SOMETHING_NEW" }, t), "");
});

test("every type the server sends has a reason, a heading and a sentence in every language", () => {
    const types = ["MENTION", "TASK_ASSIGNED", "WATCHED", "DEADLINE_APPROACHING", "FILE_ADDED", "NEW_NOTE", "REVIEW_REQUESTED",
        "APPROVAL_REQUESTED", "APPROVAL_RESOLVED", "CONNECTION_REQUEST", "CONNECTION_ACCEPTED"];
    const reasons = new Set(REASONS.flatMap((reason) => reason.types));
    for (const type of types) {
        assert.ok(reasons.has(type), type);
        assert.notEqual(notificationTitle({ type }, t), `notifications.reason.${reasonOf(type).key}`, type);
    }
    assert.equal(notificationTitle({ type: "FILE_ADDED" }, t), "Nuovo file");
    assert.equal(reasonOf("UNKNOWN").key, "other");
    for (const lang of ["it", "en", "de", "es", "fr", "nl", "pl", "pt"]) {
        const dictionary = JSON.parse(readFileSync(new URL(`../src/locales/${lang}/translation.json`, import.meta.url), "utf8"));
        for (const reason of [...REASONS, { key: "other" }]) assert.ok(dictionary[`notifications.reason.${reason.key}`], `${lang} ${reason.key}`);
        for (const type of types.filter((type) => type !== "APPROVAL_RESOLVED")) assert.ok(dictionary[`notifications.text.${type}`], `${lang} ${type}`);
    }
});

test("a notification leads to what it is about, in its project", () => {
    assert.deepEqual(notificationTarget({ type: "MENTION", referenceType: "NOTE", referenceId: "n-1", projectId: "p-1" }),
        { page: "notes", context: { noteId: "n-1" }, projectId: "p-1" });
    assert.deepEqual(notificationTarget({ type: "WATCHED", referenceType: "WIKI_PAGE", referenceId: "w-1", projectId: "p-1" }),
        { page: "notes", context: { mode: "wiki", pageId: "w-1" }, projectId: "p-1" });
    assert.deepEqual(notificationTarget({ type: "WATCHED", referenceType: "DOCUMENT", referenceId: "d-1", projectId: "p-1" }),
        { page: "notes", context: { mode: "documents", documentId: "d-1" }, projectId: "p-1" });
    assert.deepEqual(notificationTarget({ type: "WATCHED", referenceType: "BUDGET", referenceId: "b-1", projectId: "p-1" }),
        { page: "finance", context: { tab: "budget" }, projectId: "p-1" });
    assert.deepEqual(notificationTarget({ type: "WATCHED", referenceType: "GRANT_CALL", referenceId: "g-1", projectId: "p-1" }),
        { page: "grants", context: { tab: "calls", callId: "g-1" }, projectId: "p-1" });
    assert.deepEqual(notificationTarget({ type: "TASK_ASSIGNED", referenceType: "TASK", referenceId: "t-1", projectId: "p-1" }),
        { page: "planner", context: { taskId: "t-1" }, projectId: "p-1" });
    assert.deepEqual(notificationTarget({ type: "NEW_NOTE", referenceType: "TASK", referenceId: "t-1", projectId: "p-1" }),
        { page: "notes", context: { taskId: "t-1" }, projectId: "p-1" });
    // Older notifications without a project still find it from what they point at.
    assert.deepEqual(notificationTarget({ type: "DEADLINE_APPROACHING", referenceType: "OBLIGATIONS", referenceId: "p-2" }),
        { page: "grants", context: { tab: "obligations" }, projectId: "p-2" });
    assert.deepEqual(notificationTarget({ type: "FILE_ADDED", referenceType: "PROJECT", referenceId: "p-3" }),
        { page: "dashboard", context: { projectId: "p-3" }, projectId: "p-3" });
    assert.equal(notificationTarget({ type: "CONNECTION_REQUEST", referenceType: "USER", referenceId: "u-1" }), null);
    assert.equal(notificationTarget({ type: "MENTION", referenceType: "NOTE" }), null);
    assert.equal(openLabel({ type: "FILE_ADDED" }, t), "Apri i file");
    assert.equal(openLabel({ type: "WATCHED" }, t), "Apri");
});

test("the palette matches every typed word, whatever the case and the accents", () => {
    assert.ok(matches("Vai a Attività", "attivita"));
    assert.ok(matches("Crea l'attività «Piano»", "crea piano"));
    assert.ok(!matches("Vai a Note", "finanza"));
    assert.ok(matches("Qualunque", "   "));
});

test("search results become palette items that open in their project", () => {
    const items = searchItems({
        tasks: [{ id: "t-1", title: "Analisi", snippet: "…", projectId: "p-1" }],
        wiki: [{ id: "w-1", title: "", projectId: "p-1" }],
        meetings: [{ id: "m-1", title: "Kickoff", projectId: "p-2" }],
        stakeholders: [{ id: "s-1", title: "Comune", projectId: "p-1" }],
        unknown: [{ id: "x" }],
    }, t);
    assert.deepEqual(items.map((item) => item.id), ["tasks:t-1", "wiki:w-1", "meetings:m-1", "stakeholders:s-1"]);
    assert.deepEqual(items[0].target, { page: "planner", context: { taskId: "t-1" }, projectId: "p-1" });
    assert.equal(items[1].label, "Senza titolo");
    assert.deepEqual(items[2].target, { page: "calendar", context: { mode: "meetings", meetingId: "m-1" }, projectId: "p-2" });
    assert.equal(items[0].group, "Attività");
    assert.deepEqual(searchItems(null, t), []);
    // The full-text index marks the matched words; the palette shows plain text.
    assert.equal(searchItems({ notes: [{ id: "n-1", title: "Bilancio", snippet: "Parliamo del <mark>budget</mark>\n annuale" }] }, t)[0].sublabel,
        "Parliamo del budget annuale");
    assert.equal(plainSnippet(null), "");
});

test("recent items are kept per person, newest first, once each and only a few", () => {
    const store = new Map();
    const storage = { getItem: (k) => store.get(k) ?? null, setItem: (k, v) => store.set(k, v) };
    for (let i = 1; i <= 8; i++) rememberRecent("u-1", { id: `i-${i}`, label: `Voce ${i}`, icon: "bi-dot", target: { page: "notes" } }, storage);
    rememberRecent("u-1", { id: "i-5", label: "Voce 5", target: { page: "notes" } }, storage);
    assert.deepEqual(readRecent("u-1", storage).map((item) => item.id), ["i-5", "i-8", "i-7", "i-6", "i-4", "i-3"]);
    assert.deepEqual(readRecent("u-2", storage), []);
    store.set("librepm_palette_recent_u-3", "{broken");
    assert.deepEqual(readRecent("u-3", storage), []);
    rememberRecent("u-1", { id: "no-target", label: "Azione" }, storage);
    assert.equal(readRecent("u-1", storage)[0].id, "i-5");
    assert.deepEqual(readRecent(null, storage), []);
});

test("a mention is added at the end of the text, ready for more writing", () => {
    assert.equal(appendMention("", "@anna"), "@anna ");
    assert.equal(appendMention("Ciao", "@anna"), "Ciao @anna ");
    assert.equal(appendMention("Ciao\n", "@anna"), "Ciao\n@anna ");
    assert.equal(appendMention(null, "@anna"), "@anna ");
});

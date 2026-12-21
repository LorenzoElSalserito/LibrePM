import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const raw = (lang) => readFileSync(new URL(`../src/locales/${lang}/translation.json`, import.meta.url), "utf8");

const flatten = (node, prefix = "", out = {}) => {
    for (const [key, value] of Object.entries(node)) {
        if (value && typeof value === "object") flatten(value, `${prefix}${key}.`, out);
        else out[`${prefix}${key}`] = value;
    }
    return out;
};

// JSON.parse keeps only the last of two equal keys, so duplicates are found on the raw text, per object.
const duplicateKeys = (text) => {
    const stack = [new Set()];
    const duplicates = [];
    const token = /"((?:[^"\\]|\\.)*)"\s*:|[{}]/g;
    for (const match of text.matchAll(token)) {
        if (match[0] === "{") stack.push(new Set());
        else if (match[0] === "}") stack.pop();
        else {
            const seen = stack.at(-1);
            if (seen.has(match[1])) duplicates.push(match[1]);
            seen.add(match[1]);
        }
    }
    return duplicates;
};

// Names that keep their capital letter inside an Italian sentence: products, page names, keys, people.
const PROPER = new Set(("LibrePM Gantt Google Calendar Outlook Apple Microsoft Electron Java Markdown Kanban PayPal " +
    "Mario Rossi Unione Planner Dashboard Progetti Calendario Note Impostazioni Integrazioni Inbox Guida Risorse " +
    "Ctrl Shift Alt Tab Esc Invio Enter Cmd Canc Windows Linux GitHub GitLab Nextcloud WebDAV Jira OpenProject").split(" "));
const QUOTED_LABELS = ["Configura database", "Importa backup cifrato", "Clicca Modifica", "+ Attività", "Unione Europea"];

const titleCaseWords = (value) => {
    let text = value;
    for (const label of QUOTED_LABELS) text = text.replaceAll(label, "");
    const offenders = [];
    for (const match of text.matchAll(/(?<![\w{}/.@#-])([A-ZÀ-Ý][a-zà-ÿ’']+)(?![\w}/-])/g)) {
        const before = text.slice(0, match.index).trimEnd();
        if (!before || /[.!?\n›«"“+]$/.test(before) || /[-*|•—]$/.test(before)) continue;
        if (!PROPER.has(match[1])) offenders.push(match[1]);
    }
    return offenders;
};

test("Italian and English dictionaries have the same keys", () => {
    const it = Object.keys(flatten(JSON.parse(raw("it")))).sort();
    const en = Object.keys(flatten(JSON.parse(raw("en")))).sort();
    assert.deepEqual(it.filter((k) => !en.includes(k)), [], "keys only in Italian");
    assert.deepEqual(en.filter((k) => !it.includes(k)), [], "keys only in English");
});

test("No dictionary repeats a key in the same object", () => {
    for (const lang of ["it", "en"]) assert.deepEqual(duplicateKeys(raw(lang)), [], lang);
});

test("Italian texts capitalise only the first word of a sentence", () => {
    const seeded = /Agency Delivery|Nonprofit Grant|Portfolio Review|Public Call|Sponsored Initiative|Internal Operations|R&D Consortium/;
    const offenders = Object.entries(flatten(JSON.parse(raw("it"))))
        .filter(([, value]) => typeof value === "string" && !seeded.test(value))
        .map(([key, value]) => [key, titleCaseWords(value)])
        .filter(([, words]) => words.length > 0);
    assert.deepEqual(offenders, []);
});

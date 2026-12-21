import { test } from "node:test";
import assert from "node:assert/strict";
import { existsSync, readdirSync, readFileSync } from "node:fs";

// The eight interface languages of the suite; a language counts only with its dictionary and its full manual.
const LANGUAGES = ["it", "en", "de", "es", "fr", "nl", "pl", "pt"];
const CHAPTER_WORD = { it: "Capitolo", en: "Chapter", de: "Kapitel", es: "Capítulo", fr: "Chapitre", nl: "Hoofdstuk", pl: "Rozdział", pt: "Capítulo" };
const locales = new URL("../src/locales/", import.meta.url);
const docs = new URL("../src/docs/", import.meta.url);

const dictionaryFile = (lang) => new URL(`${lang}/translation.json`, locales);
const present = LANGUAGES.filter((lang) => existsSync(dictionaryFile(lang)));
const flatten = (node, prefix = "", out = {}) => {
    for (const [key, value] of Object.entries(node)) {
        if (value && typeof value === "object") flatten(value, `${prefix}${key}.`, out);
        else out[`${prefix}${key}`] = value;
    }
    return out;
};
const dictionary = (lang) => flatten(JSON.parse(readFileSync(dictionaryFile(lang), "utf8")));
const placeholders = (value) => [...String(value).matchAll(/{{\s*([\w.]+)\s*}}/g)].map((match) => match[1]).sort();

test("every dictionary has the keys and the placeholders of the Italian one", () => {
    const reference = dictionary("it");
    for (const lang of present.filter((code) => code !== "it")) {
        const entries = dictionary(lang);
        // Languages with more plural categories (Polish: few, many) add forms of a plural the reference already has.
        const extraPlural = (key) => /_(?:zero|two|few|many)$/.test(key) && `${key.replace(/_[a-z]+$/, "")}_other` in reference;
        assert.deepEqual(Object.keys(entries).filter((key) => !(key in reference) && !extraPlural(key)), [], `${lang}: extra keys`);
        for (const key of Object.keys(entries).filter(extraPlural)) {
            assert.deepEqual(placeholders(entries[key]), placeholders(reference[key.replace(/_[a-z]+$/, "_other")]), `${lang}: placeholders of ${key}`);
        }
        assert.deepEqual(Object.keys(reference).filter((key) => !(key in entries)), [], `${lang}: missing keys`);
        for (const [key, value] of Object.entries(reference)) {
            assert.equal(typeof entries[key], "string", `${lang}: ${key}`);
            assert.ok(entries[key].trim().length > 0, `${lang}: empty ${key}`);
            assert.deepEqual(placeholders(entries[key]), placeholders(value), `${lang}: placeholders of ${key}`);
        }
    }
});

test("languages that write labels in sentence case have no Title Case labels", () => {
    // German capitalises nouns and English keeps its own rule; the others capitalise only the first word.
    const allowed = new Set(["LibrePM", "AssociaGo", "Gantt", "Gantta", "Kanban", "Markdown", "MariaDB", "SQLite", "Google", "Microsoft",
        "Keycloak", "Nextcloud", "WebDAV", "GitHub", "GitLab", "Jira", "OpenProject", "iCal", "Electron", "Windows", "macOS", "Linux", "In-App"]);
    for (const lang of present.filter((code) => !["de", "en"].includes(code))) {
        const titled = Object.values(dictionary(lang)).filter((value) => {
            const text = value.replace(/{{[^}]*}}/g, "").replace(/^\d+\.\s+/, "");
            const words = text.match(/[^\s/()·:«»„”"'.,!?]+/g) || [];
            if (words.length < 2 || text.length > 40) return false;
            // Compounds led by a name or an acronym (Gantt-diagram, UI-placeholder) count as that name.
            const lead = (word) => word.split("-")[0];
            const capitalised = words.slice(1).filter((word) => /^\p{Lu}/u.test(word) && !allowed.has(lead(word)) && lead(word) !== lead(word).toUpperCase());
            return capitalised.length === words.length - 1;
        });
        assert.deepEqual(titled, [], lang);
    }
});

test("every language with a dictionary has the full manual, numbered and without decorations or internal references", () => {
    const decorations = /[\u{1F000}-\u{1FAFF}ℹ⌀-⏿☀-➿]|︎|️|‍|⃣/u;
    const internal = /\bsprint\b|\b(?:B|AUD|RD|TRD)-\d+\b|docs\/internal|PLAN\.md|DESIGN_BRIEF|MAINTENANCE\.md|BACKEND_SCHEMA/;
    const sprintWord = /\bsprint\b/i;
    for (const lang of present) {
        const folder = new URL(`${lang}/`, docs);
        const files = existsSync(folder) ? readdirSync(folder).filter((file) => file.endsWith(".md")).sort() : [];
        assert.equal(files.length, 21, `${lang}: chapters`);
        for (const [index, file] of files.entries()) {
            const markdown = readFileSync(new URL(file, folder), "utf8");
            const prose = markdown.replace(/^```[^\n]*\n[\s\S]*?^```\s*$/gm, "");
            // French typography puts a non-breaking space before the colon.
            assert.match(markdown, new RegExp(`^# ${CHAPTER_WORD[lang]} ${index + 1}${lang === "fr" ? "\u00a0" : ""}: .+`), `${lang}/${file}`);
            assert.ok(!decorations.test(prose), `${lang}/${file}: decorative emoji`);
            assert.ok(!internal.test(prose) && !sprintWord.test(prose), `${lang}/${file}: internal reference`);
        }
    }
});

test("manual chapters keep the same file names in every language but Italian", () => {
    const english = readdirSync(new URL("en/", docs)).filter((file) => file.endsWith(".md")).sort();
    for (const lang of present.filter((code) => !["it", "en"].includes(code))) {
        const folder = new URL(`${lang}/`, docs);
        if (!existsSync(folder)) continue;
        assert.deepEqual(readdirSync(folder).filter((file) => file.endsWith(".md")).sort(), english, lang);
    }
});

test("all eight languages ship with dictionary and manual", () => {
    assert.deepEqual(present, LANGUAGES);
});

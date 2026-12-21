/**
 * Interface languages, shared with AssociaGo: each one named in its own language, in the suite order
 * (it, en, then by code). A language is offered only when both its dictionary and its full manual exist.
 */
export const LANGUAGES = [
    { code: "it", name: "Italiano", locale: "it-IT" },
    { code: "en", name: "English", locale: "en-GB" },
    { code: "de", name: "Deutsch", locale: "de-DE" },
    { code: "es", name: "Español", locale: "es-ES" },
    { code: "fr", name: "Français", locale: "fr-FR" },
    { code: "nl", name: "Nederlands", locale: "nl-NL" },
    { code: "pl", name: "Polski", locale: "pl-PL" },
    { code: "pt", name: "Português", locale: "pt-PT" },
];

export const GUIDE_CHAPTERS = 21;

// Each dictionary is its own chunk: the app loads the language in use and English, its fallback, not all eight.
const dictionaries = import.meta.glob("./locales/*/translation.json", { import: "default" });
const chapters = Object.keys(import.meta.glob("./docs/*/*.md", { query: "?raw", import: "default" }));

const dictionaryCodes = new Set(Object.keys(dictionaries).map((file) => file.split("/")[2]));

/** The dictionary of one language, loaded when it is first needed. */
export function loadDictionary(code) {
    const load = dictionaries[`./locales/${code}/translation.json`];
    return load ? load() : Promise.reject(new Error(`No dictionary for ${code}`));
}

const chapterCount = (code) => chapters.filter((file) => file.split("/")[2] === code).length;

/** Languages the user can choose: dictionary and complete manual. */
export const AVAILABLE_LANGUAGES = LANGUAGES.filter((language) => dictionaryCodes.has(language.code) && chapterCount(language.code) === GUIDE_CHAPTERS);

/** Short code of a language tag ("pt-PT" → "pt"), falling back to English when it is not offered. */
export function languageCode(tag) {
    const code = String(tag || "").slice(0, 2).toLowerCase();
    return AVAILABLE_LANGUAGES.some((language) => language.code === code) ? code : "en";
}

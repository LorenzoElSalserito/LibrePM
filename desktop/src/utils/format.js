import i18n from "../i18n.js";
import { LANGUAGES, languageCode } from "../languages.js";

/** BCP 47 tag for dates and numbers: they follow the interface language, never the system one. */
export function localeTag(language = i18n.resolvedLanguage || i18n.language) {
    const code = languageCode(language);
    return LANGUAGES.find((item) => item.code === code).locale;
}

/** The twelve months in words, January first. */
export function monthNames(locale = localeTag()) {
    return Array.from({ length: 12 }, (_, index) =>
        new Date(Date.UTC(2026, index, 1)).toLocaleDateString(locale, { month: "long", timeZone: "UTC" }));
}

/** A number with one decimal, as the reader's language writes it. */
export function oneDecimal(value) {
    return Number(value).toLocaleString(localeTag(), { minimumFractionDigits: 1, maximumFractionDigits: 1 });
}

/** The size of a file; "—" when it is not known. */
export function fileSize(bytes) {
    if (bytes == null) return "—";
    if (bytes < 1024) return `${bytes} B`;
    return bytes < 1024 * 1024 ? `${oneDecimal(bytes / 1024)} KB` : `${oneDecimal(bytes / 1024 / 1024)} MB`;
}

/** A day written as YYYY-MM-DD, as the reader's locale writes dates; empty when there is none. */
export function dayLabel(value) {
    return value ? new Date(`${value}T00:00:00`).toLocaleDateString(localeTag()) : "";
}

/** A day written as YYYY-MM-DD, with the month spelled short («03 mar 2027»); null when there is none. */
export function shortDay(value) {
    if (!value) return null;
    return new Date(`${value}T00:00:00`).toLocaleDateString(localeTag(), { day: "2-digit", month: "short", year: "numeric" });
}

/**
 * A label followed by its value, as the interface language writes it: «Errore: …», «Erreur : …». A colon written in the
 * code after a translated label cannot follow French typography.
 */
export function labelled(label, value) {
    return i18n.t("format.labelled", { label, value });
}

/** A label that introduces what follows it, with the colon its language writes. */
export function labelOnly(label) {
    return i18n.t("format.label", { label });
}

// Users from a members sheet, as the renderer edits and shows them.

/** The five columns of the template, in its order. */
export const USER_FIELDS = ["username", "displayName", "email", "active", "accountType"];
export const ACCOUNT_TYPES = ["PLACEHOLDER", "UTENTE_DA_ATTIVARE"];

/** The editable rows of a report: its values without problems or results. */
export function editableRows(report) {
    return (report?.rows || []).map((row) => {
        const out = { row: row.row };
        for (const field of USER_FIELDS) out[field] = row[field] ?? "";
        return out;
    });
}

/** The problems of each row, by line and then by field. */
export function problemsByRow(report) {
    const out = {};
    for (const row of report?.rows || []) {
        const fields = {};
        for (const problem of row.errors || []) (fields[problem.field] ||= []).push(problem.code);
        out[row.row] = fields;
    }
    return out;
}

/** How many rows have at least one problem. */
export function invalidCount(problems) {
    return Object.values(problems || {}).filter((fields) => Object.keys(fields).length > 0).length;
}

/** A refusal of an import (`externalImport`, `wikiImport`…): its own codes, those of the file reader, or a general sentence. */
export function importError(t, area, error) {
    const code = error?.message;
    if (!/^[A-Z_]+$/.test(code || "")) return t("userImport.error.generic");
    return t(`${area}.error.${code}`, { defaultValue: t(`userImport.error.${code}`, { defaultValue: t("userImport.error.generic") }) });
}

import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { editableRows, importError, invalidCount, problemsByRow, USER_FIELDS } from "../src/utils/user-import.js";

const report = {
    rows: [
        { row: 3, username: "anna.verdi", displayName: "Anna Verdi", email: "anna@example.org", active: "SI", accountType: "PLACEHOLDER", errors: [], userId: null },
        { row: 7, username: "carla.blu", displayName: "", email: "carla@", active: "FORSE", accountType: "ALTRO",
            errors: [{ field: "displayName", code: "DISPLAY_NAME_REQUIRED" }, { field: "email", code: "EMAIL_INVALID" }] },
    ],
};

test("the rows of a report become editable rows with the five columns and nothing else", () => {
    const rows = editableRows(report);
    assert.deepEqual(rows[1], { row: 7, username: "carla.blu", displayName: "", email: "carla@", active: "FORSE", accountType: "ALTRO" });
    assert.deepEqual(Object.keys(rows[0]).sort(), ["row", ...USER_FIELDS].sort());
    assert.deepEqual(editableRows(null), []);
});

test("problems are grouped by row and field, and rows with problems are counted", () => {
    const problems = problemsByRow(report);
    assert.deepEqual(problems[3], {});
    assert.deepEqual(problems[7], { displayName: ["DISPLAY_NAME_REQUIRED"], email: ["EMAIL_INVALID"] });
    assert.equal(invalidCount(problems), 1);
    assert.equal(invalidCount({}), 0);
});

test("server refusals become sentences: known codes, otherwise the general one", () => {
    const t = (key, options) => (key === "userImport.error.TABLE_EMPTY" ? "vuoto" : options?.defaultValue ?? key);
    assert.equal(importError(t, "userImport", new Error("TABLE_EMPTY")), "vuoto");
    assert.equal(importError(t, "userImport", new Error("Something odd happened")), "userImport.error.generic");
});

test("every code the server can answer has a sentence in all eight languages", () => {
    const service = readFileSync(new URL("../../src/main/java/com/lorenzodm/librepm/service/UserImportService.java", import.meta.url), "utf8")
        + readFileSync(new URL("../../src/main/java/com/lorenzodm/librepm/service/TableReader.java", import.meta.url), "utf8");
    const codes = new Set([...service.matchAll(/"((?:TABLE|USER_IMPORT|USERNAME|DISPLAY_NAME|EMAIL|ACTIVE|ACCOUNT_TYPE)_[A-Z_]+)"/g)].map((m) => m[1]));
    codes.delete("USER_IMPORT_REJECTED");
    assert.ok(codes.size >= 20, [...codes].join(" "));
    for (const lang of ["it", "en", "de", "es", "fr", "nl", "pl", "pt"]) {
        const dictionary = JSON.parse(readFileSync(new URL(`../src/locales/${lang}/translation.json`, import.meta.url), "utf8"));
        for (const code of codes) assert.ok(dictionary[`userImport.error.${code}`], `${lang}: ${code}`);
    }
});

test("OpenProject and Jira: every warning and refusal the server gives has a sentence in all eight languages", () => {
    const service = readFileSync(new URL("../../src/main/java/com/lorenzodm/librepm/service/ExternalTaskImportService.java", import.meta.url), "utf8");
    const warnings = new Set([...service.matchAll(/warnings\.add\("([A-Z_]+)"\)|"([A-Z_]+_(?:UNKNOWN|MISSING|CYCLE|INVALID|REQUIRED|TRUNCATED|REVERSED|ID))"/g)]
        .map((m) => m[1] || m[2]).filter((code) => !code.startsWith("EXTERNAL_IMPORT")));
    const refusals = new Set([...service.matchAll(/"(EXTERNAL_IMPORT_[A-Z_]+)"/g)].map((m) => m[1]));
    assert.ok(warnings.size >= 13, [...warnings].join(" "));
    assert.deepEqual([...refusals].sort(), ["EXTERNAL_IMPORT_TOO_MANY", "EXTERNAL_IMPORT_UNKNOWN"]);
    for (const lang of ["it", "en", "de", "es", "fr", "nl", "pl", "pt"]) {
        const dictionary = JSON.parse(readFileSync(new URL(`../src/locales/${lang}/translation.json`, import.meta.url), "utf8"));
        for (const code of warnings) assert.ok(dictionary[`externalImport.warning.${code}`], `${lang}: ${code}`);
        for (const code of refusals) assert.ok(dictionary[`externalImport.error.${code}`], `${lang}: ${code}`);
    }
});

test("an import refusal uses its own sentence, then the file reader's, then the general one", () => {
    const known = { "externalImport.error.EXTERNAL_IMPORT_UNKNOWN": "non riconosciuto", "userImport.error.TABLE_EMPTY": "vuoto" };
    const t = (key, options) => known[key] ?? options?.defaultValue ?? key;
    assert.equal(importError(t, "externalImport", new Error("EXTERNAL_IMPORT_UNKNOWN")), "non riconosciuto");
    assert.equal(importError(t, "externalImport", new Error("TABLE_EMPTY")), "vuoto");
    assert.equal(importError(t, "externalImport", new Error("WHATEVER_ELSE")), "userImport.error.generic");
    assert.equal(importError(t, "externalImport", new Error("network down")), "userImport.error.generic");
});

test("wiki import: every warning and refusal the server gives has a sentence in all eight languages", () => {
    const service = readFileSync(new URL("../../src/main/java/com/lorenzodm/librepm/service/WikiImportService.java", import.meta.url), "utf8")
        + readFileSync(new URL("../../src/main/java/com/lorenzodm/librepm/api/controller/WikiImportController.java", import.meta.url), "utf8");
    const warnings = new Set([...service.matchAll(/warnings\.add\("([A-Z0-9_]+)"\)|skipped\([^)]*"([A-Z0-9_]+)"\)|return "([A-Z0-9_]+)";/g)]
        .map((m) => m[1] || m[2] || m[3]));
    const refusals = new Set([...service.matchAll(/"(WIKI_IMPORT_[A-Z_]+)"/g)].map((m) => m[1]));
    assert.deepEqual([...warnings].sort(), ["EMPTY", "HIDDEN", "NOT_MARKDOWN", "NOT_UTF8", "TITLE_TRUNCATED", "TOO_DEEP", "TOO_LARGE", "UNSAFE_PATH"]);
    assert.equal(refusals.size, 5);
    for (const lang of ["it", "en", "de", "es", "fr", "nl", "pl", "pt"]) {
        const dictionary = JSON.parse(readFileSync(new URL(`../src/locales/${lang}/translation.json`, import.meta.url), "utf8"));
        for (const code of warnings) assert.ok(dictionary[`wikiImport.warning.${code}`], `${lang}: ${code}`);
        for (const code of refusals) assert.ok(dictionary[`wikiImport.error.${code}`], `${lang}: ${code}`);
    }
});

test("workspace package and recovery: every refusal and every field has a sentence in all eight languages", () => {
    const java = (path) => readFileSync(new URL(`../../src/main/java/com/lorenzodm/librepm/${path}`, import.meta.url), "utf8");
    const packages = new Set([...(java("service/WorkspacePackageService.java") + java("api/controller/WorkspaceTransferController.java"))
        .matchAll(/"(PACKAGE_[A-Z_]+)"/g)].map((m) => m[1]));
    const recovery = java("service/ImportRecoveryService.java");
    const refusals = new Set([...recovery.matchAll(/"(RECOVERY_[A-Z_]+)"/g)].map((m) => m[1]));
    const fields = new Set([...recovery.matchAll(/"(PROJECT|TASK)\.([a-z]+)"/g)].map((m) => `${m[1]}_${m[2]}`));
    assert.equal(packages.size, 9);
    assert.equal(refusals.size, 8);
    assert.equal(fields.size, 6);
    for (const lang of ["it", "en", "de", "es", "fr", "nl", "pl", "pt"]) {
        const dictionary = JSON.parse(readFileSync(new URL(`../src/locales/${lang}/translation.json`, import.meta.url), "utf8"));
        for (const code of packages) assert.ok(dictionary[`workspacePackage.error.${code}`], `${lang}: ${code}`);
        for (const code of refusals) assert.ok(dictionary[`importRecovery.error.${code}`], `${lang}: ${code}`);
        for (const field of fields) assert.ok(dictionary[`importRecovery.field.${field}`], `${lang}: ${field}`);
    }
});

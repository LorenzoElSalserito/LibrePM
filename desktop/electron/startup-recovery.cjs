"use strict";
// Recovery after a failed database upgrade (suite contract with AssociaGo, upgrade section).
// Pure file operations; the dialog lives in main.cjs.
const fs = require("fs");
const path = require("path");

const REPORT = path.join("config", "startup-failure.json");
const SIDE_FILES = ["-wal", "-shm", "-journal"];

function stamp(date = new Date()) {
    const p = (n) => String(n).padStart(2, "0");
    return `${date.getFullYear()}${p(date.getMonth() + 1)}${p(date.getDate())}_${p(date.getHours())}${p(date.getMinutes())}${p(date.getSeconds())}`;
}

function readStartupFailure(dataPath) {
    try {
        const report = JSON.parse(fs.readFileSync(path.join(dataPath, REPORT), "utf8"));
        if (report?.schemaVersion !== 1 || !["backup", "migration"].includes(report.phase)) return null;
        return report;
    } catch {
        return null;
    }
}

function clearStartupFailure(dataPath) {
    fs.rmSync(path.join(dataPath, REPORT), { force: true });
}

function liveDatabase(dataPath) {
    return path.join(dataPath, "librepm.db");
}

const COPY_NAME = /^pre-migration_v[0-9A-Za-z._]+_\d{8}_\d{6}\.db$/;
const SQLITE_HEADER = Buffer.from("SQLite format 3\0", "latin1");

function isSqliteFile(file) {
    const head = Buffer.alloc(SQLITE_HEADER.length);
    const fd = fs.openSync(file, "r");
    try {
        return fs.readSync(fd, head, 0, head.length, 0) === head.length && head.equals(SQLITE_HEADER);
    } finally {
        fs.closeSync(fd);
    }
}

/**
 * Only a pre-upgrade copy written by LibrePM can be restored: a real SQLite file (not a link) named
 * pre-migration_*.db, directly inside <data>/backups. The report is not trusted blindly.
 */
function restorableBackup(dataPath, report) {
    if (!report?.backup || typeof report.backup !== "string") return null;
    const file = path.resolve(report.backup);
    try {
        const backups = fs.realpathSync(path.join(dataPath, "backups"));
        const info = fs.lstatSync(file);
        if (!info.isFile() || info.isSymbolicLink()) return null;
        // Compared by their native names: on Windows the same folder can also be written in its short form.
        const sameFolder = fs.realpathSync.native(path.dirname(file)) === fs.realpathSync.native(backups);
        if (!sameFolder || !COPY_NAME.test(path.basename(file))) return null;
        return isSqliteFile(file) ? path.join(backups, path.basename(file)) : null;
    } catch {
        return null;
    }
}

/** Shared databases cannot be put back from this computer: the message says who can do it. */
function failureMessageKey(report, restorable) {
    if (report.phase === "backup") return "backupMessage";
    return restorable || !report.backup ? "migrationMessage" : "sharedMigrationMessage";
}

/**
 * Keeps the failed database next to the backups, then puts the pre-upgrade copy in its place. The copy is
 * written beside the database first and renamed over it at the end: if a step fails, the database that was
 * there stays in place.
 */
function restorePreUpgradeBackup(dataPath, report, now = new Date()) {
    const backup = restorableBackup(dataPath, report);
    if (!backup) throw new Error("No restorable pre-upgrade backup");
    const live = liveDatabase(dataPath);
    const kept = path.join(dataPath, "backups", `failed-upgrade_${stamp(now)}.db`);
    const incoming = `${live}.restoring`;
    if (fs.existsSync(live)) fs.copyFileSync(live, kept);
    for (const suffix of SIDE_FILES) {
        if (fs.existsSync(live + suffix)) fs.copyFileSync(live + suffix, kept + suffix);
    }
    fs.copyFileSync(backup, incoming);
    try {
        // On disk before the rename: a crash cannot leave a renamed but empty database.
        const fd = fs.openSync(incoming, "r+");
        try { fs.fsyncSync(fd); } finally { fs.closeSync(fd); }
        for (const suffix of SIDE_FILES) fs.rmSync(live + suffix, { force: true });
        fs.renameSync(incoming, live);
    } catch (error) {
        fs.rmSync(incoming, { force: true });
        throw error;
    }
    clearStartupFailure(dataPath);
    return { restored: backup, kept: fs.existsSync(kept) ? kept : null };
}

const RELEVANT = /WARN|ERROR|Exception|Flyway|migration/i;
const REDACTIONS = [
    [/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/g, "[email]"],
    [/\b[A-Z]{6}\d{2}[A-Z]\d{2}[A-Z]\d{3}[A-Z]\b/gi, "[tax-code]"],
    [/\b[A-Z]{2}\d{2}(?:\s?[A-Z0-9]){11,30}\b/g, "[iban]"],
    [/\d{9,}/g, "[number]"],
    [/"[^"\n]*"|'[^'\n]*'/g, "[value]"],
    [/jdbc:[a-z]+:\/\/[^\s"']+/gi, "jdbc:[database]"],
    [/\+\d[\d\s.-]{7,}\d/g, "[phone]"],
    [/\b3\d{2}[\s.-]\d{3}[\s.-]?\d{3,4}\b/g, "[phone]"],
    [/([\\/](?:home|Users)[\\/])[^\\/\s]+/gi, "$1[user]"],
    [/([A-Za-z]:\\Users\\)[^\\\s]+/gi, "$1[user]"]
];

/** Keeps only warning/error/migration lines and removes recognisable personal data. */
function diagnosticsText(lines, report) {
    const kept = lines.filter((line) => RELEVANT.test(line)).map((line) =>
        REDACTIONS.reduce((text, [pattern, replacement]) => text.replace(pattern, replacement), line));
    const header = report ? [
        `phase: ${report.phase}`, `from: ${report.fromVersion ?? "-"}`, `target: ${report.targetVersion ?? "-"}`,
        `backup: ${report.backup ? "yes" : "no"}`, `at: ${report.at ?? "-"}`,
        `error: ${REDACTIONS.reduce((text, [pattern, replacement]) => text.replace(pattern, replacement), String(report.error ?? ""))}`
    ] : [];
    return [...header, "", ...kept].join("\n") + "\n";
}

const MESSAGES = {
    it: {
        title: "Aggiornamento dei dati non riuscito",
        migrationMessage: "LibrePM non è riuscito ad aggiornare l'archivio alla nuova versione. I dati non sono stati modificati in modo definitivo.",
        backupMessage: "LibrePM non è riuscito a creare la copia di sicurezza prima dell'aggiornamento, quindi l'aggiornamento non è partito. I dati sono intatti.",
        sharedMigrationMessage: "LibrePM non è riuscito ad aggiornare l'archivio condiviso alla nuova versione e una parte dell'aggiornamento potrebbe essere già applicata. Chiedi a chi amministra il database di ripristinare la copia fatta prima dell'aggiornamento.",
        detail: "Versione dei dati: {{from}}\nVersione richiesta: {{target}}\nCopia di sicurezza: {{backup}}\n\nDettaglio tecnico: {{error}}",
        noBackup: "nessuna",
        restore: "Ripristina la copia",
        openLogs: "Apri la cartella dei log",
        exportDiagnostics: "Esporta la diagnostica",
        quit: "Esci",
        restoreConfirm: "Ripristinare la copia di prima dell'aggiornamento?",
        restoreConfirmDetail: "L'archivio attuale viene conservato nella cartella delle copie. LibrePM si chiuderà: riaprilo con la versione che usavi prima, oppure attendi una correzione.",
        restoreConfirmButton: "Ripristina",
        cancel: "Annulla",
        ok: "OK",
        restoreDone: "Copia ripristinata.",
        restoreKept: "L'archivio non aggiornato è conservato in {{file}}.",
        restoreFailed: "Ripristino non riuscito: {{error}}",
        diagnosticsTitle: "Salva la diagnostica",
        diagnosticsSaved: "Diagnostica salvata in {{file}}. Abbiamo rimosso i dati riconoscibili che siamo riusciti a individuare: controlla il file prima di inviarlo."
    },
    en: {
        title: "Data update failed",
        migrationMessage: "LibrePM could not update your data to the new version. Your data has not been permanently changed.",
        backupMessage: "LibrePM could not create the safety copy before the update, so the update did not start. Your data is intact.",
        sharedMigrationMessage: "LibrePM could not update the shared database to the new version, and part of the update may already be applied. Ask whoever manages the database to restore the copy made before the update.",
        detail: "Data version: {{from}}\nRequired version: {{target}}\nSafety copy: {{backup}}\n\nTechnical detail: {{error}}",
        noBackup: "none",
        restore: "Restore the copy",
        openLogs: "Open the log folder",
        exportDiagnostics: "Export diagnostics",
        quit: "Quit",
        restoreConfirm: "Restore the copy made before the update?",
        restoreConfirmDetail: "The current data is kept in the backup folder. LibrePM will close: reopen it with the version you used before, or wait for a fix.",
        restoreConfirmButton: "Restore",
        cancel: "Cancel",
        ok: "OK",
        restoreDone: "Copy restored.",
        restoreKept: "The data that failed to update is kept in {{file}}.",
        restoreFailed: "Restore failed: {{error}}",
        diagnosticsTitle: "Save diagnostics",
        diagnosticsSaved: "Diagnostics saved to {{file}}. We removed the recognizable data we could find: check the file before sending it."
    }
};

function message(locale, key, values = {}) {
    const table = MESSAGES[String(locale || "").toLowerCase().startsWith("it") ? "it" : "en"];
    return table[key].replace(/\{\{(\w+)\}\}/g, (_, name) => String(values[name] ?? ""));
}

module.exports = {
    MESSAGES, message, readStartupFailure, clearStartupFailure, liveDatabase,
    restorableBackup, failureMessageKey, restorePreUpgradeBackup, diagnosticsText, stamp
};

import { useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { ACCOUNT_TYPES, editableRows, invalidCount, problemsByRow, USER_FIELDS, importError } from "../../utils/user-import.js";

/**
 * Users from a members sheet: download the template (ODS first, XLSX as an alternative), load the filled file, see and
 * correct every row, then import them all at once. Reading and checking write nothing; existing profiles are never
 * changed or merged; nobody gets a password from the file.
 */
export default function UserImportCard() {
    const { t } = useTranslation();
    const fileInput = useRef(null);
    const importKey = useRef(null);
    const [fileName, setFileName] = useState("");
    const [rows, setRows] = useState(null);
    const [problems, setProblems] = useState({});
    const [edited, setEdited] = useState(() => new Set());
    const [onlyProblems, setOnlyProblems] = useState(false);
    const [busy, setBusy] = useState(null);
    const [result, setResult] = useState(null);

    const invalid = invalidCount(problems);
    const shown = useMemo(() => (rows || []).filter((row) => !onlyProblems || edited.has(row.row)
        || Object.keys(problems[row.row] || {}).length > 0), [rows, onlyProblems, problems, edited]);

    const take = (report) => {
        setRows(editableRows(report));
        setProblems(problemsByRow(report));
        setEdited(new Set());
        importKey.current = crypto.randomUUID();
        return report;
    };

    const reset = () => {
        setRows(null);
        setProblems({});
        setEdited(new Set());
        setFileName("");
        setOnlyProblems(false);
        importKey.current = null;
        if (fileInput.current) fileInput.current.value = "";
    };

    const download = async (format) => {
        setBusy(format);
        try {
            await librepm.userImportTemplate(format);
        } catch (e) {
            toast.error(importError(t, "userImport", e));
        } finally {
            setBusy(null);
        }
    };

    const load = async (file) => {
        if (!file) return;
        setBusy("preview");
        setResult(null);
        try {
            const report = take(await librepm.userImportPreview(file));
            setFileName(file.name);
            const bad = report.invalid || 0;
            setOnlyProblems(bad > 0);
            if (report.rows.length === 0) toast.info(t("userImport.noRows"));
        } catch (e) {
            reset();
            toast.error(importError(t, "userImport", e));
        } finally {
            setBusy(null);
        }
    };

    const change = (rowNumber, field, value) => {
        setRows((current) => current.map((row) => (row.row === rowNumber ? { ...row, [field]: value } : row)));
        setEdited((current) => new Set(current).add(rowNumber));
    };

    const drop = (rowNumbers) => {
        const gone = new Set(rowNumbers);
        setRows((current) => current.filter((row) => !gone.has(row.row)));
        setProblems((current) => Object.fromEntries(Object.entries(current).filter(([row]) => !gone.has(Number(row)))));
        // A problem of a remaining row may have come from a row left out (a duplicate): those rows are checked again.
        const flagged = Object.entries(problems).filter(([, fields]) => Object.keys(fields).length > 0).map(([row]) => Number(row));
        setEdited((current) => new Set([...current, ...flagged].filter((row) => !gone.has(row))));
        importKey.current = crypto.randomUUID();
    };

    const recheck = async () => {
        setBusy("check");
        try {
            const report = take(await librepm.userImportCheck(rows));
            if (report.invalid === 0) toast.success(t("userImport.allValid"));
        } catch (e) {
            toast.error(importError(t, "userImport", e));
        } finally {
            setBusy(null);
        }
    };

    const submit = async () => {
        setBusy("import");
        try {
            const report = await librepm.userImportRows(rows, importKey.current);
            setResult(report);
            reset();
            toast.success(t("userImport.done", { count: report.imported }));
        } catch (e) {
            if (e?.status === 422 && e.data?.rows) {
                // Something changed meanwhile (a username or an email taken): nothing was written, the rows say why.
                take(e.data);
                setOnlyProblems(true);
                toast.warning(t("userImport.rejected"));
            } else {
                toast.error(importError(t, "userImport", e));
            }
        } finally {
            setBusy(null);
        }
    };

    const spinner = <span className="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>;

    return (
        <section className="card mb-4 user-import" aria-labelledby="user-import-title" data-testid="user-import">
            <div className="card-header">
                <h5 id="user-import-title" className="mb-0"><i className="bi bi-people me-2" aria-hidden="true"></i>{t("userImport.title")}</h5>
            </div>
            <div className="card-body user-import-body">
                <p className="small text-muted m-0">{t("userImport.intro")}</p>

                <ol className="user-import-steps">
                    <li>
                        <span className="user-import-step-title">{t("userImport.stepTemplate")}</span>
                        <div className="user-import-actions">
                            <button type="button" className="btn btn-sm btn-outline-primary" disabled={!!busy} onClick={() => download("ods")}>
                                {busy === "ods" ? spinner : <i className="bi bi-file-earmark-spreadsheet me-1" aria-hidden="true"></i>}
                                {t("userImport.templateOds")}
                            </button>
                            <button type="button" className="btn btn-sm btn-outline-secondary" disabled={!!busy} onClick={() => download("xlsx")}>
                                {busy === "xlsx" ? spinner : <i className="bi bi-file-earmark-excel me-1" aria-hidden="true"></i>}
                                {t("userImport.templateXlsx")}
                            </button>
                        </div>
                        <p className="small text-muted m-0">{t("userImport.templateHelp")}</p>
                    </li>
                    <li>
                        <label className="user-import-step-title" htmlFor="user-import-file">{t("userImport.stepFile")}</label>
                        <input id="user-import-file" ref={fileInput} type="file" className="form-control form-control-sm"
                            accept=".ods,.xlsx,.csv" disabled={!!busy} onChange={(e) => load(e.target.files?.[0])}
                            aria-describedby="user-import-file-help" data-testid="user-import-file" />
                        <p id="user-import-file-help" className="small text-muted m-0">{t("userImport.fileHelp")}</p>
                    </li>
                </ol>

                {busy === "preview" && <p className="m-0" role="status">{spinner}{t("userImport.reading")}</p>}

                {result && (
                    <div className="user-import-result" role="status" data-testid="user-import-result">
                        <p className="m-0"><strong>{t("userImport.done", { count: result.imported })}</strong></p>
                        <ul className="user-import-created">
                            {result.rows.map((row) => (
                                <li key={row.row}>
                                    <span className="user-import-mono">{row.username}</span> · {row.displayName}
                                    <span className="badge user-import-type">{t(`userImport.type.${row.accountType}`)}</span>
                                </li>
                            ))}
                        </ul>
                        <p className="small m-0">{t("userImport.doneHelp")}</p>
                    </div>
                )}

                {rows && (
                    <div className="user-import-preview" data-testid="user-import-preview">
                        <div className="user-import-summary" role="status">
                            <span className="user-import-file"><i className="bi bi-file-earmark-check me-1" aria-hidden="true"></i>{fileName}</span>
                            <span>{t("userImport.rowCount", { count: rows.length })}</span>
                            <span className={invalid > 0 ? "user-import-bad" : "user-import-good"}>
                                {invalid > 0 ? t("userImport.invalidCount", { count: invalid }) : t("userImport.noProblems")}
                            </span>
                            {edited.size > 0 && <span className="user-import-edited">{t("userImport.editedCount", { count: edited.size })}</span>}
                        </div>

                        {rows.length > 0 && (
                            <div className="form-check form-switch m-0">
                                <input className="form-check-input" type="checkbox" role="switch" id="user-import-only-problems"
                                    checked={onlyProblems} onChange={(e) => setOnlyProblems(e.target.checked)} />
                                <label className="form-check-label" htmlFor="user-import-only-problems">{t("userImport.onlyProblems")}</label>
                            </div>
                        )}

                        <ul className="user-import-rows">
                            {shown.map((row) => {
                                const rowProblems = problems[row.row] || {};
                                const bad = Object.keys(rowProblems).length > 0;
                                return (
                                    <li key={row.row} className={`user-import-row${bad ? " is-invalid" : ""}`} data-testid="user-import-row">
                                        <div className="user-import-row-head">
                                            <span className="user-import-row-number">{t("userImport.row", { number: row.row })}</span>
                                            {edited.has(row.row)
                                                ? <span className="badge user-import-badge-edited">{t("userImport.edited")}</span>
                                                : bad
                                                    ? <span className="badge user-import-badge-bad">{t("userImport.hasProblems")}</span>
                                                    : <span className="badge user-import-badge-good">{t("userImport.ready")}</span>}
                                            <button type="button" className="btn btn-sm btn-outline-danger ms-auto" onClick={() => drop([row.row])}
                                                disabled={!!busy} aria-label={t("userImport.removeRow", { number: row.row })}>
                                                <i className="bi bi-x-lg" aria-hidden="true"></i>
                                            </button>
                                        </div>
                                        <div className="user-import-fields">
                                            {USER_FIELDS.map((field) => {
                                                const id = `user-import-${row.row}-${field}`;
                                                const codes = rowProblems[field] || [];
                                                const describedBy = codes.length ? `${id}-error` : undefined;
                                                const common = {
                                                    id, value: row[field], disabled: !!busy, "aria-invalid": codes.length > 0 || undefined,
                                                    "aria-describedby": describedBy, onChange: (e) => change(row.row, field, e.target.value),
                                                };
                                                return (
                                                    <div key={field} className="user-import-field">
                                                        <label className="form-label" htmlFor={id}>{t(`userImport.field.${field}`)}</label>
                                                        {field === "active" ? (
                                                            <select className={`form-select form-select-sm${codes.length ? " is-invalid" : ""}`} {...common}>
                                                                {!["SI", "NO"].includes(row.active) && <option value={row.active}>{row.active || "—"}</option>}
                                                                <option value="SI">{t("userImport.yes")}</option>
                                                                <option value="NO">{t("userImport.no")}</option>
                                                            </select>
                                                        ) : field === "accountType" ? (
                                                            <select className={`form-select form-select-sm${codes.length ? " is-invalid" : ""}`} {...common}>
                                                                {!ACCOUNT_TYPES.includes(row.accountType) && <option value={row.accountType}>{row.accountType || "—"}</option>}
                                                                {ACCOUNT_TYPES.map((type) => <option key={type} value={type}>{t(`userImport.type.${type}`)}</option>)}
                                                            </select>
                                                        ) : (
                                                            <input className={`form-control form-control-sm${codes.length ? " is-invalid" : ""}`}
                                                                type={field === "email" ? "email" : "text"} {...common} />
                                                        )}
                                                        {codes.length > 0 && (
                                                            <p id={`${id}-error`} className="user-import-error">
                                                                {codes.map((code) => t(`userImport.error.${code}`, { defaultValue: t("userImport.error.generic") })).join(" ")}
                                                            </p>
                                                        )}
                                                    </div>
                                                );
                                            })}
                                        </div>
                                    </li>
                                );
                            })}
                        </ul>
                        {onlyProblems && shown.length === 0 && rows.length > 0 && <p className="user-import-empty">{t("userImport.noneToFix")}</p>}

                        <div className="user-import-actions">
                            {edited.size > 0 && (
                                <button type="button" className="btn btn-sm btn-outline-primary" onClick={recheck} disabled={!!busy || rows.length === 0}>
                                    {busy === "check" ? spinner : <i className="bi bi-check2-circle me-1" aria-hidden="true"></i>}
                                    {t("userImport.recheck")}
                                </button>
                            )}
                            {invalid > 0 && (
                                <button type="button" className="btn btn-sm btn-outline-danger" disabled={!!busy}
                                    onClick={() => drop(Object.entries(problems).filter(([, f]) => Object.keys(f).length > 0).map(([row]) => Number(row)))}>
                                    {t("userImport.dropInvalid", { count: invalid })}
                                </button>
                            )}
                            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={reset} disabled={busy === "import"}>
                                {t("Cancel")}
                            </button>
                            <button type="button" className="btn btn-sm btn-primary" onClick={submit} data-testid="user-import-submit"
                                disabled={!!busy || rows.length === 0 || invalid > 0 || edited.size > 0}>
                                {busy === "import" ? spinner : <i className="bi bi-person-plus me-1" aria-hidden="true"></i>}
                                {t("userImport.submit", { count: rows.length })}
                            </button>
                        </div>
                        {(invalid > 0 || edited.size > 0) && rows.length > 0 && (
                            <p className="small text-muted m-0">{t(edited.size > 0 ? "userImport.recheckHelp" : "userImport.fixHelp")}</p>
                        )}
                    </div>
                )}
            </div>
        </section>
    );
}

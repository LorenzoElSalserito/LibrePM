import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { importError } from "../../utils/user-import.js";
import { priorityLabel, statusLabel } from "../../utils/status-labels.js";
import { localeTag } from "../../utils/format.js";

/**
 * Work packages of OpenProject and issues of Jira into the current project. Loading the export runs a dry run that
 * writes nothing and shows what every row becomes and why; importing creates the tasks, parents first, all at once.
 */
export default function ExternalImportCard({ project, canWrite }) {
    const { t } = useTranslation();
    const fileInput = useRef(null);
    const importKey = useRef(null);
    const shown = useRef(project?.id);
    const [file, setFile] = useState(null);
    const [report, setReport] = useState(null);
    const [busy, setBusy] = useState(null);
    const [result, setResult] = useState(null);

    // Another project: what was loaded for the previous one is never imported into it.
    useEffect(() => {
        shown.current = project?.id;
        setFile(null);
        setReport(null);
        setResult(null);
        importKey.current = null;
    }, [project?.id]);

    if (!project || !canWrite) return null;

    const reset = () => {
        setFile(null);
        setReport(null);
        importKey.current = null;
        if (fileInput.current) fileInput.current.value = "";
    };

    const load = async (chosen) => {
        if (!chosen) return;
        setBusy("preview");
        setResult(null);
        try {
            const target = project.id;
            const preview = await librepm.externalImportPreview(target, chosen);
            if (shown.current !== target) return; // the project changed while the file was read
            setReport(preview);
            setFile(chosen);
            importKey.current = crypto.randomUUID();
        } catch (e) {
            reset();
            toast.error(importError(t, "externalImport", e));
        } finally {
            setBusy(null);
        }
    };

    const submit = async () => {
        setBusy("import");
        try {
            const done = await librepm.externalImport(project.id, file, importKey.current);
            setResult(done);
            reset();
            toast.success(t("externalImport.done", { count: done.imported }));
        } catch (e) {
            toast.error(importError(t, "externalImport", e));
        } finally {
            setBusy(null);
        }
    };

    const date = (value) => (value ? new Date(`${value}T00:00:00`).toLocaleDateString(localeTag()) : null);
    const spinner = <span className="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>;

    return (
        <section className="card mb-4 user-import" aria-labelledby="external-import-title" data-testid="external-import">
            <div className="card-header">
                <h5 id="external-import-title" className="mb-0">
                    <i className="bi bi-box-arrow-in-down me-2" aria-hidden="true"></i>{t("externalImport.title")}
                </h5>
            </div>
            <div className="card-body user-import-body">
                <p className="small text-muted m-0">{t("externalImport.intro", { name: project.name })}</p>
                <div className="user-import-field">
                    <label className="form-label" htmlFor="external-import-file">{t("externalImport.file")}</label>
                    <input id="external-import-file" ref={fileInput} type="file" className="form-control form-control-sm"
                        accept=".csv,.xlsx" disabled={!!busy} onChange={(e) => load(e.target.files?.[0])}
                        aria-describedby="external-import-file-help" />
                    <p id="external-import-file-help" className="small text-muted m-0">{t("externalImport.fileHelp")}</p>
                </div>
                {busy === "preview" && <p className="m-0" role="status">{spinner}{t("userImport.reading")}</p>}

                {result && (
                    <div className="user-import-result" role="status" data-testid="external-import-result">
                        <p className="m-0"><strong>{t("externalImport.done", { count: result.imported })}</strong></p>
                        {result.skip > 0 && <p className="small m-0">{t("externalImport.skipCount", { count: result.skip })}</p>}
                    </div>
                )}

                {report && (
                    <div className="user-import-preview" data-testid="external-import-preview">
                        <div className="user-import-summary" role="status">
                            <span className="user-import-file">
                                <i className="bi bi-file-earmark-check me-1" aria-hidden="true"></i>
                                {t("externalImport.from", { source: t(`externalImport.source.${report.source}`), file: file?.name })}
                            </span>
                            <span className="user-import-good">{t("externalImport.createCount", { count: report.create })}</span>
                            {report.skip > 0 && <span className="user-import-bad">{t("externalImport.skipCount", { count: report.skip })}</span>}
                            {report.warnings > 0 && <span className="user-import-edited">{t("externalImport.warningCount", { count: report.warnings })}</span>}
                        </div>
                        <p className="small text-muted m-0">{t("externalImport.dryRun")}</p>
                        <ul className="user-import-rows">
                            {report.rows.map((row) => (
                                <li key={row.row} className={`user-import-row${row.skipped ? " is-invalid" : ""}`} data-testid="external-import-row">
                                    <div className="user-import-row-head">
                                        <span className="user-import-row-number">{t("userImport.row", { number: row.row })}</span>
                                        {row.sourceId && <span className="user-import-mono">{row.sourceId}</span>}
                                        <span className="external-import-title">{row.title || "—"}</span>
                                        {row.skipped
                                            ? <span className="badge user-import-badge-bad">{t("externalImport.skipped")}</span>
                                            : <span className="badge user-import-badge-good">{t("externalImport.willCreate")}</span>}
                                    </div>
                                    {!row.skipped && (
                                        <p className="external-import-meta">
                                            <span>{t(row.type)}</span>
                                            <span>{statusLabel(t, row.status)}</span>
                                            {row.priority && <span>{priorityLabel(t, row.priority)}</span>}
                                            {row.parent && <span>{t("externalImport.under", { parent: row.parent })}</span>}
                                            {(row.start || row.finish) && <span>{[date(row.start), date(row.finish)].filter(Boolean).join(" → ")}</span>}
                                            {row.estimateHours != null && <span>{t("externalImport.hours", { count: row.estimateHours })}</span>}
                                            {row.assigneeId && <span><i className="bi bi-person me-1" aria-hidden="true"></i>{row.assignee}</span>}
                                        </p>
                                    )}
                                    {row.warnings.length > 0 && (
                                        <ul className="external-import-warnings">
                                            {row.warnings.map((code) => (
                                                <li key={code}>{t(`externalImport.warning.${code}`, { assignee: row.assignee, defaultValue: code })}</li>
                                            ))}
                                        </ul>
                                    )}
                                </li>
                            ))}
                        </ul>
                        <div className="user-import-actions">
                            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={reset} disabled={busy === "import"}>
                                {t("Cancel")}
                            </button>
                            <button type="button" className="btn btn-sm btn-primary" onClick={submit} disabled={!!busy || report.create === 0}
                                data-testid="external-import-submit">
                                {busy === "import" ? spinner : <i className="bi bi-download me-1" aria-hidden="true"></i>}
                                {t("externalImport.submit", { count: report.create })}
                            </button>
                        </div>
                    </div>
                )}
            </div>
        </section>
    );
}

import { useCallback, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { importError } from "../../utils/user-import.js";
import { labelOnly } from "../../utils/format.js";
import { orEmpty } from "../../utils/load-failed.js";

const LONG_FIELDS = new Set(["description", "notes"]);

/**
 * The workspace as a package (ZIP with a manifest of counts and checksums), and the guided recovery after an import:
 * every difference between the file and what was saved is shown one at a time, with the value of the file ready to
 * correct. A correction is confirmed only after a new check; «Later» leaves the case open for another time.
 */
export default function WorkspacePackageCard() {
    const { t } = useTranslation();
    const fileInput = useRef(null);
    // One key per file until it is imported: choosing the same file again after an uncertain outcome (a network
    // error) returns the first result instead of importing twice; after a success it imports a new copy.
    const importKeys = useRef(new Map());
    const [busy, setBusy] = useState(null);
    const [result, setResult] = useState(null);
    const [cases, setCases] = useState([]);
    const [index, setIndex] = useState(0);
    const [paused, setPaused] = useState(false);
    const [value, setValue] = useState("");

    const current = paused ? null : cases[index] || null;

    const loadCases = useCallback(async () => {
        try {
            const open = await librepm.importRecoveryCases();
            setCases(open || []);
            setIndex(0);
        } catch (e) {
            console.error("[ImportRecovery] cases not loaded", e);
            orEmpty()(e);
        }
    }, []);

    useEffect(() => { loadCases(); }, [loadCases]);
    useEffect(() => { setValue(current?.expected ?? ""); }, [current?.id, current?.expected]);

    const exportPackage = async () => {
        setBusy("export");
        try {
            await librepm.workspacePackageExport();
            toast.success(t("workspacePackage.exported"));
        } catch (e) {
            toast.error(importError(t, "workspacePackage", e));
        } finally {
            setBusy(null);
        }
    };

    const importPackage = async (file) => {
        if (!file) return;
        setBusy("import");
        setResult(null);
        const identity = `${file.name}|${file.size}|${file.lastModified}`;
        if (!importKeys.current.has(identity)) importKeys.current.set(identity, crypto.randomUUID());
        try {
            const done = await librepm.workspacePackageImport(file, importKeys.current.get(identity));
            importKeys.current.delete(identity);
            setResult(done);
            setPaused(false);
            await loadCases();
        } catch (e) {
            toast.error(importError(t, "workspacePackage", e));
        } finally {
            setBusy(null);
            if (fileInput.current) fileInput.current.value = "";
        }
    };

    const later = () => {
        if (index + 1 < cases.length) setIndex(index + 1);
        else setPaused(true);
    };

    const confirm = async (event) => {
        event.preventDefault();
        setBusy("resolve");
        try {
            await librepm.importRecoveryResolve(current.id, value, current.actual);
            toast.success(t("importRecovery.resolved"));
            const rest = cases.filter((c) => c.id !== current.id);
            setCases(rest);
            if (index >= rest.length) setIndex(0);
        } catch (e) {
            toast.error(importError(t, "importRecovery", e));
            if (e?.message === "RECOVERY_CHANGED" || e?.message === "RECOVERY_OBSOLETE") await loadCases();
        } finally {
            setBusy(null);
        }
    };

    const spinner = <span className="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>;
    const tooLong = current ? value.trim().length > current.limit : false;
    const required = current && !LONG_FIELDS.has(current.field);
    const empty = required && value.trim() === "";
    const fieldId = "import-recovery-value";

    return (
        <section className="card mb-4 user-import" aria-labelledby="workspace-package-title" data-testid="workspace-package">
            <div className="card-header">
                <h5 id="workspace-package-title" className="mb-0"><i className="bi bi-box-seam me-2" aria-hidden="true"></i>{t("workspacePackage.title")}</h5>
            </div>
            <div className="card-body user-import-body">
                <p className="small text-muted m-0">{t("workspacePackage.intro")}</p>
                <div className="workspace-package-steps">
                    <div className="user-import-field">
                        <span className="form-label">{t("workspacePackage.exportLabel")}</span>
                        <div>
                            <button type="button" className="btn btn-sm btn-outline-primary" onClick={exportPackage} disabled={!!busy}
                                data-testid="workspace-package-export">
                                {busy === "export" ? spinner : <i className="bi bi-box-arrow-down me-1" aria-hidden="true"></i>}
                                {t("workspacePackage.export")}
                            </button>
                        </div>
                    </div>
                    <div className="user-import-field">
                        <label className="form-label" htmlFor="workspace-package-file">{t("workspacePackage.import")}</label>
                        <input id="workspace-package-file" ref={fileInput} type="file" className="form-control form-control-sm"
                            accept=".zip,application/zip" disabled={!!busy} onChange={(e) => importPackage(e.target.files?.[0])}
                            aria-describedby="workspace-package-file-help" data-testid="workspace-package-file" />
                        <p id="workspace-package-file-help" className="small text-muted m-0">{t("workspacePackage.importHelp")}</p>
                    </div>
                </div>
                {busy === "import" && <p className="m-0" role="status">{spinner}{t("workspacePackage.checking")}</p>}

                {result && (
                    <div className="user-import-result" role="status" data-testid="workspace-package-result">
                        <p className="m-0"><strong>{t("workspacePackage.imported", {
                            projects: t("workspacePackage.projects", { count: result.summary.projects }),
                            tasks: t("workspacePackage.tasks", { count: result.summary.tasks }),
                        })}</strong></p>
                        <p className="small m-0">{result.recoveryCases > 0
                            ? t("workspacePackage.differences", { count: result.recoveryCases })
                            : t("workspacePackage.faithful")}</p>
                    </div>
                )}

                {cases.length > 0 && (
                    <div className="import-recovery" aria-labelledby="import-recovery-title" role="region" data-testid="import-recovery">
                        <div className="import-recovery-head">
                            <h6 id="import-recovery-title" className="m-0">
                                <i className="bi bi-clipboard-check me-2" aria-hidden="true"></i>{t("importRecovery.title")}
                            </h6>
                            <span className="badge user-import-badge-bad">{t("importRecovery.open", { count: cases.length })}</span>
                        </div>
                        {current ? (
                            <form className="import-recovery-case" onSubmit={confirm} data-testid="import-recovery-case">
                                <p className="small text-muted m-0">
                                    {t("importRecovery.position", { n: index + 1, total: cases.length })}
                                </p>
                                <p className="m-0 import-recovery-entity" title={current.entityName}>
                                    <i className={`bi ${current.entityType === "PROJECT" ? "bi-folder2" : "bi-check2-square"} me-1`} aria-hidden="true"></i>
                                    <strong>{current.entityName}</strong>
                                    {current.entityType === "TASK" && current.projectName && (
                                        <span className="text-muted"> · {current.projectName}</span>
                                    )}
                                </p>
                                <p className="m-0">{labelOnly(t(`importRecovery.field.${current.entityType}_${current.field}`))} {t(`importRecovery.why.${current.field === "tag" ? "tag" : "text"}`)}</p>
                                <dl className="import-recovery-values">
                                    <div>
                                        <dt>{t("importRecovery.inFile")}</dt>
                                        <dd className="import-recovery-value">{current.expected}</dd>
                                    </div>
                                    <div>
                                        <dt>{t("importRecovery.saved")}</dt>
                                        <dd className="import-recovery-value">{current.actual ?? <em>{t("importRecovery.none")}</em>}</dd>
                                    </div>
                                </dl>
                                <div className="user-import-field">
                                    <label className="form-label" htmlFor={fieldId}>{t("importRecovery.correct")}</label>
                                    {LONG_FIELDS.has(current.field) ? (
                                        <textarea id={fieldId} className="form-control form-control-sm" rows={4} value={value}
                                            onChange={(e) => setValue(e.target.value)} aria-invalid={tooLong}
                                            aria-describedby="import-recovery-count" />
                                    ) : (
                                        <input id={fieldId} className="form-control form-control-sm" value={value}
                                            onChange={(e) => setValue(e.target.value)} aria-invalid={tooLong || empty}
                                            aria-describedby="import-recovery-count" />
                                    )}
                                    <p id="import-recovery-count" className={`small m-0 ${tooLong ? "user-import-error" : "text-muted"}`}>
                                        {t("importRecovery.count", { length: value.trim().length, limit: current.limit })}
                                        {tooLong && ` ${t("importRecovery.shorten")}`}
                                    </p>
                                </div>
                                <div className="user-import-actions">
                                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={later} disabled={busy === "resolve"}
                                        data-testid="import-recovery-later">
                                        {t("importRecovery.later")}
                                    </button>
                                    <button type="submit" className="btn btn-sm btn-primary" disabled={!!busy || tooLong || empty}
                                        data-testid="import-recovery-confirm">
                                        {busy === "resolve" ? spinner : <i className="bi bi-check2-circle me-1" aria-hidden="true"></i>}
                                        {t("importRecovery.confirm")}
                                    </button>
                                </div>
                            </form>
                        ) : (
                            <div className="import-recovery-paused">
                                <p className="small m-0">{t("importRecovery.paused")}</p>
                                <button type="button" className="btn btn-sm btn-outline-primary" data-testid="import-recovery-resume"
                                    onClick={() => { setIndex(0); setPaused(false); }}>
                                    {t("importRecovery.resume")}
                                </button>
                            </div>
                        )}
                    </div>
                )}
            </div>
        </section>
    );
}

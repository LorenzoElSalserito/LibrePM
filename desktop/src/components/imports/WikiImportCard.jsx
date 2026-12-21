import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { importError } from "../../utils/user-import.js";

/**
 * Markdown pages into the wiki of the current project: one file, or a ZIP whose folders become the tree. Loading the
 * file runs a dry run that writes nothing and shows the pages and what is left out; importing creates them all at once.
 */
export default function WikiImportCard({ project, canWrite }) {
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
            const preview = await librepm.wikiImportPreview(target, chosen);
            if (shown.current !== target) return; // the project changed while the file was read
            setReport(preview);
            setFile(chosen);
            importKey.current = crypto.randomUUID();
        } catch (e) {
            reset();
            toast.error(importError(t, "wikiImport", e));
        } finally {
            setBusy(null);
        }
    };

    const submit = async () => {
        setBusy("import");
        try {
            const done = await librepm.wikiImport(project.id, file, importKey.current);
            setResult(done);
            reset();
            toast.success(t("wikiImport.done", { count: done.imported }));
        } catch (e) {
            toast.error(importError(t, "wikiImport", e));
        } finally {
            setBusy(null);
        }
    };

    const depth = (page) => (page.skipped ? 0 : page.path.split("/").length - 1);
    const spinner = <span className="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>;

    return (
        <section className="card mb-4 user-import" aria-labelledby="wiki-import-title" data-testid="wiki-import">
            <div className="card-header">
                <h5 id="wiki-import-title" className="mb-0"><i className="bi bi-markdown me-2" aria-hidden="true"></i>{t("wikiImport.title")}</h5>
            </div>
            <div className="card-body user-import-body">
                <p className="small text-muted m-0">{t("wikiImport.intro", { name: project.name })}</p>
                <div className="user-import-field">
                    <label className="form-label" htmlFor="wiki-import-file">{t("wikiImport.file")}</label>
                    <input id="wiki-import-file" ref={fileInput} type="file" className="form-control form-control-sm"
                        accept=".md,.markdown,.zip" disabled={!!busy} onChange={(e) => load(e.target.files?.[0])}
                        aria-describedby="wiki-import-file-help" />
                    <p id="wiki-import-file-help" className="small text-muted m-0">{t("wikiImport.fileHelp")}</p>
                </div>
                {busy === "preview" && <p className="m-0" role="status">{spinner}{t("userImport.reading")}</p>}

                {result && (
                    <div className="user-import-result" role="status" data-testid="wiki-import-result">
                        <p className="m-0"><strong>{t("wikiImport.done", { count: result.imported })}</strong></p>
                        <p className="small m-0">{t("wikiImport.doneHelp")}</p>
                    </div>
                )}

                {report && (
                    <div className="user-import-preview" data-testid="wiki-import-preview">
                        <div className="user-import-summary" role="status">
                            <span className="user-import-file"><i className="bi bi-file-earmark-zip me-1" aria-hidden="true"></i>{file?.name}</span>
                            <span className="user-import-good">{t("wikiImport.createCount", { count: report.create })}</span>
                            {report.skip > 0 && <span className="user-import-bad">{t("wikiImport.skipCount", { count: report.skip })}</span>}
                        </div>
                        <p className="small text-muted m-0">{t("externalImport.dryRun")}</p>
                        <ul className="user-import-rows wiki-import-tree">
                            {report.pages.map((page) => (
                                <li key={page.path} className={`user-import-row${page.skipped ? " is-invalid" : ""}`}
                                    style={{ "--wiki-depth": depth(page) }} data-testid="wiki-import-page">
                                    <div className="user-import-row-head">
                                        <i className={`bi ${page.folder ? "bi-folder2" : "bi-file-earmark-text"}`} aria-hidden="true"></i>
                                        <span className="external-import-title">{page.title}</span>
                                        <span className="user-import-mono wiki-import-path">{page.path}</span>
                                        {page.skipped
                                            ? <span className="badge user-import-badge-bad">{t("wikiImport.left")}</span>
                                            : page.folder && <span className="badge user-import-type">{t("wikiImport.folder")}</span>}
                                    </div>
                                    {page.warnings.length > 0 && (
                                        <ul className="external-import-warnings">
                                            {page.warnings.map((code) => <li key={code}>{t(`wikiImport.warning.${code}`, { defaultValue: code })}</li>)}
                                        </ul>
                                    )}
                                </li>
                            ))}
                        </ul>
                        <div className="user-import-actions">
                            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={reset} disabled={busy === "import"}>
                                {t("Cancel")}
                            </button>
                            <button type="button" className="btn btn-sm btn-primary" onClick={submit} disabled={!!busy || report.create === 0}>
                                {busy === "import" ? spinner : <i className="bi bi-download me-1" aria-hidden="true"></i>}
                                {t("wikiImport.submit", { count: report.create })}
                            </button>
                        </div>
                    </div>
                )}
            </div>
        </section>
    );
}

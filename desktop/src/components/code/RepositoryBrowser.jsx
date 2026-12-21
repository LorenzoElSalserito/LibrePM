import { useCallback, useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { codeError } from "../../utils/code.js";
import { localeTag } from "../../utils/format.js";

/**
 * A local repository, read only: pick a branch (or the current one), then its newest commits or its files. Nothing
 * here writes to the repository.
 */
export default function RepositoryBrowser({ projectId, repository }) {
    const { t } = useTranslation();
    const id = useId();
    const [branches, setBranches] = useState([]);
    const [ref, setRef] = useState("");
    const [view, setView] = useState("commits");
    const [commits, setCommits] = useState(null);
    const [path, setPath] = useState("");
    const [entries, setEntries] = useState(null);
    const [file, setFile] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        librepm.codeBranches(projectId, repository.id).then(setBranches).catch((e) => setError(codeError(t, e)));
    }, [projectId, repository.id, t]);

    const load = useCallback(async () => {
        setError("");
        try {
            if (view === "commits") setCommits(await librepm.codeCommits(projectId, repository.id, ref || null, 50));
            else setEntries(await librepm.codeTree(projectId, repository.id, ref || null, path));
        } catch (e) {
            setError(codeError(t, e));
        }
    }, [view, projectId, repository.id, ref, path, t]);
    useEffect(() => { load(); }, [load]);

    const open = async (entry) => {
        if (entry.type === "dir") { setFile(null); setPath(entry.path); return; }
        if (entry.type !== "file") return;
        try {
            setFile(await librepm.codeFile(projectId, repository.id, ref || null, entry.path));
        } catch (e) {
            setError(codeError(t, e));
        }
    };
    const crumbs = path ? path.split("/") : [];
    const date = (value) => (value ? new Date(value).toLocaleString(localeTag(), { dateStyle: "medium", timeStyle: "short" }) : "");

    return (
        <div className="code-browser" data-testid="code-browser">
            <div className="code-browser-bar">
                <div>
                    <label className="form-label" htmlFor={`${id}-ref`}>{t("code.branch")}</label>
                    <select id={`${id}-ref`} className="form-select form-select-sm" value={ref}
                        onChange={(e) => { setRef(e.target.value); setPath(""); setFile(null); }}>
                        <option value="">{t("code.currentBranch")}</option>
                        {branches.map((b) => <option key={b.name} value={b.name}>{b.name}</option>)}
                    </select>
                </div>
                <div className="btn-group btn-group-sm" role="group" aria-label={t("code.view")}>
                    <button type="button" className={`btn ${view === "commits" ? "btn-primary" : "btn-outline-primary"}`}
                        aria-pressed={view === "commits"} onClick={() => setView("commits")}>
                        <i className="bi bi-clock-history me-1" aria-hidden="true"></i>{t("code.commits")}
                    </button>
                    <button type="button" className={`btn ${view === "files" ? "btn-primary" : "btn-outline-primary"}`}
                        aria-pressed={view === "files"} onClick={() => { setView("files"); setFile(null); }}>
                        <i className="bi bi-folder2 me-1" aria-hidden="true"></i>{t("code.files")}
                    </button>
                </div>
            </div>

            {error && <p className="code-browser-error" role="alert">{error}</p>}

            {view === "commits" && commits && (
                commits.length === 0 ? <p className="text-muted small m-0">{t("code.noCommits")}</p> : (
                    <ol className="code-commits" aria-label={t("code.commits")}>
                        {commits.map((c) => (
                            <li key={c.hash} className="code-commit">
                                <code className="code-hash">{c.hash.slice(0, 7)}</code>
                                <span className="code-commit-subject">{c.subject}</span>
                                <span className="code-commit-meta">{c.author} · <time dateTime={c.date}>{date(c.date)}</time></span>
                            </li>
                        ))}
                    </ol>
                )
            )}

            {view === "files" && (
                <>
                    <nav aria-label={t("code.path")}>
                        <ol className="code-crumbs">
                            <li>
                                <button type="button" className="btn btn-link btn-sm p-0" onClick={() => { setPath(""); setFile(null); }}
                                    aria-current={!path && !file ? "location" : undefined}>{repository.name}</button>
                            </li>
                            {crumbs.map((part, i) => {
                                const target = crumbs.slice(0, i + 1).join("/");
                                return (
                                    <li key={target}>
                                        <button type="button" className="btn btn-link btn-sm p-0" onClick={() => { setPath(target); setFile(null); }}
                                            aria-current={target === path && !file ? "location" : undefined}>{part}</button>
                                    </li>
                                );
                            })}
                        </ol>
                    </nav>
                    {file ? (
                        <div className="code-file">
                            <div className="code-file-head">
                                <span className="code-file-name">{file.path}</span>
                                <button type="button" className="btn btn-outline-secondary btn-sm" onClick={() => setFile(null)}>
                                    <i className="bi bi-arrow-left me-1" aria-hidden="true"></i>{t("code.backToFolder")}
                                </button>
                            </div>
                            {file.binary ? <p className="text-muted small m-0">{t("code.binary")}</p> : (
                                <pre className="code-file-text" tabIndex={0} aria-label={file.path}>{file.text}</pre>
                            )}
                            {file.truncated && <p className="text-muted small m-0">{t("code.truncated")}</p>}
                        </div>
                    ) : entries && (
                        entries.length === 0 ? <p className="text-muted small m-0">{t("code.emptyFolder")}</p> : (
                            <ul className="code-entries" aria-label={t("code.files")}>
                                {entries.map((entry) => (
                                    <li key={entry.path}>
                                        <button type="button" className="code-entry" onClick={() => open(entry)} disabled={entry.type === "submodule"}>
                                            <i className={`bi ${entry.type === "dir" ? "bi-folder" : entry.type === "submodule" ? "bi-box" : "bi-file-earmark-text"}`} aria-hidden="true"></i>
                                            <span>{entry.name}</span>
                                        </button>
                                    </li>
                                ))}
                            </ul>
                        )
                    )}
                </>
            )}
        </div>
    );
}

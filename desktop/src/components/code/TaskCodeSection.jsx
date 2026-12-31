import { useCallback, useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { codeError, linkLabel, proposesDone, sortLinks } from "../../utils/code.js";
import { localeTag } from "../../utils/format.js";

const KIND_ICONS = { PULL_REQUEST: "bi-sign-merge-left", MERGE_REQUEST: "bi-sign-merge-left", BRANCH: "bi-signpost-split", COMMIT: "bi-git" };

/**
 * A task's development: the branch name to create (it links itself to the task), and the commits, branches and pull
 * or merge requests that name the task. A merged request asks whether the task is done; nothing closes it alone.
 */
export default function TaskCodeSection({ projectId, taskId, done, canComplete, onComplete }) {
    const { t } = useTranslation();
    const id = useId();
    const [code, setCode] = useState(null);
    const [error, setError] = useState("");

    const load = useCallback(async () => {
        try {
            setCode(await librepm.taskCode(projectId, taskId));
        } catch (e) {
            setError(codeError(t, e));
        }
    }, [projectId, taskId, t]);
    useEffect(() => { load(); }, [load]);

    const copy = async () => {
        try {
            await navigator.clipboard.writeText(code.branchName);
            toast.success(t("Copied to clipboard"));
        } catch {
            toast.error(t("Copy failed"));
        }
    };

    if (error) return <p className="text-danger" role="alert">{error}</p>;
    if (!code) return <p className="text-muted">{t("Loading...")}</p>;
    const links = sortLinks(code.links);
    const merged = links.find((l) => l.state === "MERGED" && (l.kind === "PULL_REQUEST" || l.kind === "MERGE_REQUEST"));

    return (
        <div className="task-code" data-testid="task-code">
            {code.branchName && (
                <div>
                    <label className="form-label" htmlFor={`${id}-branch`}>{t("code.branchName")}</label>
                    <div className="input-group">
                        <input id={`${id}-branch`} className="form-control code-mono" value={code.branchName} readOnly
                            onFocus={(e) => e.target.select()} aria-describedby={`${id}-branch-help`} />
                        <button type="button" className="btn btn-outline-secondary" onClick={copy}>
                            <i className="bi bi-clipboard me-1" aria-hidden="true"></i>{t("Copy")}
                        </button>
                    </div>
                    <p id={`${id}-branch-help`} className="form-text">{t("code.branchHelp")}</p>
                </div>
            )}

            {proposesDone(links) && !done && (
                <div className="task-code-proposal" role="status">
                    <i className="bi bi-check2-circle" aria-hidden="true"></i>
                    <p className="m-0">{t("code.mergedQuestion", { request: linkLabel(t, merged) })}</p>
                    {canComplete && (
                        <button type="button" className="btn btn-sm btn-outline-primary" onClick={onComplete}>{t("code.markDone")}</button>
                    )}
                </div>
            )}

            {links.length === 0 ? (
                <p className="code-empty">{t("code.noLinks")}</p>
            ) : (
                <ul className="task-code-links" aria-label={t("code.linked")}>
                    {links.map((link) => (
                        <li key={link.id} className="task-code-link" data-testid="task-code-link">
                            <i className={`bi ${KIND_ICONS[link.kind]}`} aria-hidden="true"></i>
                            <div className="task-code-link-main">
                                <span className="task-code-link-title">
                                    {link.url
                                        ? <a href={link.url} target="_blank" rel="noreferrer noopener">{linkLabel(t, link)}</a>
                                        : <span className="code-mono">{linkLabel(t, link)}</span>}
                                    {link.title && link.kind !== "BRANCH" && <span>{link.title}</span>}
                                </span>
                                <span className="task-code-link-meta">
                                    {[link.repository, link.author, link.occurredAt && new Date(link.occurredAt).toLocaleString(localeTag())]
                                        .filter(Boolean).join(" · ")}
                                </span>
                            </div>
                            {link.state && <span className={`code-state code-state-${link.state.toLowerCase()}`}>{t(`code.state.${link.state}`)}</span>}
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
}

import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { codeError, REPOSITORY_KINDS, webhookUrl } from "../../utils/code.js";
import { localeTag, labelled } from "../../utils/format.js";
import RepositoryForm from "./RepositoryForm.jsx";
import RepositoryBrowser from "./RepositoryBrowser.jsx";

/**
 * The code repositories of the current project: a local Git folder (read only), a GitHub repository or a GitLab
 * project. Commits, branches and pull or merge requests that name a task («#12», «LP#12», branch «lp-12-…») show in
 * that task. Changing the list needs the right to change the project.
 */
export default function CodeRepositoriesCard({ project, canWrite }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [repositories, setRepositories] = useState(null);
    const [adding, setAdding] = useState(false);
    const [editing, setEditing] = useState(null);
    const [browsing, setBrowsing] = useState(null);
    const [busy, setBusy] = useState(null);
    const [secret, setSecret] = useState(null);

    const load = useCallback(async () => {
        if (!project) return;
        try {
            setRepositories(await librepm.codeRepositories(project.id));
        } catch (e) {
            toast.error(codeError(t, e));
        }
    }, [project, t]);
    useEffect(() => { setRepositories(null); setAdding(false); setEditing(null); setBrowsing(null); setSecret(null); load(); }, [load]);

    const save = async (data, repository) => {
        setBusy(repository?.id || "new");
        try {
            const saved = repository
                ? await librepm.codeRepositoryUpdate(project.id, repository.id, data)
                : await librepm.codeRepositoryCreate(project.id, data);
            if (saved.webhookSecret) setSecret({ name: saved.name, secret: saved.webhookSecret, url: webhookUrl(librepm.getApiUrl(), saved.webhookPath) });
            setAdding(false);
            setEditing(null);
            toast.success(repository ? t("code.saved") : t("code.added", { name: saved.name }));
            await load();
        } catch (e) {
            toast.error(codeError(t, e));
        } finally {
            setBusy(null);
        }
    };

    const remove = async (repository) => {
        const ok = await modal.confirm({ title: t("code.removeTitle", { name: repository.name }), message: t("code.removeMessage"),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.codeRepositoryDelete(project.id, repository.id);
            toast.success(t("code.removed", { name: repository.name }));
            await load();
        } catch (e) {
            toast.error(codeError(t, e));
        }
    };

    const sync = async (repository) => {
        setBusy(repository.id);
        try {
            if (repository.kind === "LOCAL") {
                const result = await librepm.codeRepositoryScan(project.id, repository.id);
                toast.success(t("code.scanned", { commits: result.commits, count: result.links }));
            } else {
                const result = await librepm.codeRepositoryRefresh(project.id, repository.id);
                toast.success(t("code.refreshed", { count: result.links }));
            }
            await load();
        } catch (e) {
            toast.error(codeError(t, e));
        } finally {
            setBusy(null);
        }
    };

    const copy = async (text) => {
        try {
            await navigator.clipboard.writeText(text);
            toast.success(t("Copied to clipboard"));
        } catch {
            toast.error(t("Copy failed"));
        }
    };

    return (
        <section className="card mb-4 code-repos" aria-labelledby="code-repos-title" data-testid="code-repositories">
            <div className="card-header code-repos-head">
                <h5 id="code-repos-title" className="mb-0"><i className="bi bi-git me-2" aria-hidden="true"></i>{t("code.title")}</h5>
                {project && canWrite && !adding && (
                    <button type="button" className="btn btn-sm btn-primary" onClick={() => { setAdding(true); setEditing(null); }}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("code.add")}
                    </button>
                )}
            </div>
            <div className="card-body code-repos-body">
                {!project ? <p className="text-muted m-0">{t("code.selectProject")}</p> : (
                    <>
                        <p className="small text-muted m-0">{t("code.intro")}</p>
                        {adding && <RepositoryForm busy={busy === "new"} onSubmit={(data) => save(data)} onCancel={() => setAdding(false)} />}

                        {secret && (
                            <div className="code-secret" role="status" data-testid="code-secret">
                                <p className="m-0"><strong>{t("code.secretTitle", { name: secret.name })}</strong></p>
                                <p className="small m-0">{t("code.secretHelp")}</p>
                                {[["code.webhookUrl", secret.url], ["code.secret", secret.secret]].map(([label, value]) => (
                                    <div className="input-group input-group-sm" key={label}>
                                        <span className="input-group-text">{t(label)}</span>
                                        <input className="form-control code-mono" value={value} readOnly aria-label={t(label)}
                                            onFocus={(e) => e.target.select()} />
                                        <button type="button" className="btn btn-outline-secondary" onClick={() => copy(value)}
                                            aria-label={labelled(t("Copy"), t(label))}>
                                            <i className="bi bi-clipboard" aria-hidden="true"></i>
                                        </button>
                                    </div>
                                ))}
                                <button type="button" className="btn btn-sm btn-outline-primary align-self-start" onClick={() => setSecret(null)}>
                                    {t("code.secretDone")}
                                </button>
                            </div>
                        )}

                        {repositories && repositories.length === 0 && !adding && (
                            <p className="code-empty">{t("code.none")}</p>
                        )}
                        {repositories && repositories.length > 0 && (
                            <ul className="code-repo-list">
                                {repositories.map((r) => {
                                    const kind = REPOSITORY_KINDS[r.kind];
                                    const where = r.kind === "LOCAL" ? r.localPath : r.remotePath;
                                    return (
                                        <li key={r.id} className="code-repo" data-testid="code-repo">
                                            <div className="code-repo-head">
                                                <i className={`bi ${kind.icon} code-repo-icon`} aria-hidden="true"></i>
                                                <div className="code-repo-main">
                                                    <h6 className="code-repo-name">{r.name}</h6>
                                                    <p className="code-repo-where">
                                                        <span>{t(kind.label)}</span>
                                                        {r.webUrl
                                                            ? <a href={r.webUrl} target="_blank" rel="noreferrer noopener">{where}</a>
                                                            : <span className="code-mono">{where}</span>}
                                                    </p>
                                                    <p className="code-repo-meta">
                                                        <span>{t("code.linkCount", { count: r.links })}</span>
                                                        {r.lastSyncedAt && <span>{t("code.lastSync", { when: new Date(r.lastSyncedAt).toLocaleString(localeTag()) })}</span>}
                                                        {r.webhookEnabled && <span><i className="bi bi-broadcast me-1" aria-hidden="true"></i>{t("code.webhookOn")}</span>}
                                                        {r.hasToken && <span><i className="bi bi-key me-1" aria-hidden="true"></i>{t("code.tokenOn")}</span>}
                                                    </p>
                                                    {!r.available && <p className="code-repo-warning">{t("code.unavailable")}</p>}
                                                </div>
                                                <div className="code-repo-actions">
                                                    {r.kind === "LOCAL" && r.available && (
                                                        <button type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={browsing === r.id}
                                                            onClick={() => setBrowsing(browsing === r.id ? null : r.id)}>
                                                            <i className="bi bi-eye me-1" aria-hidden="true"></i>{t("code.browse")}
                                                        </button>
                                                    )}
                                                    {canWrite && r.available && (
                                                        <button type="button" className="btn btn-sm btn-outline-primary" disabled={busy === r.id} onClick={() => sync(r)}>
                                                            {busy === r.id
                                                                ? <span className="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>
                                                                : <i className="bi bi-arrow-repeat me-1" aria-hidden="true"></i>}
                                                            {t(r.kind === "LOCAL" ? "code.scan" : "code.refresh")}
                                                        </button>
                                                    )}
                                                    {canWrite && (
                                                        <>
                                                            <button type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={editing === r.id}
                                                                onClick={() => { setEditing(editing === r.id ? null : r.id); setAdding(false); }}
                                                                aria-label={labelled(t("Edit"), r.name)}>
                                                                <i className="bi bi-pencil" aria-hidden="true"></i>
                                                            </button>
                                                            <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => remove(r)}
                                                                aria-label={labelled(t("Delete"), r.name)}>
                                                                <i className="bi bi-trash" aria-hidden="true"></i>
                                                            </button>
                                                        </>
                                                    )}
                                                </div>
                                            </div>
                                            {editing === r.id && (
                                                <RepositoryForm repository={r} busy={busy === r.id} onSubmit={(data) => save(data, r)}
                                                    onCancel={() => setEditing(null)} />
                                            )}
                                            {browsing === r.id && <RepositoryBrowser projectId={project.id} repository={r} />}
                                        </li>
                                    );
                                })}
                            </ul>
                        )}
                    </>
                )}
            </div>
        </section>
    );
}

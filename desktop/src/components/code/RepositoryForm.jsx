import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { REPOSITORY_KINDS } from "../../utils/code.js";

/**
 * Adds a repository (kind, where it is, name, token, webhook) or changes one (name, token, webhook). The token is
 * never shown back: an existing one can only be replaced or removed.
 */
export default function RepositoryForm({ repository = null, busy, onSubmit, onCancel }) {
    const { t } = useTranslation();
    const id = useId();
    const editing = Boolean(repository);
    const [kind, setKind] = useState(repository?.kind || "LOCAL");
    const [name, setName] = useState(repository?.name || "");
    const [localPath, setLocalPath] = useState("");
    const [remotePath, setRemotePath] = useState("");
    const [baseUrl, setBaseUrl] = useState("https://gitlab.com");
    const [token, setToken] = useState("");
    const [removeToken, setRemoveToken] = useState(false);
    const [webhook, setWebhook] = useState(Boolean(repository?.webhookEnabled));
    const [regenerate, setRegenerate] = useState(false);
    const remote = kind !== "LOCAL";
    const chooser = window.electron?.remoteStorage?.chooseFolder;

    const choose = async () => {
        const folder = await chooser();
        if (folder) setLocalPath(folder);
    };

    const submit = (event) => {
        event.preventDefault();
        const data = { name };
        if (!editing) {
            data.kind = kind;
            if (kind === "LOCAL") data.localPath = localPath;
            else data.remotePath = remotePath;
            if (kind === "GITLAB") data.baseUrl = baseUrl;
        }
        if (remote) {
            if (token) data.accessToken = token;
            else if (removeToken) data.accessToken = "";
            data.webhookEnabled = webhook;
            if (editing && webhook && regenerate) data.regenerateSecret = true;
        }
        onSubmit(data);
    };

    return (
        <form className="code-form" onSubmit={submit} aria-label={editing ? t("code.editTitle", { name: repository.name }) : t("code.addTitle")}>
            {!editing && (
                <fieldset className="code-form-kinds">
                    <legend className="form-label">{t("code.kindLabel")}</legend>
                    <div className="btn-group" role="group">
                        {Object.entries(REPOSITORY_KINDS).map(([key, meta]) => (
                            <span key={key}>
                                <input type="radio" className="btn-check" name={`${id}-kind`} id={`${id}-${key}`} value={key}
                                    checked={kind === key} onChange={() => setKind(key)} />
                                <label className="btn btn-outline-primary btn-sm" htmlFor={`${id}-${key}`}>
                                    <i className={`bi ${meta.icon} me-1`} aria-hidden="true"></i>{t(meta.label)}
                                </label>
                            </span>
                        ))}
                    </div>
                </fieldset>
            )}

            {!editing && kind === "LOCAL" && (
                <div>
                    <label className="form-label" htmlFor={`${id}-path`}>{t("code.localPath")}</label>
                    <div className="input-group">
                        <input id={`${id}-path`} className="form-control" value={localPath} required
                            onChange={(e) => setLocalPath(e.target.value)} aria-describedby={`${id}-path-help`} />
                        {chooser && (
                            <button type="button" className="btn btn-outline-secondary" onClick={choose}>
                                <i className="bi bi-folder2-open me-1" aria-hidden="true"></i>{t("code.chooseFolder")}
                            </button>
                        )}
                    </div>
                    <p id={`${id}-path-help`} className="form-text">{t("code.localHelp")}</p>
                </div>
            )}

            {!editing && kind === "GITLAB" && (
                <div>
                    <label className="form-label" htmlFor={`${id}-base`}>{t("code.baseUrl")}</label>
                    <input id={`${id}-base`} className="form-control" type="url" value={baseUrl} required
                        onChange={(e) => setBaseUrl(e.target.value)} />
                </div>
            )}

            {!editing && remote && (
                <div>
                    <label className="form-label" htmlFor={`${id}-remote`}>{t(kind === "GITHUB" ? "code.githubPath" : "code.gitlabPath")}</label>
                    <input id={`${id}-remote`} className="form-control" value={remotePath} required spellCheck={false}
                        placeholder={t(kind === "GITHUB" ? "code.githubPlaceholder" : "code.gitlabPlaceholder")} onChange={(e) => setRemotePath(e.target.value)} />
                </div>
            )}

            <div>
                <label className="form-label" htmlFor={`${id}-name`}>{t("code.name")}</label>
                <input id={`${id}-name`} className="form-control" value={name} maxLength={120}
                    onChange={(e) => setName(e.target.value)} aria-describedby={`${id}-name-help`} />
                {!editing && <p id={`${id}-name-help`} className="form-text">{t("code.nameHelp")}</p>}
            </div>

            {remote && (
                <div>
                    <label className="form-label" htmlFor={`${id}-token`}>{t("code.token")}</label>
                    <input id={`${id}-token`} className="form-control" type="password" autoComplete="off" value={token}
                        placeholder={repository?.hasToken ? t("code.tokenSaved") : ""} onChange={(e) => setToken(e.target.value)}
                        aria-describedby={`${id}-token-help`} />
                    <p id={`${id}-token-help`} className="form-text">{t("code.tokenHelp")}</p>
                    {repository?.hasToken && !token && (
                        <div className="form-check">
                            <input id={`${id}-notoken`} type="checkbox" className="form-check-input" checked={removeToken}
                                onChange={(e) => setRemoveToken(e.target.checked)} />
                            <label className="form-check-label" htmlFor={`${id}-notoken`}>{t("code.removeToken")}</label>
                        </div>
                    )}
                </div>
            )}

            {remote && (
                <div>
                    <div className="form-check form-switch">
                        <input id={`${id}-hook`} type="checkbox" role="switch" className="form-check-input" checked={webhook}
                            onChange={(e) => setWebhook(e.target.checked)} aria-describedby={`${id}-hook-help`} />
                        <label className="form-check-label" htmlFor={`${id}-hook`}>{t("code.webhook")}</label>
                    </div>
                    <p id={`${id}-hook-help`} className="form-text">{t("code.webhookHelp")}</p>
                    {editing && webhook && repository.webhookEnabled && (
                        <div className="form-check">
                            <input id={`${id}-regen`} type="checkbox" className="form-check-input" checked={regenerate}
                                onChange={(e) => setRegenerate(e.target.checked)} />
                            <label className="form-check-label" htmlFor={`${id}-regen`}>{t("code.regenerate")}</label>
                        </div>
                    )}
                </div>
            )}

            <div className="code-form-actions">
                <button type="submit" className="btn btn-primary btn-sm" disabled={busy}>
                    {busy && <span className="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>}
                    {editing ? t("Save") : t("code.add")}
                </button>
                <button type="button" className="btn btn-outline-secondary btn-sm" onClick={onCancel} disabled={busy}>{t("Cancel")}</button>
            </div>
        </form>
    );
}

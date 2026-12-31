import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { remoteStorageBridge } from "../utils/documents.js";

/**
 * Remote storage of this installation for copies of project documents: a WebDAV server of your own (Nextcloud,
 * ownCloud, a NAS…) or a folder kept in sync by a cloud's desktop app. The password is sealed by the operating system
 * and never comes back to this page.
 */
export default function RemoteStorageSettings() {
    const { t } = useTranslation();
    const id = useId();
    const bridge = remoteStorageBridge();
    const [settings, setSettings] = useState(null);
    const [form, setForm] = useState(null);
    const [suggested, setSuggested] = useState([]);
    const [busy, setBusy] = useState(null);
    const [result, setResult] = useState(null);

    useEffect(() => {
        if (!bridge) return;
        let cancelled = false;
        bridge.read().then((response) => {
            if (cancelled || !response?.ok) return;
            setSettings(response.result);
            setForm({ ...response.result, password: "" });
        }).catch(() => {});
        bridge.suggestedFolders().then((response) => { if (!cancelled && response?.ok) setSuggested(response.result); }).catch(() => {});
        return () => { cancelled = true; };
    }, [bridge]);

    if (!bridge || !form) return null;

    const change = (key, value) => { setForm((f) => ({ ...f, [key]: value })); setResult(null); };
    const input = () => ({ enabled: form.enabled, provider: form.provider, url: form.url, username: form.username, password: form.password,
        folder: form.folder, pinnedFingerprint: form.pinnedFingerprint, path: form.path, options: form.options });
    const run = async (operation) => {
        setBusy(operation);
        setResult(null);
        try {
            const response = await bridge[operation](input());
            setResult({ operation, ...response });
            if (response.ok && operation === "save") {
                setSettings(response.result);
                setForm({ ...response.result, password: "" });
            }
        } catch {
            setResult({ operation, ok: false, code: "unreachable" });
        } finally {
            setBusy(null);
        }
    };
    const choose = async () => {
        const response = await bridge.chooseFolder();
        if (response?.ok && response.result) change("path", response.result);
    };
    const trust = () => change("pinnedFingerprint", result.tlsFingerprint);
    const insecure = form.provider === "webdav" && /^http:\/\//i.test(form.url.trim());
    const status = settings?.status;

    return (
        <div className="card mb-4" data-testid="remote-storage-settings">
            <div className="card-header"><h2><i className="bi bi-cloud-arrow-up me-2" aria-hidden="true"></i>{t("Remote storage")}</h2></div>
            <div className="card-body remote-storage">
                <p className="text-muted small">{t("A copy of approved project documents can go to a server or cloud of your own. The documents stay on this computer too.")}</p>
                <div className="form-check form-switch mb-3">
                    <input className="form-check-input" type="checkbox" role="switch" id={`${id}-enabled`} checked={form.enabled}
                        onChange={(e) => change("enabled", e.target.checked)} />
                    <label className="form-check-label" htmlFor={`${id}-enabled`}>{t("Use remote storage")}</label>
                </div>

                <fieldset className="mb-3">
                    <legend className="form-label fs-6">{t("Where copies go")}</legend>
                    <div className="form-check">
                        <input className="form-check-input" type="radio" name={`${id}-provider`} id={`${id}-webdav`} checked={form.provider === "webdav"}
                            onChange={() => change("provider", "webdav")} />
                        <label className="form-check-label" htmlFor={`${id}-webdav`}>{t("WebDAV server (Nextcloud, ownCloud, NAS…)")}</label>
                    </div>
                    <div className="form-check">
                        <input className="form-check-input" type="radio" name={`${id}-provider`} id={`${id}-folder`} checked={form.provider === "folder"}
                            onChange={() => change("provider", "folder")} />
                        <label className="form-check-label" htmlFor={`${id}-folder`}>{t("Synced cloud folder (the folder kept by your cloud's desktop app)")}</label>
                    </div>
                </fieldset>

                {form.provider === "webdav" ? (
                    <div className="grant-form">
                        <div>
                            <label className="form-label" htmlFor={`${id}-preset`}>{t("Service")}</label>
                            <select className="form-select form-select-sm" id={`${id}-preset`} defaultValue=""
                                onChange={(e) => { const preset = settings.presets.find((p) => p.id === e.target.value); if (preset) change("url", preset.url); }}>
                                <option value="" disabled>{t("Choose to fill in the address")}</option>
                                {settings.presets.map((p) => <option key={p.id} value={p.id}>{p.label ?? t("Other WebDAV server")}</option>)}
                            </select>
                        </div>
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${id}-url`}>{t("WebDAV address")}</label>
                            <input className="form-control form-control-sm" id={`${id}-url`} type="url" inputMode="url" spellCheck={false}
                                value={form.url} onChange={(e) => change("url", e.target.value)} placeholder="https://cloud.example.org/remote.php/dav/files/user/"
                                aria-describedby={insecure ? `${id}-insecure` : undefined} />
                            {insecure && <p className="remote-storage-warning" id={`${id}-insecure`}><i className="bi bi-exclamation-triangle me-1" aria-hidden="true"></i>{t("Without https the password travels in clear: only for a server in your own network.")}</p>}
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-username`}>{t("User")}</label>
                            <input className="form-control form-control-sm" id={`${id}-username`} autoComplete="username" value={form.username}
                                onChange={(e) => change("username", e.target.value)} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-password`}>{t("App password")}</label>
                            <input className="form-control form-control-sm" id={`${id}-password`} type="password" autoComplete="new-password"
                                value={form.password} onChange={(e) => change("password", e.target.value)}
                                placeholder={settings.hasPassword ? t("Saved: leave empty to keep it") : ""} aria-describedby={`${id}-password-hint`} />
                            <p className="grant-meta" id={`${id}-password-hint`}>{t("Create an app password in your server's security settings.")}</p>
                        </div>
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${id}-pin`}>{t("Trusted certificate (for a server with its own certificate)")}</label>
                            <input className="form-control form-control-sm font-monospace" id={`${id}-pin`} spellCheck={false} value={form.pinnedFingerprint}
                                onChange={(e) => change("pinnedFingerprint", e.target.value)} placeholder="sha256:…" />
                        </div>
                    </div>
                ) : (
                    <div className="grant-form">
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${id}-path`}>{t("Synced folder")}</label>
                            <div className="d-flex gap-2">
                                <input className="form-control form-control-sm" id={`${id}-path`} value={form.path} spellCheck={false}
                                    onChange={(e) => change("path", e.target.value)} />
                                <button type="button" className="btn btn-sm btn-outline-secondary text-nowrap" onClick={choose}>{t("Choose…")}</button>
                            </div>
                            {suggested.length > 0 && (
                                <div className="remote-storage-suggested" role="group" aria-label={t("Synced folders found on this computer")}>
                                    {suggested.map((p) => (
                                        <button type="button" key={p} className="btn btn-sm btn-outline-secondary" aria-pressed={form.path === p} onClick={() => change("path", p)}>{p}</button>
                                    ))}
                                </div>
                            )}
                            <p className="grant-meta">{t("The cloud's desktop app sends the files on: LibrePM only writes them in the folder.")}</p>
                        </div>
                    </div>
                )}

                <div className="grant-form mt-3">
                    <div>
                        <label className="form-label" htmlFor={`${id}-base`}>{t("Folder for the suite")}</label>
                        <input className="form-control form-control-sm" id={`${id}-base`} value={form.folder} onChange={(e) => change("folder", e.target.value)} />
                    </div>
                    <div className="grant-field-wide form-check">
                        <input className="form-check-input" type="checkbox" id={`${id}-copy`} checked={form.options?.copyDocuments === true}
                            onChange={(e) => change("options", { ...form.options, copyDocuments: e.target.checked })} />
                        <label className="form-check-label" htmlFor={`${id}-copy`}>{t("Copy each document when it is approved")}</label>
                    </div>
                </div>

                <div className="d-flex flex-wrap gap-2 mt-3">
                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => run("test")} disabled={busy !== null}>
                        {busy === "test" ? <span className="spinner-border spinner-border-sm me-1" aria-hidden="true"></span> : <i className="bi bi-plug me-1" aria-hidden="true"></i>}
                        {t("Test connection")}
                    </button>
                    <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => run("save")} disabled={busy !== null}>{t("Save")}</button>
                </div>

                <div aria-live="polite" className="mt-3">
                    {result?.ok && result.operation === "test" && (
                        <div className="alert alert-success py-2 mb-0">
                            {t("The storage answers and LibrePM can write there.")}
                            {result.result?.suggestedUrl && result.result.suggestedUrl !== form.url && (
                                <p className="mb-0 mt-1">{t("This is a Nextcloud: the usual address is {{url}}", { url: result.result.suggestedUrl })}</p>
                            )}
                        </div>
                    )}
                    {result?.ok && result.operation === "save" && <div className="alert alert-success py-2 mb-0">{t("Remote storage saved")}</div>}
                    {result && !result.ok && (
                        <div className="alert alert-warning py-2 mb-0">
                            <p className="mb-0">{t(`remoteStorage.error.${result.code}`)}</p>
                            {result.code === "untrustedCertificate" && result.tlsFingerprint && (
                                <>
                                    <p className="mb-1 mt-2 small">{t("Check that this is your server's certificate before trusting it:")}</p>
                                    <code className="d-block text-break small mb-2">{result.tlsFingerprint}</code>
                                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={trust}>{t("Trust this certificate")}</button>
                                </>
                            )}
                            {result.suggestedUrl && (
                                <button type="button" className="btn btn-sm btn-outline-secondary mt-2" onClick={() => change("url", result.suggestedUrl)}>
                                    {t("Use {{url}}", { url: result.suggestedUrl })}
                                </button>
                            )}
                        </div>
                    )}
                </div>

                {settings.enabled && (status?.lastSuccessAt || status?.lastError) && (
                    <p className="grant-meta mt-3 mb-0">
                        {status.lastError
                            ? t("Last copy failed: {{reason}}", { reason: t(`remoteStorage.error.${status.lastError}`) })
                            : t("Last copy: {{when}}", { when: new Date(status.lastSuccessAt).toLocaleString() })}
                    </p>
                )}
            </div>
        </div>
    );
}

import { useCallback, useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { localeTag } from "../utils/format.js";
import { PERMISSIONS, localized } from "../utils/plugins.js";

/**
 * Settings › Plugins: a manifest is read from a file and checked; before installing, the card shows what the plugin
 * adds and asks, and the person confirms it. Installed plugins list where they are used and can be removed with
 * everything they keep. Plugins are descriptions only: they run no code.
 */
export default function PluginsSettings() {
    const { t, i18n } = useTranslation();
    const id = useId();
    const modal = useModal();
    const file = useRef(null);
    const [installed, setInstalled] = useState(null);
    const [candidate, setCandidate] = useState(null);
    const [accepted, setAccepted] = useState(false);
    const [busy, setBusy] = useState(null);
    const [message, setMessage] = useState(null);
    const language = i18n.language;

    const load = useCallback(() => librepm.pluginsList().then(setInstalled).catch(() => setInstalled(false)), []);
    useEffect(() => { load(); }, [load]);

    if (installed === null) return null;

    const date = (iso) => new Date(iso).toLocaleDateString(localeTag(), { dateStyle: "medium" });
    const reset = () => {
        setCandidate(null);
        setAccepted(false);
        if (file.current) file.current.value = "";
    };
    const choose = async (event) => {
        const chosen = event.target.files?.[0];
        if (!chosen) return;
        setMessage(null);
        setAccepted(false);
        setBusy("read");
        try {
            const text = await chosen.text();
            setCandidate({ text, fileName: chosen.name, preview: await librepm.pluginsPreview(text) });
        } catch {
            setCandidate(null);
            setMessage({ ok: false, text: t("The file could not be read.") });
        } finally {
            setBusy(null);
        }
    };
    const install = async () => {
        setBusy("install");
        setMessage(null);
        try {
            const done = await librepm.pluginsInstall(candidate.text);
            setMessage({ ok: true, text: t("“{{name}}” {{version}} installed: turn it on in the projects that need it, under Modules.", { name: done.plugin.name, version: done.plugin.version }) });
            reset();
            await load();
        } catch {
            setMessage({ ok: false, text: t("The plugin could not be installed.") });
        } finally {
            setBusy(null);
        }
    };
    const remove = async (entry) => {
        const ok = await modal.confirm({
            title: t("Remove the plugin?"),
            message: t("Its fields, types and lists disappear from every project, and the {{count}} values it keeps are deleted.", { count: entry.usage.values }),
            danger: true, confirmLabel: t("Remove"),
        });
        if (!ok) return;
        setBusy(`remove-${entry.plugin.id}`);
        setMessage(null);
        try {
            await librepm.pluginsRemove(entry.plugin.id);
            setMessage({ ok: true, text: t("“{{name}}” removed with everything it kept.", { name: entry.plugin.name }) });
            await load();
        } catch {
            setMessage({ ok: false, text: t("The plugin could not be removed.") });
        } finally {
            setBusy(null);
        }
    };

    const preview = candidate?.preview;
    const plugin = preview?.plugin;
    const blockedUpgrade = preview?.valid && preview.installedVersion && !preview.newer;

    return (
        <div className="card mb-4" data-testid="plugins-settings">
            <div className="card-header">
                <i className="bi bi-puzzle me-2" aria-hidden="true"></i>
                {t("Plugins")}
            </div>
            <div className="card-body">
                <p className="small text-body-secondary">
                    {t("A plugin adds fields, task types and saved lists to the projects that turn it on. It is a description only: it runs no code and cannot read or send your data.")}
                </p>

                <div className="mb-3">
                    <label className="form-label" htmlFor={`${id}-file`}>{t("Plugin manifest (JSON)")}</label>
                    <input ref={file} className="form-control form-control-sm" type="file" id={`${id}-file`} accept=".json,application/json"
                        onChange={choose} disabled={busy !== null} data-testid="plugins-file" />
                </div>

                {preview && !preview.valid && (
                    <div className="alert alert-danger" role="alert" data-testid="plugins-problems">
                        <p className="small mb-2"><strong>{t("This manifest cannot be installed:")}</strong></p>
                        <ul className="small mb-2 font-monospace text-break">
                            {preview.problems.map((problem) => <li key={problem}>{problem}</li>)}
                        </ul>
                        <button type="button" className="btn btn-outline-secondary btn-sm" onClick={reset}>{t("Close")}</button>
                    </div>
                )}

                {preview?.valid && (
                    <section className="alert alert-warning" aria-labelledby={`${id}-review`} data-testid="plugins-review">
                        <h3 className="h6" id={`${id}-review`}>{t("Before installing “{{name}}”", { name: plugin.name })}</h3>
                        <p className="small mb-2">
                            {t("Version {{version}}", { version: plugin.version })}
                            {plugin.author && <> · {plugin.author}</>}
                            {" · "}<span className="font-monospace">{plugin.id}</span>
                        </p>
                        {plugin.description && <p className="small mb-2">{plugin.description}</p>}
                        <p className="small mb-1"><strong>{t("The plugin will be able to:")}</strong></p>
                        <ul className="small mb-2">
                            {plugin.permissions.map((permission) => <li key={permission}>{t(PERMISSIONS[permission] ?? permission)}</li>)}
                        </ul>
                        <dl className="small mb-2">
                            {plugin.fields.length > 0 && (<><dt>{t("Fields")}</dt><dd>{plugin.fields.map((f) => localized(f.label, language)).join(", ")}</dd></>)}
                            {plugin.types.length > 0 && (<><dt>{t("Types")}</dt><dd>{plugin.types.map((type) => localized(type.label, language)).join(", ")}</dd></>)}
                            {plugin.views.length > 0 && (<><dt>{t("Lists")}</dt><dd>{plugin.views.map((v) => localized(v.label, language)).join(", ")}</dd></>)}
                        </dl>
                        <p className="small mb-2">{t("It runs no code: it only describes fields, types and lists.")}</p>
                        {preview.installedVersion && (
                            <p className="small mb-2" role="status">
                                {blockedUpgrade
                                    ? t("Version {{version}} is already installed: choose a newer version, or remove it first.", { version: preview.installedVersion })
                                    : t("It replaces the installed version {{version}}.", { version: preview.installedVersion })}
                                {preview.removedFields?.length > 0 && !blockedUpgrade && (
                                    <> {t("The values of fields it no longer has are deleted: {{fields}}.", { fields: preview.removedFields.join(", ") })}</>
                                )}
                            </p>
                        )}
                        {!blockedUpgrade && (
                            <div className="form-check mb-2">
                                <input className="form-check-input" type="checkbox" id={`${id}-accept`} checked={accepted} onChange={(e) => setAccepted(e.target.checked)} />
                                <label className="form-check-label small" htmlFor={`${id}-accept`}>{t("I have read what the plugin adds")}</label>
                            </div>
                        )}
                        <div className="d-flex flex-wrap gap-2">
                            {!blockedUpgrade && (
                                <button type="button" className="btn btn-primary btn-sm" onClick={install} disabled={!accepted || busy !== null}>
                                    {busy === "install" ? t("Installing…") : preview.installedVersion ? t("Update plugin") : t("Install plugin")}
                                </button>
                            )}
                            <button type="button" className="btn btn-outline-secondary btn-sm" onClick={reset} disabled={busy !== null}>{t("Cancel")}</button>
                        </div>
                    </section>
                )}

                <section aria-labelledby={`${id}-installed`}>
                    <h3 className="h6" id={`${id}-installed`}>{t("Installed plugins")}</h3>
                    {installed === false ? (
                        <p className="small text-danger" role="alert">{t("The plugins could not be read.")}</p>
                    ) : installed.length === 0 ? (
                        <p className="small text-body-secondary mb-0">{t("No plugins installed.")}</p>
                    ) : (
                        <ul className="list-group list-group-flush" data-testid="plugins-installed">
                            {installed.map((entry) => (
                                <li key={entry.plugin.id} className="list-group-item px-0 d-flex flex-wrap align-items-center gap-2">
                                    <span className="flex-grow-1">
                                        <strong>{entry.plugin.name}</strong> <span className="text-body-secondary small">{entry.plugin.version}</span>
                                        <br />
                                        <span className="text-body-secondary small">
                                            {entry.plugin.permissions.map((p) => t(PERMISSIONS[p] ?? p)).join(" · ")}
                                        </span>
                                        <br />
                                        <span className="text-body-secondary small">
                                            {entry.installedByName
                                                ? t("Installed by {{name}} on {{date}}", { name: entry.installedByName, date: date(entry.installedAt) })
                                                : t("Installed on {{date}}", { date: date(entry.installedAt) })}
                                            {" · "}{t("on in {{count}} projects", { count: entry.usage.projects })}
                                        </span>
                                    </span>
                                    <button type="button" className="btn btn-outline-danger btn-sm" onClick={() => remove(entry)} disabled={busy !== null}
                                        aria-label={t("Remove {{name}}", { name: entry.plugin.name })}>
                                        {t("Remove")}
                                    </button>
                                </li>
                            ))}
                        </ul>
                    )}
                </section>

                {message && <p className={`small mt-2 mb-0 ${message.ok ? "text-success-emphasis" : "text-danger"}`} role={message.ok ? "status" : "alert"}>{message.text}</p>}
            </div>
        </div>
    );
}

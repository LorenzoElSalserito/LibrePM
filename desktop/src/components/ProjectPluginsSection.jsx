import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { localized, PERMISSIONS } from "../utils/plugins.js";

/**
 * Project › Modules › Plugins: the installed plugins, each with a switch that turns it on in this project. Only who
 * manages the project changes them; turning one off keeps its values for when it comes back. `onChange` receives
 * every new state, for the parts of the project that follow the plugins on in it.
 */
export default function ProjectPluginsSection({ projectId, onChange }) {
    const { t, i18n } = useTranslation();
    const [state, setState] = useState(null);
    const [busy, setBusy] = useState(null);
    const [message, setMessage] = useState(null);

    const load = useCallback(() => librepm.projectPlugins(projectId).then(setState).catch(() => setState(false)), [projectId]);
    useEffect(() => { load(); }, [load]);
    useEffect(() => { if (state) onChange?.(state); }, [state, onChange]);

    if (state === null) return null;
    if (state === false) return <p className="small text-danger" role="alert">{t("The plugins could not be read.")}</p>;

    const toggle = async (entry, enabled) => {
        const before = state;
        setState({ ...state, plugins: state.plugins.map((p) => (p.plugin.id === entry.plugin.id ? { ...p, enabled } : p)) });
        setBusy(entry.plugin.id);
        setMessage(null);
        try {
            setState(await librepm.projectPluginSet(projectId, entry.plugin.id, enabled));
            setMessage(enabled
                ? t("“{{name}}” is on in this project.", { name: entry.plugin.name })
                : t("“{{name}}” is off in this project: its values are kept.", { name: entry.plugin.name }));
        } catch {
            setState(before);
            setMessage(t("The plugin could not be changed."));
        } finally {
            setBusy(null);
        }
    };

    return (
        <section aria-labelledby="project-plugins-title" data-testid="project-plugins">
            <h3 className="h6 mb-1" id="project-plugins-title"><i className="bi bi-puzzle me-2" aria-hidden="true"></i>{t("Plugins")}</h3>
            {state.plugins.length === 0 ? (
                <p className="small text-body-secondary mb-0">{t("No plugins installed. They are installed in Settings › Plugins.")}</p>
            ) : (
                <>
                    {!state.canManage && <p className="small text-body-secondary mb-2">{t("Only who manages the project turns plugins on or off.")}</p>}
                    {state.plugins.map((entry) => (
                        <div className="form-check form-switch" key={entry.plugin.id}>
                            <input className="form-check-input" type="checkbox" role="switch" id={`plugin-${entry.plugin.id}`}
                                checked={entry.enabled} disabled={!state.canManage || busy !== null}
                                aria-describedby={`plugin-${entry.plugin.id}-help`}
                                onChange={(e) => toggle(entry, e.target.checked)} />
                            <label className="form-check-label" htmlFor={`plugin-${entry.plugin.id}`}>{entry.plugin.name}</label>
                            <div className="form-text" id={`plugin-${entry.plugin.id}-help`}>
                                {[...entry.plugin.fields.map((f) => localized(f.label, i18n.language)),
                                    ...entry.plugin.types.map((type) => localized(type.label, i18n.language))].join(", ")
                                    || entry.plugin.permissions.map((p) => t(PERMISSIONS[p] ?? p)).join(" · ")}
                            </div>
                        </div>
                    ))}
                </>
            )}
            {message && <p className="small mt-2 mb-0" role="status">{message}</p>}
        </section>
    );
}

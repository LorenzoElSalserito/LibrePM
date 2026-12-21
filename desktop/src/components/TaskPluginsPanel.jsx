import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import SchemaForm from "./SchemaForm.jsx";
import { changedValues, fromPlugin, pluginFieldsFor, pluginsForTask, pluginTypesFor, validateFields } from "../utils/form-fields.js";
import { localized } from "../utils/plugins.js";

const TYPE_KEY = "@type";

const NONE = Object.freeze({});

/** One plugin's part of the task: its type, when the task's base type allows one, and its fields. */
function PluginValues({ plugin, task, projectId, stored, canEdit, onSaved }) {
    const { t, i18n } = useTranslation();
    const id = useId();
    const [draft, setDraft] = useState(stored);
    const [errors, setErrors] = useState({});
    const [busy, setBusy] = useState(false);
    const [message, setMessage] = useState(null);
    useEffect(() => { setDraft(stored); setErrors({}); }, [stored]);

    const types = pluginTypesFor(plugin, task.type);
    const typeKey = types.some((type) => type.key === draft[TYPE_KEY]) ? draft[TYPE_KEY] : null;
    const fields = pluginFieldsFor(plugin, typeKey).map((field) => fromPlugin(field, i18n.language));
    const names = [...(types.length > 0 ? [TYPE_KEY] : []), ...fields.map((field) => field.name)];
    // A stored type the task's base type no longer allows, and a field that no longer applies, are cleared.
    const dropped = Object.keys(stored).filter((name) => !names.includes(name));
    const changes = { ...changedValues(names, stored, { ...draft, [TYPE_KEY]: typeKey }), ...Object.fromEntries(dropped.map((name) => [name, null])) };
    const dirty = Object.keys(changes).length > 0;

    const save = async () => {
        const found = validateFields(fields, draft);
        setErrors(found);
        if (Object.keys(found).length > 0) return;
        setBusy(true);
        setMessage(null);
        try {
            onSaved(await librepm.taskPluginValuesSet(projectId, task.id, plugin.id, changes));
            setMessage({ ok: true, text: t("Saved") });
        } catch (error) {
            setMessage({ ok: false, text: t("The values could not be saved: {{reason}}", { reason: error.message }) });
        } finally {
            setBusy(false);
        }
    };

    return (
        <section className="mb-4" aria-labelledby={`${id}-title`} data-testid={`task-plugin-${plugin.id}`}>
            <h3 className="h6 mb-3" id={`${id}-title`}><i className="bi bi-puzzle me-2" aria-hidden="true"></i>{plugin.name}</h3>
            {types.length > 0 && (
                <div className="mb-3">
                    <label className="form-label" htmlFor={`${id}-type`}>{t("Plugin type")}</label>
                    <select className="form-select" id={`${id}-type`} value={typeKey ?? ""} disabled={!canEdit || busy}
                        onChange={(e) => setDraft({ ...draft, [TYPE_KEY]: e.target.value || null })}>
                        <option value="">{t("None")}</option>
                        {types.map((type) => <option key={type.key} value={type.key}>{localized(type.label, i18n.language)}</option>)}
                    </select>
                </div>
            )}
            <SchemaForm fields={fields} values={draft} errors={errors} disabled={!canEdit || busy}
                onChange={(name, value) => setDraft({ ...draft, [name]: value })} />
            {canEdit && (
                <button type="button" className="btn btn-outline-primary btn-sm" onClick={save} disabled={!dirty || busy}>
                    {busy ? t("Saving...") : t("Save plugin values")}
                </button>
            )}
            {message && <p className={`small mt-2 mb-0 ${message.ok ? "text-success-emphasis" : "text-danger"}`} role={message.ok ? "status" : "alert"}>{message.text}</p>}
        </section>
    );
}

/**
 * Task editor › Plugins: the fields and types the plugins on in the project add to this task, drawn by the
 * generated form renderer and saved apart from the task's own fields.
 */
export default function TaskPluginsPanel({ projectId, task, plugins, canEdit = true }) {
    const { t } = useTranslation();
    const [values, setValues] = useState(null);
    const [failed, setFailed] = useState(false);

    useEffect(() => {
        let live = true;
        librepm.taskPluginValues(projectId, task.id)
            .then((loaded) => { if (live) setValues(loaded); })
            .catch(() => { if (live) setFailed(true); });
        return () => { live = false; };
    }, [projectId, task.id]);

    if (failed) return <div className="alert alert-danger" role="alert">{t("The plugin values could not be loaded.")}</div>;
    if (!values) return <p className="text-body-secondary" role="status">{t("Loading...")}</p>;
    const shown = pluginsForTask(plugins, task.type);
    return (
        <div className="bg-white p-4 rounded shadow-sm" data-testid="task-plugins">
            <p className="small text-body-secondary">{t("These fields come from the plugins on in this project and are saved on their own, with their button.")}</p>
            {shown.length === 0 && <p className="mb-0">{t("No plugin on in this project adds fields to this type of task.")}</p>}
            {shown.map((plugin) => (
                <PluginValues key={plugin.id} plugin={plugin} task={task} projectId={projectId} canEdit={canEdit}
                    stored={values[plugin.id] ?? NONE} onSaved={setValues} />
            ))}
        </div>
    );
}

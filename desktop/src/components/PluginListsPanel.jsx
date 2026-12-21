import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { localized } from "../utils/plugins.js";
import { localeTag } from "../utils/format.js";

const CORE = { title: "Title", status: "Status", priority: "Priority", deadline: "Deadline" };
const FIELD = "field:";

/** The text of one cell: core columns as they are, plugin values by the kind of their field. */
function cellText(t, language, plugin, column, value) {
    if (value === null || value === undefined) return "—";
    const field = column.startsWith(FIELD) ? plugin.fields.find((f) => f.key === column.slice(FIELD.length)) : null;
    if (column === "deadline" || field?.type === "date") {
        const date = new Date(`${value}T00:00:00`);
        return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleDateString(localeTag(language));
    }
    if (field?.type === "boolean") return value ? t("Yes") : t("No");
    if (field?.type === "choice") return localized(field.choices.find((c) => c.key === value)?.label, language) || String(value);
    if (field?.type === "number") return Number(value).toLocaleString(localeTag(language));
    return String(value);
}

/**
 * Project detail › Lists: the saved lists of the plugins on in the project, one at a time, as a table of the
 * tasks they match with the columns they declare.
 */
export default function PluginListsPanel({ projectId, plugins }) {
    const { t, i18n } = useTranslation();
    const id = useId();
    const lists = plugins.flatMap((plugin) => plugin.views.map((view) => ({ plugin, view, value: `${plugin.id}/${view.key}` })));
    const [chosen, setChosen] = useState(lists[0]?.value ?? "");
    const [result, setResult] = useState(null);
    const [failed, setFailed] = useState(false);
    const current = lists.find((list) => list.value === chosen) ?? lists[0];

    useEffect(() => {
        if (!current) return undefined;
        let live = true;
        setResult(null);
        setFailed(false);
        librepm.pluginView(projectId, current.plugin.id, current.view.key)
            .then((loaded) => { if (live) setResult(loaded); })
            .catch(() => { if (live) setFailed(true); });
        return () => { live = false; };
    }, [projectId, current?.plugin.id, current?.view.key]); // eslint-disable-line react-hooks/exhaustive-deps

    if (!current) return <p className="mb-0">{t("No plugin on in this project has saved lists.")}</p>;
    const header = (column) => column.startsWith(FIELD)
        ? localized(current.plugin.fields.find((f) => f.key === column.slice(FIELD.length))?.label, i18n.language)
        : t(CORE[column]);
    const title = localized(current.view.label, i18n.language);

    return (
        <div data-testid="plugin-lists">
            {lists.length > 1 && (
                <div className="mb-3" style={{ maxWidth: "24rem" }}>
                    <label className="form-label" htmlFor={`${id}-list`}>{t("List")}</label>
                    <select className="form-select" id={`${id}-list`} value={current.value} onChange={(e) => setChosen(e.target.value)}>
                        {lists.map((list) => (
                            <option key={list.value} value={list.value}>{localized(list.view.label, i18n.language)} · {list.plugin.name}</option>
                        ))}
                    </select>
                </div>
            )}
            {failed && <div className="alert alert-danger" role="alert">{t("The list could not be loaded.")}</div>}
            {!failed && !result && <p className="text-body-secondary" role="status">{t("Loading...")}</p>}
            {result && (
                <div className="table-responsive">
                    <table className="table table-sm align-middle mb-0">
                        <caption className="caption-top">{title} · {current.plugin.name} · {t("{{count}} tasks", { count: result.rows.length })}</caption>
                        <thead>
                            <tr>{current.view.columns.map((column) => <th scope="col" key={column}>{header(column)}</th>)}</tr>
                        </thead>
                        <tbody>
                            {result.rows.length === 0 && (
                                <tr><td colSpan={current.view.columns.length} className="text-body-secondary">{t("No task matches this list.")}</td></tr>
                            )}
                            {result.rows.map((row) => (
                                <tr key={row.taskId}>
                                    {current.view.columns.map((column) => (
                                        <td key={column}>{cellText(t, i18n.language, current.plugin, column, row.cells[column])}</td>
                                    ))}
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
}

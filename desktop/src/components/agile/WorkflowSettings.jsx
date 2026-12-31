import { useEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useWorkflow } from "../../hooks/useWorkflow.js";
import { TASK_TYPES } from "../../utils/board.js";
import { statusLabel } from "../../utils/status-labels.js";
import { labelled } from "../../utils/format.js";

const key = (from, to) => `${from}>${to}`;

/**
 * Status changes allowed per task type, for the whole workspace. A type with none ticked changes status freely;
 * once one is ticked, the type moves only along the ticked changes.
 */
export default function WorkflowSettings() {
    const { t } = useTranslation();
    const { statuses, transitions, reloadTransitions } = useWorkflow();
    const [type, setType] = useState("BUG");
    const saved = useMemo(() => new Set(transitions.filter((item) => item.taskType === type)
        .map((item) => key(item.fromStatusId, item.toStatusId))), [transitions, type]);
    const [chosen, setChosen] = useState(saved);
    const [saving, setSaving] = useState(false);

    useEffect(() => setChosen(new Set(saved)), [saved]);

    const changed = chosen.size !== saved.size || [...chosen].some((item) => !saved.has(item));
    const toggle = (from, to) => setChosen((current) => {
        const next = new Set(current);
        if (next.has(key(from, to))) next.delete(key(from, to)); else next.add(key(from, to));
        return next;
    });

    const save = async (list) => {
        setSaving(true);
        try {
            await librepm.workflowTransitionsReplace(type, list.map((item) => {
                const [fromStatusId, toStatusId] = item.split(">");
                return { fromStatusId, toStatusId };
            }));
            await reloadTransitions();
            toast.success(t("Workflow saved"));
        } catch (error) {
            toast.error(labelled(t("Could not save the workflow"), error.message));
        } finally {
            setSaving(false);
        }
    };

    return (
        <div className="workflow-settings" data-testid="workflow-settings">
            <p className="small text-muted mb-3">
                {t("Choose which status changes a task type allows. A type with nothing ticked can move to any status.")}
            </p>
            <div className="d-flex flex-wrap align-items-end gap-3 mb-3">
                <label className="kanban-option">
                    <span>{t("Task type")}</span>
                    <select className="form-select form-select-sm" value={type} onChange={(event) => setType(event.target.value)}>
                        {TASK_TYPES.map((item) => <option key={item} value={item}>{t(item)}</option>)}
                    </select>
                </label>
                <p className="small mb-1" role="status">
                    {saved.size === 0 ? t("Free: any status change is allowed.") : t("Allowed changes: {{n}}", { n: saved.size })}
                </p>
            </div>
            <div className="table-responsive">
                <table className="table table-sm workflow-matrix">
                    <caption>{t("Allowed status changes for {{type}}: from the row to the column", { type: t(type) })}</caption>
                    <thead>
                        <tr>
                            <th scope="col">{t("From → to")}</th>
                            {statuses.map((status) => <th key={status.id} scope="col">{statusLabel(t, status.name)}</th>)}
                        </tr>
                    </thead>
                    <tbody>
                        {statuses.map((from) => (
                            <tr key={from.id}>
                                <th scope="row">{statusLabel(t, from.name)}</th>
                                {statuses.map((to) => (
                                    <td key={to.id}>
                                        {from.id === to.id ? <span className="text-muted" aria-hidden="true">—</span> : (
                                            <input type="checkbox" className="form-check-input" checked={chosen.has(key(from.id, to.id))}
                                                   onChange={() => toggle(from.id, to.id)}
                                                   aria-label={t("From {{from}} to {{to}}", { from: statusLabel(t, from.name), to: statusLabel(t, to.name) })} />
                                        )}
                                    </td>
                                ))}
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
            <div className="d-flex flex-wrap gap-2">
                <button type="button" className="btn btn-sm btn-outline-primary" disabled={saving || !changed} onClick={() => save([...chosen])}>
                    {t("Save workflow")}
                </button>
                <button type="button" className="btn btn-sm btn-outline-secondary" disabled={saving || saved.size === 0} onClick={() => save([])}>
                    {t("Allow every change")}
                </button>
            </div>
        </div>
    );
}

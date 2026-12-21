import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";
import { parseISO } from "date-fns";
import { priorityLabel, statusLabel } from "../../utils/status-labels.js";
import { localeTag } from "../../utils/format.js";
import { formatHours, isOverdue } from "../../utils/workItemViews.js";

/**
 * The selected task beside the table: what it is, when it is due, who has it. Status and priority change in place;
 * everything else opens the full editor. A region, not a dialog: the table stays usable while it is open.
 */
export default function TaskDetailPanel({ task, statuses, priorities, names, projectReference, readOnly, onChangeStatus, onChangePriority, onEdit, onClose }) {
    const { t } = useTranslation();
    const heading = useRef(null);

    // A new selection moves focus to the detail, so keyboard and screen reader users land on it.
    useEffect(() => { heading.current?.focus(); }, [task.id]);

    const deadline = task.deadline ? parseISO(task.deadline).toLocaleDateString(localeTag()) : null;

    return (
        <section className="jl-wi-detail" aria-labelledby="jl-wi-detail-title">
            <header className="jl-wi-detail-head">
                <div className="jl-wi-detail-titles">
                    {task.referenceNumber && projectReference && (
                        <span className="jl-ref-chip">{t("Task register code", { project: projectReference, number: task.referenceNumber })}</span>
                    )}
                    <h2 id="jl-wi-detail-title" ref={heading} tabIndex={-1}>{task.title}</h2>
                </div>
                <button type="button" className="btn btn-sm btn-outline-secondary jl-icon-btn" onClick={onClose}
                    aria-label={t("Close the detail")} title={t("Close the detail")}>
                    <i className="bi bi-x-lg" aria-hidden="true"></i>
                </button>
            </header>

            {!readOnly && <div className="jl-wi-detail-fields">
                <label className="form-label" htmlFor="jl-wi-detail-status">{t("Status")}</label>
                <select id="jl-wi-detail-status" className="form-select form-select-sm" value={task.statusId || ""}
                    onChange={(event) => onChangeStatus(event.target.value)}>
                    {statuses.map((status) => <option key={status.id} value={status.id}>{statusLabel(t, status.name)}</option>)}
                </select>
                <label className="form-label" htmlFor="jl-wi-detail-priority">{t("Priority")}</label>
                <select id="jl-wi-detail-priority" className="form-select form-select-sm" value={task.priorityId || ""}
                    onChange={(event) => onChangePriority(event.target.value)}>
                    {!task.priorityId && <option value="">—</option>}
                    {priorities.map((priority) => <option key={priority.id} value={priority.id}>{priorityLabel(t, priority.name)}</option>)}
                </select>
            </div>}

            <dl className="jl-wi-detail-facts">
                {readOnly && <>
                    <dt>{t("Status")}</dt><dd>{task.statusName ? statusLabel(t, task.statusName) : "—"}</dd>
                    <dt>{t("Priority")}</dt><dd>{task.priorityName ? priorityLabel(t, task.priorityName) : "—"}</dd>
                </>}
                <dt>{t("Type")}</dt><dd>{t(task.type || "TASK")}</dd>
                <dt>{t("Assignee")}</dt><dd>{task.assignedToId ? (names[task.assignedToId] ?? "—") : t("Unassigned")}</dd>
                <dt>{t("Deadline")}</dt>
                <dd>{deadline ?? "—"}{isOverdue(task) && <span className="jl-overdue-label">{t("Overdue")}</span>}</dd>
                <dt>{t("Estimate")}</dt>
                <dd>{formatHours(t, task, localeTag())}</dd>
            </dl>

            {task.description && <p className="jl-wi-detail-text">{task.description}</p>}

            {!readOnly && <div className="jl-wi-detail-actions">
                <button type="button" className="btn btn-sm btn-primary" onClick={onEdit}>
                    <i className="bi bi-pencil" aria-hidden="true"></i> {t("Open the editor")}
                </button>
            </div>}
        </section>
    );
}

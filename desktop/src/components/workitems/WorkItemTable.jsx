import { useTranslation } from "react-i18next";
import { parseISO } from "date-fns";
import { priorityLabel, statusLabel } from "../../utils/status-labels.js";
import { localeTag } from "../../utils/format.js";
import { COLUMN_LABELS, formatHours, isOverdue } from "../../utils/workItemViews.js";

/** What a group heading says for a value of the grouping column. */
function groupLabel(t, key, value) {
    if (value === null) return key === "assignee" ? t("Unassigned") : t("None");
    if (key === "status") return statusLabel(t, value);
    if (key === "priority") return priorityLabel(t, value);
    if (key === "type") return t(value);
    return value;
}

function Cell({ task, column, projectReference, names }) {
    const { t } = useTranslation();
    switch (column) {
        case "reference":
            return task.referenceNumber && projectReference
                ? <span className="jl-ref-chip">{t("Task register code", { project: projectReference, number: task.referenceNumber })}</span>
                : <span className="text-muted">—</span>;
        case "type": return t(task.type || "TASK");
        case "status": return statusLabel(t, task.statusName);
        case "priority": return task.priorityName ? priorityLabel(t, task.priorityName) : "—";
        case "assignee": return task.assignedToId ? (names[task.assignedToId] ?? "—") : <span className="text-muted">{t("Unassigned")}</span>;
        case "deadline":
            if (!task.deadline) return "—";
            return (
                <span className={isOverdue(task) ? "jl-overdue" : undefined}>
                    {parseISO(task.deadline).toLocaleDateString(localeTag())}
                    {isOverdue(task) && <span className="jl-overdue-label">{t("Overdue")}</span>}
                </span>
            );
        case "estimate": return formatHours(t, task, localeTag());
        default: return null;
    }
}

/**
 * The tasks of a view as a table. Column headings sort (aria-sort says how); each title is a button that opens the
 * task in the detail, so the whole table works with Tab and Enter. Groups are row groups with a heading and a count.
 */
export default function WorkItemTable({ groups, groupKey, columns, sort, onSort, selectedId, onSelect, projectReference, names }) {
    const { t } = useTranslation();
    const ariaSort = (column) => (sort.key === column ? (sort.direction === "asc" ? "ascending" : "descending") : "none");
    const toggle = (column) => onSort({ key: column, direction: sort.key === column && sort.direction === "asc" ? "desc" : "asc" });

    return (
        <div className="jl-wi-scroll">
            <table className="jl-wi-table">
                <caption className="visually-hidden">{t("Tasks of the view")}</caption>
                <thead>
                    <tr>
                        {columns.map((column) => (
                            <th key={column} scope="col" aria-sort={ariaSort(column)} className={`jl-wi-col-${column}`}>
                                <button type="button" className="jl-wi-sort" onClick={() => toggle(column)}>
                                    {t(COLUMN_LABELS[column])}
                                    <i className={`bi ${sort.key !== column ? "bi-arrow-down-up" : sort.direction === "asc" ? "bi-sort-up" : "bi-sort-down"}`} aria-hidden="true"></i>
                                </button>
                            </th>
                        ))}
                    </tr>
                </thead>
                {groups.map((group) => (
                    <tbody key={group.key}>
                        {groupKey && (
                            <tr className="jl-wi-group">
                                <th scope="rowgroup" colSpan={columns.length}>
                                    {groupLabel(t, groupKey, group.value)}
                                    <span className="jl-wi-count">{t("{{count}} tasks", { count: group.tasks.length })}</span>
                                </th>
                            </tr>
                        )}
                        {group.tasks.map((task) => (
                            <tr key={task.id} className={task.id === selectedId ? "is-selected" : undefined} onClick={() => onSelect(task.id)}>
                                {columns.map((column) => column === "title" ? (
                                    <th key={column} scope="row" className="jl-wi-col-title">
                                        <button type="button" className="jl-wi-open" aria-current={task.id === selectedId ? "true" : undefined} data-task-id={task.id}
                                            onClick={(event) => { event.stopPropagation(); onSelect(task.id); }}>
                                            {task.title}
                                        </button>
                                    </th>
                                ) : (
                                    <td key={column} className={`jl-wi-col-${column}`}>
                                        <Cell task={task} column={column} projectReference={projectReference} names={names} />
                                    </td>
                                ))}
                            </tr>
                        ))}
                    </tbody>
                ))}
            </table>
        </div>
    );
}

import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { priorityLabel, statusLabel } from "../../utils/status-labels.js";
import { COLUMNS, COLUMN_LABELS, EMPTY_FILTERS, GROUPS, hasFilters } from "../../utils/workItemViews.js";
import { labelled, labelOnly } from "../../utils/format.js";

const FILTERS = [
    { key: "types", label: "Type" },
    { key: "statuses", label: "Status" },
    { key: "priorities", label: "Priority" },
    { key: "assignees", label: "Assignee" },
];

/** Columns to show, in a disclosure: Escape or a click outside closes it. Title always stays. */
function ColumnsPicker({ columns, onChange }) {
    const { t } = useTranslation();
    const [open, setOpen] = useState(false);
    const panelId = useId();
    const root = useRef(null);
    const button = useRef(null);

    useEffect(() => {
        if (!open) return undefined;
        const outside = (event) => { if (!root.current?.contains(event.target)) setOpen(false); };
        document.addEventListener("pointerdown", outside);
        return () => document.removeEventListener("pointerdown", outside);
    }, [open]);

    const toggle = (column) => onChange(columns.includes(column)
        ? columns.filter((item) => item !== column)
        : COLUMNS.filter((item) => item === column || columns.includes(item)));

    return (
        <div className="jl-wi-columns" ref={root}
            onKeyDown={(event) => { if (event.key === "Escape" && open) { setOpen(false); button.current?.focus(); } }}>
            <button ref={button} type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={open} aria-controls={panelId}
                onClick={() => setOpen((value) => !value)}>
                <i className="bi bi-layout-three-columns" aria-hidden="true"></i> {t("Columns")}
            </button>
            {open && (
                <fieldset id={panelId} className="jl-wi-popover">
                    <legend className="visually-hidden">{t("Columns")}</legend>
                    {COLUMNS.map((column) => (
                        <div className="form-check" key={column}>
                            <input className="form-check-input" type="checkbox" id={`${panelId}-${column}`} checked={columns.includes(column)}
                                disabled={column === "title"} onChange={() => toggle(column)} />
                            <label className="form-check-label" htmlFor={`${panelId}-${column}`}>{t(COLUMN_LABELS[column])}</label>
                        </div>
                    ))}
                </fieldset>
            )}
        </div>
    );
}

/**
 * Filters, grouping, columns and saved views of the table. Each filter offers «any» or one value; active filters
 * show as chips that remove themselves. The result count is announced politely.
 */
export default function ViewControls({
    view, onChange, options, count, total,
    savedViews, activeViewId, onApplyView, onSaveView, onDeleteView,
}) {
    const { t } = useTranslation();
    const ids = useId();
    const [naming, setNaming] = useState(false);
    const [name, setName] = useState("");
    const nameField = useRef(null);
    const { filters } = view;

    useEffect(() => { if (naming) nameField.current?.focus(); }, [naming]);

    const setFilter = (key, value) => onChange({ ...view, filters: { ...filters, [key]: value } });
    const labelOf = (key, value) => {
        if (key === "statuses") return statusLabel(t, value);
        if (key === "priorities") return priorityLabel(t, value);
        if (key === "assignees") return value === "" ? t("Unassigned") : (options.names[value] ?? t("Former member"));
        return t(value);
    };

    const submitName = async (event) => {
        event.preventDefault();
        if (!name.trim()) return;
        if (await onSaveView(name.trim())) { setNaming(false); setName(""); }
    };

    const chips = [
        ...FILTERS.flatMap(({ key, label }) => filters[key].map((value) => ({ id: `${key}:${value}`, text: `${labelOnly(t(label))} ${labelOf(key, value)}`, clear: () => setFilter(key, filters[key].filter((item) => item !== value)) }))),
        ...(filters.overdue ? [{ id: "overdue", text: t("Overdue only"), clear: () => setFilter("overdue", false) }] : []),
        ...(filters.text.trim() ? [{ id: "text", text: labelled(t("Text"), filters.text.trim()), clear: () => setFilter("text", "") }] : []),
    ];

    return (
        <div className="jl-wi-controls">
            <div className="jl-wi-views">
                <label className="visually-hidden" htmlFor={`${ids}-saved`}>{t("Saved view")}</label>
                <select id={`${ids}-saved`} className="form-select form-select-sm jl-wi-saved" value={activeViewId ?? ""}
                    onChange={(event) => onApplyView(event.target.value || null)}>
                    <option value="">{t("Unsaved view")}</option>
                    {savedViews.map((saved) => <option key={saved.id} value={saved.id}>{saved.name}</option>)}
                </select>
                {naming ? (
                    <form className="jl-wi-name" onSubmit={submitName}>
                        <label className="visually-hidden" htmlFor={`${ids}-name`}>{t("Name of the view")}</label>
                        <input id={`${ids}-name`} ref={nameField} className="form-control form-control-sm" maxLength={128}
                            placeholder={t("Name of the view")} value={name} onChange={(event) => setName(event.target.value)}
                            onKeyDown={(event) => { if (event.key === "Escape") { setNaming(false); setName(""); } }} />
                        <button type="submit" className="btn btn-sm btn-primary" disabled={!name.trim()}>{t("Save view")}</button>
                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => { setNaming(false); setName(""); }}>{t("Cancel")}</button>
                    </form>
                ) : (
                    <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => setNaming(true)}>
                        <i className="bi bi-bookmark-plus" aria-hidden="true"></i> {t("Save as view")}
                    </button>
                )}
                {activeViewId && !naming && (
                    <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => onDeleteView(activeViewId)}>
                        <i className="bi bi-trash" aria-hidden="true"></i> {t("Delete view")}
                    </button>
                )}
            </div>

            <div className="jl-wi-filters" role="group" aria-label={t("Filters")}>
                <div className="jl-wi-field jl-wi-search">
                    <label className="form-label" htmlFor={`${ids}-text`}>{t("Text")}</label>
                    <input id={`${ids}-text`} type="search" className="form-control form-control-sm" value={filters.text}
                        placeholder={t("Title or description")} onChange={(event) => setFilter("text", event.target.value)} />
                </div>
                {FILTERS.map(({ key, label }) => (
                    <div className="jl-wi-field" key={key}>
                        <label className="form-label" htmlFor={`${ids}-${key}`}>{t(label)}</label>
                        <select id={`${ids}-${key}`} className="form-select form-select-sm" value={filters[key][0] ?? "\u0000"}
                            onChange={(event) => setFilter(key, event.target.value === "\u0000" ? [] : [event.target.value])}>
                            <option value={"\u0000"}>{t("Any")}</option>
                            {/* A saved view can name a value no task has any more: keep it visible while it filters. */}
                            {[...options[key], ...filters[key].filter((value) => !options[key].includes(value))]
                                .map((value) => <option key={value} value={value}>{labelOf(key, value)}</option>)}
                        </select>
                    </div>
                ))}
                <div className="jl-wi-field">
                    <label className="form-label" htmlFor={`${ids}-group`}>{t("Group by")}</label>
                    <select id={`${ids}-group`} className="form-select form-select-sm" value={view.group ?? ""}
                        onChange={(event) => onChange({ ...view, group: event.target.value || null })}>
                        <option value="">{t("No grouping")}</option>
                        {GROUPS.map((group) => <option key={group} value={group}>{t(COLUMN_LABELS[group])}</option>)}
                    </select>
                </div>
                <div className="form-check form-switch jl-wi-overdue">
                    <input className="form-check-input" type="checkbox" role="switch" id={`${ids}-overdue`} checked={filters.overdue}
                        onChange={(event) => setFilter("overdue", event.target.checked)} />
                    <label className="form-check-label" htmlFor={`${ids}-overdue`}>{t("Overdue only")}</label>
                </div>
                <ColumnsPicker columns={view.columns} onChange={(columns) => onChange({ ...view, columns })} />
            </div>

            <div className="jl-wi-summary">
                <p className="jl-wi-count" aria-live="polite" tabIndex={-1}>{t("{{shown}} of {{total}} tasks", { shown: count, total, count: total })}</p>
                {chips.length > 0 && (
                    <ul className="jl-wi-chips" aria-label={t("Active filters")}>
                        {chips.map((chip) => (
                            <li key={chip.id}>
                                <button type="button" className="jl-wi-chip" onClick={chip.clear} aria-label={t("Remove filter {{filter}}", { filter: chip.text })}>
                                    {chip.text} <i className="bi bi-x" aria-hidden="true"></i>
                                </button>
                            </li>
                        ))}
                    </ul>
                )}
                {hasFilters(filters) && (
                    <button type="button" className="btn btn-sm btn-link" onClick={() => onChange({ ...view, filters: EMPTY_FILTERS })}>
                        {t("Clear filters")}
                    </button>
                )}
            </div>
        </div>
    );
}

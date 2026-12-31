import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useProjectPermissions } from "../../hooks/useProjectPermissions.js";
import { localeTag, labelled } from "../../utils/format.js";
import { money } from "../../utils/finance.js";
import BudgetHistory from "./BudgetHistory.jsx";
import WatchButton from "../collab/WatchButton.jsx";

const CATEGORIES = ["PERSONNEL", "SUPPLIERS", "SOFTWARE", "TRAVEL", "EVENTS", "EQUIPMENT", "OVERHEAD", "MISC"];
const AMOUNTS = ["plannedAmount", "committedAmount", "actualAmount", "forecastAmount"];

/** The alert share of a budget: a whole percent from 1 to 100, checked before it is sent. */
function ThresholdField({ budget, editable, onSave }) {
    const { t } = useTranslation();
    const [value, setValue] = useState(String(budget.alertThreshold ?? 80));
    const number = Number(value);
    const valid = /^\d{1,3}$/.test(value.trim()) && number >= 1 && number <= 100;
    const id = `fin-threshold-${budget.id}`;
    return (
        <form className="fin-threshold" onSubmit={(e) => { e.preventDefault(); if (valid) onSave(number); }}>
            <label htmlFor={id} className="fin-threshold-label">{t("finance.threshold.label")}</label>
            <div className="fin-threshold-row">
                <input id={id} className="form-control form-control-sm" inputMode="numeric" value={value} readOnly={!editable}
                    onChange={(e) => setValue(e.target.value)} aria-invalid={!valid || undefined}
                    aria-describedby={`${id}-help${valid ? "" : ` ${id}-error`}`} />
                {editable && <button type="submit" className="btn btn-sm btn-outline-primary" disabled={!valid || number === budget.alertThreshold}>
                    {t("finance.threshold.save")}</button>}
            </div>
            <p id={`${id}-help`} className="fin-threshold-help">{t("finance.threshold.help")}</p>
            {!valid && <p id={`${id}-error`} className="fin-threshold-error">{t("finance.threshold.invalid")}</p>}
        </form>
    );
}

const sum = (lines, field) => lines.reduce((total, line) => total + (Number(line[field]) || 0), 0);

/** A number cell that saves when it is left, or plain text when it cannot be changed. */
function AmountCell({ value, editable, label, onSave, currency }) {
    const [draft, setDraft] = useState(value ?? "");
    useEffect(() => setDraft(value ?? ""), [value]);
    if (!editable) return <td className="fin-amount">{value == null ? "" : money(value, currency)}</td>;
    return (
        <td className="fin-amount">
            <input type="number" inputMode="decimal" min="0" step="0.01" className="form-control form-control-sm fin-cell-input"
                aria-label={label} value={draft} onChange={(e) => setDraft(e.target.value)}
                onBlur={() => {
                    const next = draft === "" ? null : Number(draft);
                    if (next !== (value ?? null)) onSave(next);
                }} />
        </td>
    );
}

/**
 * The budgets of a project: one in force (approved), drafts and revisions, and the superseded versions kept read
 * only. The figures on top are those of the selected budget: planned, committed, spent and what is left.
 */
export default function BudgetTab({ projectId, userId }) {
    const { t } = useTranslation();
    const modal = useModal();
    const canWrite = useProjectPermissions(projectId, userId)("BUDGET_WRITE");
    const [budgets, setBudgets] = useState([]);
    const [selectedId, setSelectedId] = useState(null);
    const [lines, setLines] = useState([]);
    const [showHistory, setShowHistory] = useState(false);
    const [historyKey, setHistoryKey] = useState(0);
    const selectedRef = useRef(selectedId);
    selectedRef.current = selectedId;

    const selected = budgets.find((b) => b.id === selectedId) || null;
    const status = selected?.status;
    const draft = status === "DRAFT";
    const approved = status === "APPROVED";
    const currency = selected?.currency || "EUR";
    const source = selected?.previousVersionId ? budgets.find((b) => b.id === selected.previousVersionId) : null;
    const successor = selected ? budgets.find((b) => b.previousVersionId === selected.id) : null;

    const loadLines = useCallback(async (budgetId) => {
        if (!budgetId) { setLines([]); return; }
        try {
            setLines((await librepm.financeLinesList(projectId, budgetId)) || []);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, t]);

    const load = useCallback(async (focusId) => {
        try {
            const list = (await librepm.financeBudgetsList(projectId)) || [];
            setBudgets(list);
            const keep = focusId || (list.some((b) => b.id === selectedRef.current) ? selectedRef.current : null);
            const next = keep || (list.find((b) => b.status === "APPROVED") || list[0])?.id || null;
            setSelectedId(next);
            await loadLines(next);
            setHistoryKey((k) => k + 1);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, loadLines, t]);

    useEffect(() => { selectedRef.current = null; setSelectedId(null); setLines([]); load(); }, [load]);

    const act = async (work, success) => {
        try {
            const result = await work();
            if (success) toast.success(success);
            return result;
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
            return undefined;
        }
    };

    const createBudget = async () => {
        const created = await act(() => librepm.financeBudgetCreate(projectId, { name: t("Budget") }), t("Budget created"));
        if (created) load(created.id);
    };
    const approve = async () => {
        const ok = await modal.confirm({ title: t("Approve this budget?"),
            message: source ? t("Version {{version}} is replaced and its costs move to this budget. Planned figures are then locked.", { version: source.version })
                : t("Planned figures are then locked: to change them you create a revision."),
            confirmLabel: t("Approve") });
        if (ok && await act(() => librepm.financeBudgetApprove(projectId, selected.id), t("Budget approved"))) load(selected.id);
    };
    const revise = async () => {
        const created = await act(() => librepm.financeBudgetNewVersion(projectId, selected.id), t("Revision created"));
        if (created) load(created.id);
    };
    const removeBudget = async () => {
        const ok = await modal.confirm({ title: t("Delete this budget?"),
            message: t("{{name}} and its lines are deleted, with the costs recorded on them.", { name: selected.name }),
            danger: true, confirmLabel: t("Delete") });
        if (ok && await act(() => librepm.financeBudgetDelete(projectId, selected.id), t("Budget deleted")) !== undefined) {
            selectedRef.current = null;
            load();
        }
    };
    const rename = async (name) => {
        if (!name.trim() || name.trim() === selected.name) return;
        if (await act(() => librepm.financeBudgetUpdate(projectId, selected.id, { name: name.trim() }))) load(selected.id);
    };

    const addLine = async () => {
        const line = await act(() => librepm.financeLineCreate(projectId, selected.id, { name: t("New budget line"), category: "MISC", plannedAmount: 0 }));
        if (line) { setLines((prev) => [...prev, line]); setHistoryKey((k) => k + 1); }
    };
    const updateLine = async (line, change) => {
        const updated = await act(() => librepm.financeLineUpdate(projectId, line.id, change));
        if (updated) { setLines((prev) => prev.map((l) => (l.id === line.id ? updated : l))); setHistoryKey((k) => k + 1); }
        else loadLines(selected.id);
    };
    const removeLine = async (line) => {
        const ok = await modal.confirm({ title: t("Delete this line?"),
            message: t("{{name}} is deleted, with the costs recorded on it.", { name: line.name }), danger: true, confirmLabel: t("Delete") });
        if (ok && await act(() => librepm.financeLineDelete(projectId, line.id)) !== undefined) {
            setLines((prev) => prev.filter((l) => l.id !== line.id));
            setHistoryKey((k) => k + 1);
        }
    };

    const totals = useMemo(() => {
        const planned = sum(lines, "plannedAmount");
        const committed = sum(lines, "committedAmount");
        const spent = sum(lines, "actualAmount");
        return { planned, committed, spent, available: planned - spent - committed };
    }, [lines]);

    const statusLabel = (b) => t(`finance.budgetStatus.${b.status}`, { defaultValue: b.status });
    const editPlan = canWrite && draft;
    const editProgress = canWrite && (draft || approved);

    return (
        <div className="fin-tab">
            <div className="fin-toolbar">
                {budgets.length > 0 && (
                    <div className="fin-picker">
                        <label className="form-label" htmlFor="fin-budget">{t("Budget")}</label>
                        <select id="fin-budget" className="form-select form-select-sm" value={selectedId || ""}
                            onChange={(e) => { setSelectedId(e.target.value); loadLines(e.target.value); setHistoryKey((k) => k + 1); }}>
                            {budgets.map((b) => <option key={b.id} value={b.id}>{`${b.name} · v${b.version} · ${statusLabel(b)}`}</option>)}
                        </select>
                    </div>
                )}
                <div className="fin-actions">
                    {canWrite && draft && <button type="button" className="btn btn-sm btn-primary" onClick={approve}>
                        <i className="bi bi-check2-circle me-1" aria-hidden="true"></i>{t("Approve")}</button>}
                    {canWrite && approved && !successor && <button type="button" className="btn btn-sm btn-primary" onClick={revise}>
                        <i className="bi bi-journal-plus me-1" aria-hidden="true"></i>{t("New revision")}</button>}
                    {selected && <WatchButton projectId={projectId} kind="BUDGET" entityId={selected.id} />}
                    {selected && <button type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={showHistory}
                        aria-controls="fin-history" onClick={() => setShowHistory((v) => !v)}>
                        <i className="bi bi-clock-history me-1" aria-hidden="true"></i>{t("History")}</button>}
                    {canWrite && draft && <button type="button" className="btn btn-sm btn-outline-danger" onClick={removeBudget}>
                        <i className="bi bi-trash me-1" aria-hidden="true"></i>{t("Delete budget")}</button>}
                    {canWrite && <button type="button" className="btn btn-sm btn-outline-primary" onClick={createBudget}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("New Budget")}</button>}
                </div>
            </div>

            {!selected ? (
                <p className="text-muted">{canWrite ? t("No budget yet: create one to plan the project's spending.") : t("No budget yet.")}</p>
            ) : (
                <>
                    <div className="fin-head">
                        {editPlan ? (
                            <input className="form-control fin-title-input" aria-label={t("Budget name")} defaultValue={selected.name}
                                key={selected.id + selected.name} onBlur={(e) => rename(e.target.value)} />
                        ) : <h2 className="fin-title">{selected.name}</h2>}
                        <span className={`fin-status is-${status.toLowerCase()}`}>{`v${selected.version} · ${statusLabel(selected)}`}</span>
                    </div>
                    <p className="fin-note" role="note">
                        <i className={`bi ${draft ? "bi-pencil-square" : approved ? "bi-lock" : "bi-archive"}`} aria-hidden="true"></i>
                        {draft && (source ? t("Revision of version {{version}}: approving it replaces the budget in force and moves its costs here.", { version: source.version })
                            : t("Draft: everything can change until it is approved."))}
                        {approved && t("In force since {{date}}: planned figures are locked. Committed and forecast amounts still change; create a revision to change the plan.",
                            { date: selected.approvedAt ? new Date(selected.approvedAt).toLocaleDateString(localeTag()) : "" })}
                        {status === "SUPERSEDED" && t("Replaced by a later version: read only.")}
                    </p>

                    <dl className="fin-summary" aria-label={t("Budget summary")}>
                        <div><dt>{t("Planned")}</dt><dd>{money(totals.planned, currency)}</dd></div>
                        <div><dt>{t("Committed")}</dt><dd>{money(totals.committed, currency)}</dd></div>
                        <div><dt>{t("Spent")}</dt><dd>{money(totals.spent, currency)}</dd></div>
                        <div className={totals.available < 0 ? "is-over" : ""}>
                            <dt>{t("Available")}</dt>
                            <dd>{money(totals.available, currency)}{totals.available < 0 && <span className="visually-hidden"> {t("over budget")}</span>}</dd>
                        </div>
                    </dl>

                    {status !== "SUPERSEDED" && <ThresholdField key={selected.id + selected.alertThreshold} budget={selected} editable={canWrite}
                        onSave={(value) => act(() => librepm.financeBudgetThreshold(projectId, selected.id, value), t("finance.threshold.saved"))
                            .then((saved) => { if (saved) load(selected.id); })} />}

                    {showHistory && <BudgetHistory id="fin-history" projectId={projectId} budgetId={selected.id} refreshKey={historyKey} />}

                    <div className="table-responsive">
                        <table className="table table-sm align-middle fin-table">
                            <caption className="visually-hidden">{t("Budget lines")}</caption>
                            <thead>
                                <tr className="small">
                                    <th scope="col">{t("Name")}</th>
                                    <th scope="col">{t("Category")}</th>
                                    <th scope="col" className="text-end">{t("Quantity")}</th>
                                    <th scope="col" className="text-end">{t("Unit cost")}</th>
                                    <th scope="col" className="text-end">{t("Planned")}</th>
                                    <th scope="col" className="text-end">{t("Committed")}</th>
                                    <th scope="col" className="text-end" aria-describedby="finance-actual-hint">{t("Actual")}</th>
                                    <th scope="col" className="text-end">{t("Forecast")}</th>
                                    <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                                </tr>
                            </thead>
                            <tbody>
                                {lines.map((line) => {
                                    const fromUnits = line.quantity != null && line.unitCost != null;
                                    return (
                                        <tr key={line.id}>
                                            <td>{editPlan ? (
                                                <input className="form-control form-control-sm fin-cell-input fin-cell-name" aria-label={t("Name")} defaultValue={line.name}
                                                    key={line.name} onBlur={(e) => e.target.value.trim() && e.target.value !== line.name && updateLine(line, { name: e.target.value.trim() })} />
                                            ) : line.name}</td>
                                            <td>{editPlan ? (
                                                <select aria-label={t("Category")} className="form-select form-select-sm fin-cell-input" value={line.category}
                                                    onChange={(e) => updateLine(line, { category: e.target.value })}>
                                                    {CATEGORIES.map((c) => <option key={c} value={c}>{t(`finance.category.${c}`)}</option>)}
                                                </select>
                                            ) : t(`finance.category.${line.category}`)}</td>
                                            {editPlan ? (
                                                <AmountCell value={line.quantity} editable label={t("Quantity of {{name}}", { name: line.name })}
                                                    onSave={(v) => updateLine(line, { quantity: v })} />
                                            ) : <td className="fin-amount">{line.quantity == null ? "" : line.quantity.toLocaleString(localeTag())}</td>}
                                            <AmountCell value={line.unitCost} editable={editPlan} currency={currency} label={t("Unit cost of {{name}}", { name: line.name })}
                                                onSave={(v) => updateLine(line, { unitCost: v })} />
                                            <AmountCell value={line.plannedAmount} editable={editPlan && !fromUnits} currency={currency}
                                                label={t("Planned for {{name}}", { name: line.name })} onSave={(v) => updateLine(line, { plannedAmount: v ?? 0 })} />
                                            <AmountCell value={line.committedAmount} editable={editProgress} currency={currency}
                                                label={t("Committed for {{name}}", { name: line.name })} onSave={(v) => updateLine(line, { committedAmount: v ?? 0 })} />
                                            <td className="fin-amount">{money(line.actualAmount, currency)}</td>
                                            <AmountCell value={line.forecastAmount} editable={editProgress} currency={currency}
                                                label={t("Forecast for {{name}}", { name: line.name })} onSave={(v) => updateLine(line, { forecastAmount: v ?? 0 })} />
                                            <td className="text-end">
                                                {editPlan && <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: line.name })}
                                                    onClick={() => removeLine(line)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                            </td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                            <tfoot>
                                <tr className="fw-semibold">
                                    <th scope="row" colSpan={4}>{t("Total")}</th>
                                    {AMOUNTS.map((field) => <td key={field} className="fin-amount">{money(sum(lines, field), currency)}</td>)}
                                    <td></td>
                                </tr>
                            </tfoot>
                        </table>
                    </div>
                    <p id="finance-actual-hint" className="form-text">
                        {t("Actual amounts come from the recorded costs")}{editPlan && `. ${t("With quantity and unit cost, the planned amount is their product.")}`}
                    </p>
                    {editPlan && <button type="button" className="btn btn-sm btn-outline-primary" onClick={addLine}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add Line")}</button>}
                </>
            )}
        </div>
    );
}

import { useCallback, useEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useProjectPermissions } from "../../hooks/useProjectPermissions.js";
import { localeTag, labelled } from "../../utils/format.js";
import { localDay } from "../../utils/time-tracking.js";
import { money } from "../../utils/finance.js";

const emptyCost = (lineId = "") => ({ budgetLineId: lineId, costDate: localDay(), amount: "", description: "" });

/** Fields of a cost, shared by "record a cost" and the edit of one. */
function CostFields({ idPrefix, value, onChange, budgets, t }) {
    const set = (field) => (event) => onChange({ ...value, [field]: event.target.value });
    return (
        <>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-line`}>{t("Budget line")}</label>
                <select id={`${idPrefix}-line`} className="form-select" value={value.budgetLineId} onChange={set("budgetLineId")} required>
                    <option value="">{t("Choose a line")}</option>
                    {budgets.map(({ budget, lines }) => (
                        <optgroup key={budget.id} label={`${budget.name} (v${budget.version})`}>
                            {lines.map((line) => <option key={line.id} value={line.id}>{line.name}</option>)}
                        </optgroup>
                    ))}
                </select>
            </div>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-date`}>{t("Date")}</label>
                <input id={`${idPrefix}-date`} type="date" className="form-control" value={value.costDate} onChange={set("costDate")} required />
            </div>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-amount`}>{t("Amount")}</label>
                <input id={`${idPrefix}-amount`} type="number" inputMode="decimal" min="0" step="0.01" className="form-control"
                    value={value.amount} onChange={set("amount")} required />
            </div>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-description`}>{t("Description")}</label>
                <input id={`${idPrefix}-description`} type="text" maxLength={500} className="form-control"
                    value={value.description} onChange={set("description")} required />
            </div>
        </>
    );
}

/**
 * Costs actually spent, each on a budget line: recording, correcting (also moving it to another line) and deleting one
 * updates the actual amount of the lines at once.
 */
export default function CostsTab({ projectId, userId }) {
    const { t } = useTranslation();
    const modal = useModal();
    const canWrite = useProjectPermissions(projectId, userId)("COST_WRITE");
    const [budgets, setBudgets] = useState([]);
    const [costs, setCosts] = useState([]);
    const [loading, setLoading] = useState(true);
    const [draft, setDraft] = useState(emptyCost);
    const [editing, setEditing] = useState(null);

    const load = useCallback(async () => {
        try {
            const list = await librepm.financeBudgetsList(projectId);
            const withLines = await Promise.all((list || []).map(async (budget) => ({
                budget, lines: (await librepm.financeLinesList(projectId, budget.id)) || [],
            })));
            setBudgets(withLines);
            setCosts((await librepm.financeCostsList(projectId)) || []);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        } finally {
            setLoading(false);
        }
    }, [projectId, t]);

    useEffect(() => { setLoading(true); load(); }, [load]);

    // Costs go on drafts and on the budget in force; superseded versions are read only.
    const open = useMemo(() => budgets.filter(({ budget }) => budget.status !== "SUPERSEDED"), [budgets]);
    const lineNames = useMemo(() => new Map(budgets.flatMap(({ lines }) => lines.map((l) => [l.id, l.name]))), [budgets]);
    const ready = (cost) => cost.budgetLineId && cost.costDate && cost.description.trim() && Number(cost.amount) >= 0 && cost.amount !== "";
    const body = (cost) => ({ budgetLineId: cost.budgetLineId, costDate: cost.costDate, amount: Number(cost.amount),
        description: cost.description.trim() });

    const record = async (event) => {
        event.preventDefault();
        if (!ready(draft)) { toast.warn(t("Fill in line, date, amount and description.")); return; }
        try {
            await librepm.financeCostRecord(projectId, body(draft));
            setDraft(emptyCost(draft.budgetLineId));
            // The list shows the new cost before the confirmation says so.
            await load();
            toast.success(t("Cost recorded"));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const saveEdit = async (event) => {
        event.preventDefault();
        if (!ready(editing)) { toast.warn(t("Fill in line, date, amount and description.")); return; }
        try {
            await librepm.financeCostUpdate(projectId, editing.id, body(editing));
            setEditing(null);
            await load();
            toast.success(t("Cost updated"));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const remove = async (cost) => {
        const ok = await modal.confirm({ title: t("Delete this cost?"),
            message: t("{{amount}} leaves the actual amount of {{line}}.", { amount: money(cost.amount, cost.currency), line: lineNames.get(cost.budgetLineId) || "" }),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.financeCostDelete(projectId, cost.id);
            await load();
            toast.success(t("Cost deleted"));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    if (loading) return <div className="d-flex justify-content-center py-4" role="status"><div className="spinner-border text-primary"></div><span className="visually-hidden">{t("Loading")}</span></div>;
    const hasLines = open.some(({ lines }) => lines.length > 0);

    return (
        <div className="d-grid gap-4">
            {!canWrite ? null : hasLines ? (
                <form className="time-panel" onSubmit={record} aria-labelledby="cost-new-title" noValidate>
                    <h2 className="time-panel-title" id="cost-new-title"><i className="bi bi-receipt" aria-hidden="true"></i>{t("Record a cost")}</h2>
                    <div className="cost-form">
                        <CostFields idPrefix="cost-new" value={draft} onChange={setDraft} budgets={open} t={t} />
                        <div><button type="submit" className="btn btn-primary w-100"><i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Record")}</button></div>
                    </div>
                </form>
            ) : (
                <p className="text-muted">{t("Costs are recorded on a budget line: add a line to a budget first.")}</p>
            )}

            {costs.length === 0 ? (
                <p className="text-muted mb-0">{t("No costs recorded yet.")}</p>
            ) : (
                <div className="table-responsive">
                    <table className="table table-sm align-middle cost-table">
                        <caption className="visually-hidden">{t("Costs")}</caption>
                        <thead>
                            <tr className="small">
                                <th scope="col">{t("Date")}</th>
                                <th scope="col">{t("Budget line")}</th>
                                <th scope="col">{t("Description")}</th>
                                <th scope="col" className="text-end">{t("Amount")}</th>
                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                            </tr>
                        </thead>
                        <tbody>
                            {costs.map((cost) => editing?.id === cost.id ? (
                                <tr key={cost.id}>
                                    <td colSpan={5}>
                                        <form className="cost-form" onSubmit={saveEdit} aria-label={t("Edit {{name}}", { name: cost.description })} noValidate>
                                            <CostFields idPrefix={`cost-edit-${cost.id}`} value={editing} onChange={setEditing} budgets={open} t={t} />
                                            <div className="d-flex gap-2">
                                                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setEditing(null)}>{t("Cancel")}</button>
                                                <button type="submit" className="btn btn-sm btn-primary">{t("Save Changes")}</button>
                                            </div>
                                        </form>
                                    </td>
                                </tr>
                            ) : (
                                <tr key={cost.id} data-testid="cost-row">
                                    <td>{cost.costDate ? new Date(`${cost.costDate}T00:00:00`).toLocaleDateString(localeTag()) : ""}</td>
                                    <td>{lineNames.get(cost.budgetLineId) || ""}</td>
                                    <td>{cost.description}</td>
                                    <td className="cost-amount">{money(cost.amount, cost.currency)}</td>
                                    <td className="text-end text-nowrap">
                                        {canWrite && <>
                                        <button type="button" className="btn btn-sm btn-link" aria-label={t("Edit {{name}}", { name: cost.description })}
                                            onClick={() => setEditing({ id: cost.id, budgetLineId: cost.budgetLineId, costDate: cost.costDate || localDay(),
                                                amount: String(cost.amount), description: cost.description || "" })}>
                                            <i className="bi bi-pencil" aria-hidden="true"></i>
                                        </button>
                                        <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: cost.description })}
                                            onClick={() => remove(cost)}>
                                            <i className="bi bi-trash" aria-hidden="true"></i>
                                        </button>
                                        </>}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
}

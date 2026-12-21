import React, { useCallback, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useProjectPermissions } from "../../hooks/useProjectPermissions.js";
import { labelled } from "../../utils/format.js";

const FUND_TYPES = ["INTERNAL", "GRANT", "SPONSOR", "DONATION", "CO_FUNDING"];
const STATUSES = ["ACTIVE", "PENDING", "EXHAUSTED", "CANCELLED"];

/** Who funds the project: each source is edited in place and saved when a cell is left; read only without the permission. */
export default function FundingTab({ projectId, userId }) {
    const { t } = useTranslation();
    const modal = useModal();
    const canWrite = useProjectPermissions(projectId, userId)("BUDGET_WRITE");
    const [funding, setFunding] = useState([]);
    // The values the server holds, so leaving an unchanged cell saves nothing.
    const stored = useRef(new Map());
    const keep = (list) => { list.forEach((f) => stored.current.set(f.id, f)); return list; };

    const load = useCallback(async () => {
        try {
            setFunding(keep((await librepm.financeFundingList(projectId)) || []));
        } catch (e) { toast.error(labelled(t("Error loading data"), e.message)); }
    }, [projectId, t]);

    useEffect(() => { load(); }, [load]);

    const local = (id, change) => setFunding((prev) => prev.map((x) => (x.id === id ? { ...x, ...change } : x)));

    const add = async () => {
        try {
            const f = await librepm.financeFundingCreate(projectId, { name: t("New funding source"), type: "INTERNAL" });
            setFunding((prev) => [...prev, ...keep([f])]);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    /** Saves a changed value; a refused one goes back to what the server holds. */
    const save = async (id, field, value) => {
        if ((stored.current.get(id)?.[field] ?? "") === (value ?? "")) return;
        try {
            const [updated] = keep([await librepm.financeFundingUpdate(projectId, id, { [field]: value })]);
            setFunding((prev) => prev.map((f) => (f.id === id ? updated : f)));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
            const previous = stored.current.get(id);
            if (previous) setFunding((prev) => prev.map((f) => (f.id === id ? previous : f)));
        }
    };

    const remove = async (f) => {
        const ok = await modal.confirm({ title: t("Delete this funding source?"),
            message: t("{{name}} is deleted, with what it allocates to the budget lines.", { name: f.name }), danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.financeFundingDelete(projectId, f.id);
            setFunding((prev) => prev.filter((x) => x.id !== f.id));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const text = (f, field, label, extra = {}) => (
        <input aria-label={label} className="form-control form-control-sm fin-cell-input" value={f[field] || ""} {...extra}
            onChange={(e) => local(f.id, { [field]: e.target.value })} onBlur={(e) => save(f.id, field, e.target.value)} />
    );
    const choice = (f, field, label, options, labelOf) => (
        <select aria-label={label} className="form-select form-select-sm fin-cell-input" value={f[field] || options[0]}
            onChange={(e) => { local(f.id, { [field]: e.target.value }); save(f.id, field, e.target.value); }}>
            {options.map((o) => <option key={o} value={o}>{labelOf(o)}</option>)}
        </select>
    );

    return (
        <fieldset disabled={!canWrite} className="fin-tab">
            <legend className="visually-hidden">{t("Funding")}</legend>
            {canWrite && (
                <div>
                    <button type="button" className="btn btn-sm btn-primary" onClick={add}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add Funding Source")}
                    </button>
                </div>
            )}
            {funding.length === 0 ? (
                <p className="text-muted mb-0">{t("No funding sources")}</p>
            ) : (
                <div className="table-responsive">
                    <table className="table table-sm align-middle fin-table">
                        <caption className="visually-hidden">{t("Funding")}</caption>
                        <thead>
                            <tr className="small">
                                <th scope="col">{t("Name")}</th>
                                <th scope="col">{t("Type")}</th>
                                <th scope="col" className="text-end">{t("Total Amount")}</th>
                                <th scope="col">{t("Currency")}</th>
                                <th scope="col">{t("Status")}</th>
                                <th scope="col">{t("Contact Name")}</th>
                                <th scope="col">{t("Contact Email")}</th>
                                <th scope="col">{t("Restricted")}</th>
                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                            </tr>
                        </thead>
                        <tbody>
                            {funding.map((f) => (
                                <React.Fragment key={f.id}>
                                    <tr>
                                        <td>{text(f, "name", t("Name"))}</td>
                                        <td>{choice(f, "type", t("Type"), FUND_TYPES, (o) => t(`finance.fundType.${o}`))}</td>
                                        <td className="fin-amount">
                                            <input aria-label={t("Total")} type="number" inputMode="decimal" min="0" step="0.01" className="form-control form-control-sm fin-cell-input"
                                                value={f.totalAmount ?? ""} onChange={(e) => local(f.id, { totalAmount: e.target.value })}
                                                onBlur={(e) => save(f.id, "totalAmount", Number(e.target.value) || 0)} />
                                        </td>
                                        <td>{text(f, "currency", t("Currency"), { maxLength: 3, size: 4 })}</td>
                                        <td>{choice(f, "status", t("Status"), STATUSES, (o) => t(`finance.fundingStatus.${o}`))}</td>
                                        <td>{text(f, "contactName", t("Contact"))}</td>
                                        <td>{text(f, "contactEmail", t("Email"), { type: "email" })}</td>
                                        <td className="text-center">
                                            <input aria-label={t("Restricted")} type="checkbox" className="form-check-input" checked={f.restricted || false}
                                                onChange={(e) => { local(f.id, { restricted: e.target.checked }); save(f.id, "restricted", e.target.checked); }} />
                                        </td>
                                        <td className="text-end">
                                            {canWrite && <button type="button" aria-label={t("Delete {{name}}", { name: f.name })} className="btn btn-sm btn-link text-danger"
                                                onClick={() => remove(f)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                        </td>
                                    </tr>
                                    {f.restricted && (
                                        <tr>
                                            <td colSpan={9} className="pt-0">
                                                <div className="d-flex align-items-center gap-2">
                                                    <i className="bi bi-lock" aria-hidden="true"></i>
                                                    {text(f, "restrictionDescription", t("Restriction description..."), { placeholder: t("Restriction description...") })}
                                                </div>
                                            </td>
                                        </tr>
                                    )}
                                </React.Fragment>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </fieldset>
    );
}

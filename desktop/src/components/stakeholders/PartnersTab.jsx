import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useInlineRows } from "../../hooks/useInlineRows.js";
import { AmountCell, ChoiceCell, TextCell } from "../InlineCells.jsx";
import { ReadOnlyCells } from "../../context/readOnlyCells.js";
import { labelled } from "../../utils/format.js";

const ROLES = ["COORDINATOR", "PARTNER", "ASSOCIATE", "SUBCONTRACTOR"];

/** The organisations that carry out the project together: role, contact and share of the budget. */
export default function PartnersTab({ projectId, canWrite }) {
    const { t } = useTranslation();
    const modal = useModal();
    const partners = useInlineRows((id, change) => librepm.partnerUpdate(projectId, id, change));
    const { replace } = partners;
    const [draft, setDraft] = useState("");

    const load = useCallback(async () => {
        try {
            replace(await librepm.partnersList(projectId));
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, replace, t]);

    useEffect(() => { load(); }, [load]);

    const add = async (event) => {
        event.preventDefault();
        try {
            partners.add(await librepm.partnerCreate(projectId, { name: draft }));
            setDraft("");
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (p) => {
        const ok = await modal.confirm({ title: t("Delete this partner?"), message: p.name, danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.partnerDelete(projectId, p.id);
            partners.remove(p.id);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    return (
        <ReadOnlyCells.Provider value={!canWrite}>
            <div className="fin-tab">
                {canWrite && (
                    <form className="grant-add" onSubmit={add}>
                        <div className="grant-add-wide">
                            <label className="form-label" htmlFor="partner-new">{t("New partner")}</label>
                            <input id="partner-new" className="form-control" value={draft} onChange={(e) => setDraft(e.target.value)} required />
                        </div>
                        <button type="submit" className="btn btn-primary" disabled={!draft.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </form>
                )}
                {partners.rows.length === 0 ? (
                    <p className="text-muted mb-0">{t("No partners")}</p>
                ) : (
                    <div className="table-responsive">
                        <table className="table table-sm align-middle fin-table">
                            <caption className="visually-hidden">{t("Partner Organisations")}</caption>
                            <thead>
                                <tr className="small">
                                    <th scope="col">{t("Name")}</th>
                                    <th scope="col">{t("Country")}</th>
                                    <th scope="col">{t("Role")}</th>
                                    <th scope="col">{t("Contact")}</th>
                                    <th scope="col">{t("Email")}</th>
                                    <th scope="col" className="text-end">{t("Budget Share")}</th>
                                    <th scope="col">{t("Notes")}</th>
                                    <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                                </tr>
                            </thead>
                            <tbody>
                                {partners.rows.map((p) => (
                                    <tr key={p.id} data-testid="partner-row">
                                        <td className="fin-cell-name"><TextCell rows={partners} row={p} field="name" label={t("Name")} required /></td>
                                        <td><TextCell rows={partners} row={p} field="country" label={t("Country")} /></td>
                                        <td><ChoiceCell rows={partners} row={p} field="roleInProject" label={t("Role")} options={ROLES}
                                            labelOf={(o) => t(`stakeholder.partnerRole.${o}`)} /></td>
                                        <td><TextCell rows={partners} row={p} field="contactPerson" label={t("Contact")} /></td>
                                        <td><TextCell rows={partners} row={p} field="contactEmail" type="email" label={t("Email")} /></td>
                                        <td className="fin-amount"><AmountCell rows={partners} row={p} field="budgetShare" label={t("Budget Share")} /></td>
                                        <td><TextCell rows={partners} row={p} field="notes" label={t("Notes")} /></td>
                                        <td className="text-end">
                                            {canWrite && <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: p.name })}
                                                onClick={() => remove(p)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </ReadOnlyCells.Provider>
    );
}

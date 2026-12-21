import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useInlineRows } from "../../hooks/useInlineRows.js";
import { money } from "../../utils/finance.js";
import { AmountCell, CheckCell, ChoiceCell, DateCell, TextCell } from "../InlineCells.jsx";
import { ReadOnlyCells } from "../../context/readOnlyCells.js";
import { labelled } from "../../utils/format.js";

const TYPES = ["INDIVIDUAL", "FOUNDATION", "CORPORATE", "GOVERNMENT", "OTHER"];

/**
 * Donors and what each one gave to this project, with any restriction on its use. A donor registered by another
 * project is shown as it is there; here only its donations to this project change.
 */
export default function DonorsTab({ projectId, canWrite }) {
    const { t } = useTranslation();
    const modal = useModal();
    const donors = useInlineRows((id, change) => librepm.donorUpdate(projectId, id, change));
    const donations = useInlineRows((id, change) => librepm.donationUpdate(projectId, id, change));
    const replaceDonors = donors.replace;
    const replaceDonations = donations.replace;
    const [draft, setDraft] = useState("");

    const load = useCallback(async () => {
        try {
            const [list, given] = await Promise.all([librepm.donorsList(projectId), librepm.donationsList(projectId)]);
            replaceDonors(list);
            replaceDonations(given);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, replaceDonors, replaceDonations, t]);

    useEffect(() => { load(); }, [load]);

    const add = async (event) => {
        event.preventDefault();
        try {
            donors.add(await librepm.donorCreate(projectId, { name: draft }));
            setDraft("");
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const addDonation = async (donor) => {
        try {
            donations.add(await librepm.donationCreate(projectId, { donorId: donor.id, amount: 0 }));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (donor) => {
        const ok = await modal.confirm({ title: t("Delete this donor?"), message: t("{{name}} is deleted with its donations.", { name: donor.name }),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.donorDelete(projectId, donor.id);
            donors.remove(donor.id);
            donations.rows.filter((c) => c.donorId === donor.id).forEach((c) => donations.remove(c.id));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const removeDonation = async (c) => {
        const ok = await modal.confirm({ title: t("Delete this donation?"), message: money(c.amount, c.currency),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.donationDelete(projectId, c.id);
            donations.remove(c.id);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    return (
        <ReadOnlyCells.Provider value={!canWrite}>
            <div className="fin-tab">
                {canWrite && (
                    <form className="grant-add" onSubmit={add}>
                        <div className="grant-add-wide">
                            <label className="form-label" htmlFor="donor-new">{t("New donor")}</label>
                            <input id="donor-new" className="form-control" value={draft} onChange={(e) => setDraft(e.target.value)} required />
                        </div>
                        <button type="submit" className="btn btn-primary" disabled={!draft.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </form>
                )}
                {donors.rows.length === 0 && <p className="text-muted mb-0">{t("No donors")}</p>}
                {donors.rows.map((s) => {
                    const own = donations.rows.filter((c) => c.donorId === s.id);
                    return (
                        <section key={s.id} className="time-panel stk-card" aria-label={s.name} data-testid="donor-card">
                            <ReadOnlyCells.Provider value={!canWrite || !s.registeredHere}>
                                <div className="stk-card-head">
                                    <TextCell rows={donors} row={s} field="name" label={t("Name")} className="form-control stk-card-name" required />
                                    <ChoiceCell rows={donors} row={s} field="type" label={t("Type")} options={TYPES} labelOf={(o) => t(`stakeholder.donorType.${o}`)} />
                                    {canWrite && s.registeredHere && (
                                        <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: s.name })}
                                            onClick={() => remove(s)}><i className="bi bi-trash" aria-hidden="true"></i></button>
                                    )}
                                </div>
                                {!s.registeredHere && (
                                    <p className="fin-note"><i className="bi bi-info-circle" aria-hidden="true"></i>
                                        {t("Registered by another project: here only its donations to this project can change.")}</p>
                                )}
                                <div className="stk-fields">
                                    <TextCell rows={donors} row={s} field="organization" label={t("Organization")} placeholder={t("Organization")} />
                                    <TextCell rows={donors} row={s} field="phone" type="tel" label={t("Phone")} placeholder={t("Phone")} />
                                    <TextCell rows={donors} row={s} field="email" type="email" label={t("Email")} placeholder={t("Email")} />
                                    <TextCell rows={donors} row={s} field="notes" label={t("Notes")} placeholder={t("Notes")} />
                                </div>
                            </ReadOnlyCells.Provider>
                            <h3 className="stk-subtitle">{t("Donations")}</h3>
                            {own.length > 0 && (
                                <div className="table-responsive">
                                    <table className="table table-sm align-middle fin-table mb-2">
                                        <caption className="visually-hidden">{t("Donations of {{name}}", { name: s.name })}</caption>
                                        <thead>
                                            <tr className="small">
                                                <th scope="col">{t("Date")}</th>
                                                <th scope="col" className="text-end">{t("Amount")}</th>
                                                <th scope="col">{t("Currency")}</th>
                                                <th scope="col">{t("Restricted")}</th>
                                                <th scope="col">{t("Restriction")}</th>
                                                <th scope="col">{t("Notes")}</th>
                                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {own.map((c) => (
                                                <tr key={c.id} data-testid="donation-row">
                                                    <td><DateCell rows={donations} row={c} field="donationDate" label={t("Date")} /></td>
                                                    <td className="fin-amount"><AmountCell rows={donations} row={c} field="amount" label={t("Amount")} /></td>
                                                    <td><TextCell rows={donations} row={c} field="currency" label={t("Currency")} maxLength={3} size={4} /></td>
                                                    <td className="text-center"><CheckCell rows={donations} row={c} field="isRestricted" label={t("Restricted")} /></td>
                                                    <td><TextCell rows={donations} row={c} field="restrictionDescription" label={t("Restriction")} disabled={!canWrite || !c.isRestricted} /></td>
                                                    <td><TextCell rows={donations} row={c} field="notes" label={t("Notes")} /></td>
                                                    <td className="text-end">
                                                        {canWrite && <button type="button" className="btn btn-sm btn-link text-danger"
                                                            aria-label={t("Delete {{name}}", { name: money(c.amount, c.currency) })}
                                                            onClick={() => removeDonation(c)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                            )}
                            {canWrite && (
                                <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => addDonation(s)}>
                                    <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add donation")}
                                </button>
                            )}
                        </section>
                    );
                })}
            </div>
        </ReadOnlyCells.Provider>
    );
}

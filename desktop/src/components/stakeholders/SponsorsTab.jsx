import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useInlineRows } from "../../hooks/useInlineRows.js";
import { money } from "../../utils/finance.js";
import { AmountCell, ChoiceCell, DateCell, TextCell } from "../InlineCells.jsx";
import { ReadOnlyCells } from "../../context/readOnlyCells.js";
import { labelled } from "../../utils/format.js";

const TYPES = ["CORPORATE", "INDIVIDUAL", "FOUNDATION", "GOVERNMENT", "OTHER"];
const STATUSES = ["PROPOSED", "AGREED", "ACTIVE", "COMPLETED", "WITHDRAWN"];

/**
 * Sponsors and what each one committed to this project. A sponsor registered by another project is shown as it is
 * there; here only its commitments to this project change.
 */
export default function SponsorsTab({ projectId, canWrite }) {
    const { t } = useTranslation();
    const modal = useModal();
    const sponsors = useInlineRows((id, change) => librepm.sponsorUpdate(projectId, id, change));
    const commitments = useInlineRows((id, change) => librepm.sponsorCommitmentUpdate(projectId, id, change));
    const replaceSponsors = sponsors.replace;
    const replaceCommitments = commitments.replace;
    const [draft, setDraft] = useState("");

    const load = useCallback(async () => {
        try {
            const [list, given] = await Promise.all([librepm.sponsorsList(projectId), librepm.sponsorCommitmentsList(projectId)]);
            replaceSponsors(list);
            replaceCommitments(given);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, replaceSponsors, replaceCommitments, t]);

    useEffect(() => { load(); }, [load]);

    const add = async (event) => {
        event.preventDefault();
        try {
            sponsors.add(await librepm.sponsorCreate(projectId, { name: draft }));
            setDraft("");
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const addCommitment = async (sponsor) => {
        try {
            commitments.add(await librepm.sponsorCommitmentCreate(projectId, { sponsorId: sponsor.id, committedAmount: 0 }));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (sponsor) => {
        const ok = await modal.confirm({ title: t("Delete this sponsor?"), message: t("{{name}} is deleted with its commitments.", { name: sponsor.name }),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.sponsorDelete(projectId, sponsor.id);
            sponsors.remove(sponsor.id);
            commitments.rows.filter((c) => c.sponsorId === sponsor.id).forEach((c) => commitments.remove(c.id));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const removeCommitment = async (c) => {
        const ok = await modal.confirm({ title: t("Delete this commitment?"), message: c.description || money(c.committedAmount, c.currency),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.sponsorCommitmentDelete(projectId, c.id);
            commitments.remove(c.id);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    return (
        <ReadOnlyCells.Provider value={!canWrite}>
            <div className="fin-tab">
                {canWrite && (
                    <form className="grant-add" onSubmit={add}>
                        <div className="grant-add-wide">
                            <label className="form-label" htmlFor="sponsor-new">{t("New sponsor")}</label>
                            <input id="sponsor-new" className="form-control" value={draft} onChange={(e) => setDraft(e.target.value)} required />
                        </div>
                        <button type="submit" className="btn btn-primary" disabled={!draft.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </form>
                )}
                {sponsors.rows.length === 0 && <p className="text-muted mb-0">{t("No sponsors")}</p>}
                {sponsors.rows.map((s) => {
                    const own = commitments.rows.filter((c) => c.sponsorId === s.id);
                    return (
                        <section key={s.id} className="time-panel stk-card" aria-label={s.name} data-testid="sponsor-card">
                            <ReadOnlyCells.Provider value={!canWrite || !s.registeredHere}>
                                <div className="stk-card-head">
                                    <TextCell rows={sponsors} row={s} field="name" label={t("Name")} className="form-control stk-card-name" required />
                                    <ChoiceCell rows={sponsors} row={s} field="type" label={t("Type")} options={TYPES} labelOf={(o) => t(`stakeholder.sponsorType.${o}`)} />
                                    {canWrite && s.registeredHere && (
                                        <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: s.name })}
                                            onClick={() => remove(s)}><i className="bi bi-trash" aria-hidden="true"></i></button>
                                    )}
                                </div>
                                {!s.registeredHere && (
                                    <p className="fin-note"><i className="bi bi-info-circle" aria-hidden="true"></i>
                                        {t("Registered by another project: here only its commitments to this project can change.")}</p>
                                )}
                                <div className="stk-fields">
                                    <TextCell rows={sponsors} row={s} field="organization" label={t("Organization")} placeholder={t("Organization")} />
                                    <TextCell rows={sponsors} row={s} field="contactPerson" label={t("Contact")} placeholder={t("Contact")} />
                                    <TextCell rows={sponsors} row={s} field="email" type="email" label={t("Email")} placeholder={t("Email")} />
                                    <TextCell rows={sponsors} row={s} field="notes" label={t("Notes")} placeholder={t("Notes")} />
                                </div>
                            </ReadOnlyCells.Provider>
                            <h3 className="stk-subtitle">{t("Commitments")}</h3>
                            {own.length > 0 && (
                                <div className="table-responsive">
                                    <table className="table table-sm align-middle fin-table mb-2">
                                        <caption className="visually-hidden">{t("Commitments of {{name}}", { name: s.name })}</caption>
                                        <thead>
                                            <tr className="small">
                                                <th scope="col">{t("Description")}</th>
                                                <th scope="col" className="text-end">{t("Amount")}</th>
                                                <th scope="col">{t("Currency")}</th>
                                                <th scope="col">{t("Status")}</th>
                                                <th scope="col">{t("Agreement Date")}</th>
                                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {own.map((c) => (
                                                <tr key={c.id} data-testid="commitment-row">
                                                    <td className="fin-cell-name"><TextCell rows={commitments} row={c} field="description" label={t("Description")} /></td>
                                                    <td className="fin-amount"><AmountCell rows={commitments} row={c} field="committedAmount" label={t("Amount")} /></td>
                                                    <td><TextCell rows={commitments} row={c} field="currency" label={t("Currency")} maxLength={3} size={4} /></td>
                                                    <td><ChoiceCell rows={commitments} row={c} field="status" label={t("Status")} options={STATUSES}
                                                        labelOf={(o) => t(`stakeholder.commitStatus.${o}`)} /></td>
                                                    <td><DateCell rows={commitments} row={c} field="agreementDate" label={t("Agreement Date")} /></td>
                                                    <td className="text-end">
                                                        {canWrite && <button type="button" className="btn btn-sm btn-link text-danger"
                                                            aria-label={t("Delete {{name}}", { name: c.description || t("Commitment") })}
                                                            onClick={() => removeCommitment(c)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                            )}
                            {canWrite && (
                                <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => addCommitment(s)}>
                                    <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add commitment")}
                                </button>
                            )}
                        </section>
                    );
                })}
            </div>
        </ReadOnlyCells.Provider>
    );
}

import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { useInlineRows } from "../../hooks/useInlineRows.js";
import { labelled } from "../../utils/format.js";
import { orEmpty } from "../../utils/load-failed.js";

const OBLIGATION_TYPES = ["CONTRACTUAL", "GRANT", "REGULATORY", "REPORTING"];
const STATUSES = ["PENDING", "IN_PROGRESS", "COMPLETED"];
const personName = (user) => user?.displayName || user?.username || "";

/**
 * The obligations of the project towards funders and sponsors: what is due, by when, who answers for it, and how many
 * days ahead that person is reminded. An obligation past its deadline and not completed is shown as overdue.
 */
export default function ObligationsTab({ projectId, canWrite }) {
    const { t } = useTranslation();
    const modal = useModal();
    const obligations = useInlineRows((id, change) => librepm.grantObligationUpdate(projectId, id, change));
    const { replace } = obligations;
    const [people, setPeople] = useState([]);
    const [draft, setDraft] = useState({ title: "", deadline: "" });

    const load = useCallback(async () => {
        try {
            const [list, members] = await Promise.all([librepm.grantObligationsList(projectId), librepm.projectMembersList(projectId).catch(orEmpty([]))]);
            replace(list);
            setPeople((members || []).map((m) => m.user).filter(Boolean));
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, replace, t]);

    useEffect(() => { load(); }, [load]);

    const add = async (event) => {
        event.preventDefault();
        try {
            obligations.add(await librepm.grantObligationCreate(projectId, { title: draft.title, deadline: draft.deadline || null, remindDaysBefore: 7 }));
            setDraft({ title: "", deadline: "" });
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (o) => {
        const ok = await modal.confirm({ title: t("Delete this obligation?"), message: o.title, danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.grantObligationDelete(projectId, o.id);
            obligations.remove(o.id);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const { edit, commit } = obligations;
    return (
        <fieldset disabled={!canWrite} className="fin-tab">
            <legend className="visually-hidden">{t("Obligations")}</legend>
            <p className="fin-note"><i className="bi bi-bell" aria-hidden="true"></i>
                {t("The person responsible, or the project owner when nobody is, is reminded the given number of days before the deadline.")}</p>
            {canWrite && (
                <form className="grant-add" onSubmit={add}>
                    <div className="grant-add-wide">
                        <label className="form-label" htmlFor="obligation-title">{t("New obligation")}</label>
                        <input id="obligation-title" className="form-control" value={draft.title} required
                            onChange={(e) => setDraft({ ...draft, title: e.target.value })} />
                    </div>
                    <div>
                        <label className="form-label" htmlFor="obligation-deadline">{t("Deadline")}</label>
                        <input id="obligation-deadline" type="date" className="form-control" value={draft.deadline}
                            onChange={(e) => setDraft({ ...draft, deadline: e.target.value })} />
                    </div>
                    <button type="submit" className="btn btn-primary" disabled={!draft.title.trim()}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                    </button>
                </form>
            )}
            {obligations.rows.length === 0 ? (
                <p className="text-muted mb-0">{t("No obligations")}</p>
            ) : (
                <div className="table-responsive">
                    <table className="table table-sm align-middle fin-table">
                        <caption className="visually-hidden">{t("Obligations")}</caption>
                        <thead>
                            <tr className="small">
                                <th scope="col">{t("Title")}</th>
                                <th scope="col">{t("Type")}</th>
                                <th scope="col">{t("Deadline")}</th>
                                <th scope="col">{t("Remind days before")}</th>
                                <th scope="col">{t("Responsible")}</th>
                                <th scope="col">{t("Status")}</th>
                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                            </tr>
                        </thead>
                        <tbody>
                            {obligations.rows.map((o) => (
                                <tr key={o.id} data-testid="obligation-row">
                                    <td className="fin-cell-name">
                                        <input aria-label={t("Title")} className="form-control form-control-sm fin-cell-input" value={o.title || ""}
                                            onChange={(e) => edit(o.id, { title: e.target.value })} onBlur={(e) => commit(o.id, "title", e.target.value)} />
                                        {o.overdue && <div className="mt-1"><StatusChip tone="danger">{t("Overdue")}</StatusChip></div>}
                                    </td>
                                    <td>
                                        <select aria-label={t("Type")} className="form-select form-select-sm fin-cell-input" value={o.type || ""}
                                            onChange={(e) => commit(o.id, "type", e.target.value || null)}>
                                            <option value="">{t("Not set")}</option>
                                            {OBLIGATION_TYPES.map((type) => <option key={type} value={type}>{t(`grants.oblType.${type}`)}</option>)}
                                        </select>
                                    </td>
                                    <td>
                                        <input aria-label={t("Deadline")} type="date" className="form-control form-control-sm fin-cell-input" value={o.deadline || ""}
                                            onChange={(e) => edit(o.id, { deadline: e.target.value })} onBlur={(e) => commit(o.id, "deadline", e.target.value || null)} />
                                    </td>
                                    <td>
                                        <input aria-label={t("Remind days before")} type="number" min="0" max="365" step="1" className="form-control form-control-sm grant-days"
                                            value={o.remindDaysBefore ?? ""} onChange={(e) => edit(o.id, { remindDaysBefore: e.target.value })}
                                            onBlur={(e) => commit(o.id, "remindDaysBefore", e.target.value === "" ? null : Number(e.target.value))} />
                                    </td>
                                    <td>
                                        <select aria-label={t("Responsible")} className="form-select form-select-sm fin-cell-input" value={o.responsibleUserId || ""}
                                            onChange={(e) => commit(o.id, "responsibleUserId", e.target.value || null)}>
                                            <option value="">{t("Project owner")}</option>
                                            {o.responsibleUserId && !people.some((p) => p.id === o.responsibleUserId) && (
                                                <option value={o.responsibleUserId}>{t("Another person")}</option>
                                            )}
                                            {people.map((p) => <option key={p.id} value={p.id}>{personName(p)}</option>)}
                                        </select>
                                    </td>
                                    <td>
                                        <select aria-label={t("Status")} className="form-select form-select-sm fin-cell-input" value={o.status || "PENDING"}
                                            onChange={(e) => commit(o.id, "status", e.target.value)}>
                                            {STATUSES.map((s) => <option key={s} value={s}>{t(`grants.oblStatus.${s}`)}</option>)}
                                        </select>
                                    </td>
                                    <td className="text-end">
                                        {canWrite && <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: o.title })}
                                            onClick={() => remove(o)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </fieldset>
    );
}

import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useInlineRows } from "../../hooks/useInlineRows.js";
import { labelled } from "../../utils/format.js";

const STATUSES = ["UPCOMING", "OPEN", "SUBMITTED", "ACCEPTED"];
const emptyPeriod = () => ({ name: "", periodStart: "", periodEnd: "", dueDate: "" });

/** The periods the project reports on to its funders: what they cover, when the report is due and where it stands. */
export default function ReportingTab({ projectId, canWrite }) {
    const { t } = useTranslation();
    const modal = useModal();
    const periods = useInlineRows((id, change) => librepm.grantReportingPeriodUpdate(projectId, id, change));
    const { replace, edit, commit } = periods;
    const [draft, setDraft] = useState(emptyPeriod);

    const load = useCallback(async () => {
        try {
            replace(await librepm.grantReportingPeriodsList(projectId));
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, replace, t]);

    useEffect(() => { load(); }, [load]);

    const set = (field) => (event) => setDraft({ ...draft, [field]: event.target.value });

    const add = async (event) => {
        event.preventDefault();
        try {
            periods.add(await librepm.grantReportingPeriodCreate(projectId, { ...draft, dueDate: draft.dueDate || null }));
            setDraft(emptyPeriod());
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (rp) => {
        const ok = await modal.confirm({ title: t("Delete this reporting period?"), message: rp.name, danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.grantReportingPeriodDelete(projectId, rp.id);
            periods.remove(rp.id);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const date = (rp, field, label, optional) => (
        <input aria-label={label} type="date" className="form-control form-control-sm fin-cell-input" value={rp[field] || ""} required={!optional}
            onChange={(e) => edit(rp.id, { [field]: e.target.value })}
            onBlur={(e) => commit(rp.id, field, optional ? e.target.value || null : e.target.value)} />
    );

    return (
        <fieldset disabled={!canWrite} className="fin-tab">
            <legend className="visually-hidden">{t("Reporting Periods")}</legend>
            {canWrite && (
                <form className="grant-add" onSubmit={add}>
                    <div className="grant-add-wide">
                        <label className="form-label" htmlFor="period-name">{t("New period")}</label>
                        <input id="period-name" className="form-control" value={draft.name} onChange={set("name")} required />
                    </div>
                    <div>
                        <label className="form-label" htmlFor="period-start">{t("From")}</label>
                        <input id="period-start" type="date" className="form-control" value={draft.periodStart} onChange={set("periodStart")} required />
                    </div>
                    <div>
                        <label className="form-label" htmlFor="period-end">{t("To")}</label>
                        <input id="period-end" type="date" className="form-control" value={draft.periodEnd} onChange={set("periodEnd")} required />
                    </div>
                    <div>
                        <label className="form-label" htmlFor="period-due">{t("Report due")}</label>
                        <input id="period-due" type="date" className="form-control" value={draft.dueDate} onChange={set("dueDate")} />
                    </div>
                    <button type="submit" className="btn btn-primary" disabled={!draft.name.trim() || !draft.periodStart || !draft.periodEnd}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                    </button>
                </form>
            )}
            {periods.rows.length === 0 ? (
                <p className="text-muted mb-0">{t("No reporting periods")}</p>
            ) : (
                <div className="table-responsive">
                    <table className="table table-sm align-middle fin-table">
                        <caption className="visually-hidden">{t("Reporting Periods")}</caption>
                        <thead>
                            <tr className="small">
                                <th scope="col">{t("Name")}</th>
                                <th scope="col">{t("From")}</th>
                                <th scope="col">{t("To")}</th>
                                <th scope="col">{t("Report due")}</th>
                                <th scope="col">{t("Status")}</th>
                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                            </tr>
                        </thead>
                        <tbody>
                            {periods.rows.map((rp) => (
                                <tr key={rp.id} data-testid="period-row">
                                    <td className="fin-cell-name">
                                        <input aria-label={t("Name")} className="form-control form-control-sm fin-cell-input" value={rp.name || ""}
                                            onChange={(e) => edit(rp.id, { name: e.target.value })} onBlur={(e) => commit(rp.id, "name", e.target.value)} />
                                    </td>
                                    <td>{date(rp, "periodStart", t("From"))}</td>
                                    <td>{date(rp, "periodEnd", t("To"))}</td>
                                    <td>{date(rp, "dueDate", t("Report due"), true)}</td>
                                    <td>
                                        <select aria-label={t("Status")} className="form-select form-select-sm fin-cell-input" value={rp.status || "UPCOMING"}
                                            onChange={(e) => commit(rp.id, "status", e.target.value)}>
                                            {STATUSES.map((s) => <option key={s} value={s}>{t(`grants.rpStatus.${s}`)}</option>)}
                                        </select>
                                    </td>
                                    <td className="text-end">
                                        {canWrite && <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: rp.name })}
                                            onClick={() => remove(rp)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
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

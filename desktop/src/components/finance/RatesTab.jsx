import { useCallback, useEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useProjectPermissions } from "../../hooks/useProjectPermissions.js";
import { dayLabel, labelled } from "../../utils/format.js";
import { money } from "../../utils/finance.js";
import { localDay } from "../../utils/time-tracking.js";
import { orEmpty } from "../../utils/load-failed.js";

const emptyRate = () => ({ userId: "", hourlyRate: "", effectiveFrom: localDay(), effectiveTo: "" });
const personName = (user) => user?.displayName || user?.username || "";

/** Fields of a rate, shared by "add a rate" and the edit of one; the person is chosen only when adding. */
function RateFields({ idPrefix, value, onChange, people, withPerson, t }) {
    const set = (field) => (event) => onChange({ ...value, [field]: event.target.value });
    return (
        <>
            {withPerson && (
                <div>
                    <label className="form-label" htmlFor={`${idPrefix}-person`}>{t("Applies to")}</label>
                    <select id={`${idPrefix}-person`} className="form-select" value={value.userId} onChange={set("userId")}>
                        <option value="">{t("Whole project")}</option>
                        {people.map((p) => <option key={p.id} value={p.id}>{personName(p)}</option>)}
                    </select>
                </div>
            )}
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-rate`}>{t("Hourly rate")}</label>
                <input id={`${idPrefix}-rate`} type="number" inputMode="decimal" min="0" step="0.01" className="form-control"
                    value={value.hourlyRate} onChange={set("hourlyRate")} required />
            </div>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-from`}>{t("Valid from")}</label>
                <input id={`${idPrefix}-from`} type="date" className="form-control" value={value.effectiveFrom} onChange={set("effectiveFrom")} required />
            </div>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-to`}>{t("Valid until")}</label>
                <input id={`${idPrefix}-to`} type="date" className="form-control" value={value.effectiveTo} onChange={set("effectiveTo")}
                    aria-describedby="rate-to-help" />
            </div>
        </>
    );
}

/**
 * Hourly rates of the project: one for the whole project and, where it differs, one per person, each over a period.
 * The cost of recorded time uses the person's rate on the day of the entry, else the project's.
 */
export default function RatesTab({ projectId, userId }) {
    const { t } = useTranslation();
    const modal = useModal();
    const canWrite = useProjectPermissions(projectId, userId)("BUDGET_WRITE");
    const [rates, setRates] = useState([]);
    const [people, setPeople] = useState([]);
    const [loading, setLoading] = useState(true);
    const [draft, setDraft] = useState(emptyRate);
    const [editing, setEditing] = useState(null);

    const load = useCallback(async () => {
        try {
            const [list, members] = await Promise.all([librepm.financeRatesList(projectId), librepm.projectMembersList(projectId).catch(orEmpty([]))]);
            setRates(list || []);
            setPeople((members || []).map((m) => m.user).filter(Boolean));
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        } finally {
            setLoading(false);
        }
    }, [projectId, t]);

    useEffect(() => { setLoading(true); load(); }, [load]);

    const names = useMemo(() => new Map(people.map((p) => [p.id, personName(p)])), [people]);
    const ready = (rate) => rate.hourlyRate !== "" && Number(rate.hourlyRate) >= 0 && rate.effectiveFrom;
    const body = (rate) => ({ hourlyRate: Number(rate.hourlyRate), effectiveFrom: rate.effectiveFrom, effectiveTo: rate.effectiveTo || null });

    const add = async (event) => {
        event.preventDefault();
        if (!ready(draft)) { toast.warn(t("Fill in the rate and the first day.")); return; }
        try {
            await librepm.financeRateCreate(projectId, { ...body(draft), userId: draft.userId || null });
            toast.success(t("Rate added"));
            setDraft(emptyRate());
            load();
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const save = async (event) => {
        event.preventDefault();
        if (!ready(editing)) { toast.warn(t("Fill in the rate and the first day.")); return; }
        try {
            await librepm.financeRateUpdate(projectId, editing.id, body(editing));
            setEditing(null);
            toast.success(t("Rate updated"));
            load();
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const remove = async (rate) => {
        const ok = await modal.confirm({ title: t("Delete this rate?"), name: `${who(rate)}, ${money(rate.hourlyRate, rate.currency)}`,
            message: t("Time recorded in its period is no longer priced with it."), danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.financeRateDelete(projectId, rate.id);
            toast.success(t("Rate deleted"));
            load();
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    if (loading) return <div className="d-flex justify-content-center py-4" role="status"><div className="spinner-border text-primary"></div><span className="visually-hidden">{t("Loading")}</span></div>;
    const who = (rate) => (rate.userId ? names.get(rate.userId) || t("Former member") : t("Whole project"));

    return (
        <div className="d-grid gap-4">
            {canWrite && (
                <form className="time-panel" onSubmit={add} aria-labelledby="rate-new-title" noValidate>
                    <h2 className="time-panel-title" id="rate-new-title"><i className="bi bi-person-badge" aria-hidden="true"></i>{t("Add a rate")}</h2>
                    <div className="cost-form">
                        <RateFields idPrefix="rate-new" value={draft} onChange={setDraft} people={people} withPerson t={t} />
                        <div><button type="submit" className="btn btn-primary w-100"><i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}</button></div>
                    </div>
                    <p id="rate-to-help" className="form-text mb-0">{t("Leave the last day empty for a rate still in use. Periods of the same rate cannot overlap.")}</p>
                </form>
            )}
            <p className="text-muted mb-0">{t("Recorded time is priced at the person's rate on the day, or else at the project's rate. Time without a rate is shown apart in Analytics.")}</p>

            {rates.length === 0 ? (
                <p className="text-muted mb-0">{t("No rates yet.")}</p>
            ) : (
                <div className="table-responsive">
                    <table className="table table-sm align-middle cost-table">
                        <caption className="visually-hidden">{t("Hourly rates")}</caption>
                        <thead>
                            <tr className="small">
                                <th scope="col">{t("Applies to")}</th>
                                <th scope="col" className="text-end">{t("Hourly rate")}</th>
                                <th scope="col">{t("Valid from")}</th>
                                <th scope="col">{t("Valid until")}</th>
                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                            </tr>
                        </thead>
                        <tbody>
                            {rates.map((rate) => editing?.id === rate.id ? (
                                <tr key={rate.id}>
                                    <td colSpan={5}>
                                        <form className="cost-form" onSubmit={save} aria-label={t("Edit the rate of {{name}}", { name: who(rate) })} noValidate>
                                            <RateFields idPrefix={`rate-edit-${rate.id}`} value={editing} onChange={setEditing} people={people} t={t} />
                                            <div className="d-flex gap-2">
                                                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setEditing(null)}>{t("Cancel")}</button>
                                                <button type="submit" className="btn btn-sm btn-primary">{t("Save Changes")}</button>
                                            </div>
                                        </form>
                                    </td>
                                </tr>
                            ) : (
                                <tr key={rate.id} data-testid="rate-row">
                                    <td>{who(rate)}</td>
                                    <td className="cost-amount">{money(rate.hourlyRate, rate.currency)}</td>
                                    <td>{dayLabel(rate.effectiveFrom)}</td>
                                    <td>{rate.effectiveTo ? dayLabel(rate.effectiveTo) : t("Still in use")}</td>
                                    <td className="text-end text-nowrap">
                                        {canWrite && <>
                                            <button type="button" className="btn btn-sm btn-link" aria-label={t("Edit the rate of {{name}}", { name: who(rate) })}
                                                onClick={() => setEditing({ id: rate.id, hourlyRate: String(rate.hourlyRate), effectiveFrom: rate.effectiveFrom, effectiveTo: rate.effectiveTo || "" })}>
                                                <i className="bi bi-pencil" aria-hidden="true"></i>
                                            </button>
                                            <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete the rate of {{name}}", { name: who(rate) })}
                                                onClick={() => remove(rate)}>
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

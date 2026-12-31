import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { useInlineRows } from "../../hooks/useInlineRows.js";
import { labelled } from "../../utils/format.js";
import { orEmpty } from "../../utils/load-failed.js";

const TYPES = ["ELIGIBILITY", "DOCUMENT", "BUDGET", "PARTNER", "TECHNICAL"];

/**
 * The eligibility checklist of a call: each requirement is mandatory or optional, met or not, with its evidence. The
 * call is eligible when every mandatory requirement is met; {@code onVerdict} receives the server's verdict.
 */
export default function Eligibility({ projectId, callId, canWrite, onVerdict }) {
    const { t } = useTranslation();
    const modal = useModal();
    const requirements = useInlineRows((id, change) => librepm.grantRequirementUpdate(projectId, callId, id, change));
    const { replace, edit, commit } = requirements;
    const [verdict, setVerdict] = useState(null);
    const [draft, setDraft] = useState("");

    const refresh = useCallback(async () => {
        const result = await librepm.grantEligibility(projectId, callId);
        setVerdict(result);
        onVerdict?.(result);
    }, [projectId, callId, onVerdict]);

    const load = useCallback(async () => {
        try {
            replace(await librepm.grantRequirementsList(projectId, callId));
            await refresh();
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, callId, replace, refresh, t]);

    useEffect(() => { load(); }, [load]);

    const save = async (id, field, value) => {
        await commit(id, field, value);
        refresh().catch(orEmpty());
    };

    const add = async (event) => {
        event.preventDefault();
        try {
            requirements.add(await librepm.grantRequirementCreate(projectId, callId, { description: draft, requirementType: "ELIGIBILITY" }));
            setDraft("");
            refresh().catch(orEmpty());
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (r) => {
        const ok = await modal.confirm({ title: t("Delete this requirement?"), message: r.description, danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.grantRequirementDelete(projectId, callId, r.id);
            requirements.remove(r.id);
            refresh().catch(orEmpty());
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    return (
        <section className="time-panel" aria-labelledby="eligibility-title">
            <h3 className="time-panel-title" id="eligibility-title">
                <i className="bi bi-check2-square" aria-hidden="true"></i>{t("Eligibility")}
                {verdict && (verdict.eligible
                    ? <StatusChip tone="success" data-testid="eligibility-verdict">{t("Eligible")}</StatusChip>
                    : <StatusChip tone="warning" data-testid="eligibility-verdict">{t("Mandatory requirements missing: {{missing}}", { missing: verdict.missing.length })}</StatusChip>)}
            </h3>
            <fieldset disabled={!canWrite} className="fin-tab">
                <legend className="visually-hidden">{t("Eligibility")}</legend>
                {requirements.rows.length === 0 ? (
                    <p className="text-muted mb-0">{t("No requirements added")}</p>
                ) : (
                    <ul className="grant-checklist">
                        {requirements.rows.map((r) => (
                            <li key={r.id} data-testid="requirement-row">
                                <input id={`req-met-${r.id}`} type="checkbox" className="form-check-input" checked={r.isMet}
                                    aria-label={t("Met: {{name}}", { name: r.description })}
                                    onChange={(e) => save(r.id, "isMet", e.target.checked)} />
                                <div className="grant-checklist-body">
                                    <input aria-label={t("Requirement")} className="form-control form-control-sm" value={r.description || ""}
                                        onChange={(e) => edit(r.id, { description: e.target.value })} onBlur={(e) => save(r.id, "description", e.target.value)} />
                                    <div className="grant-checklist-meta">
                                        <select aria-label={t("Type")} className="form-select form-select-sm" value={r.requirementType || ""}
                                            onChange={(e) => save(r.id, "requirementType", e.target.value || null)}>
                                            <option value="">{t("Not set")}</option>
                                            {TYPES.map((type) => <option key={type} value={type}>{t(`grants.reqType.${type}`)}</option>)}
                                        </select>
                                        <div className="form-check">
                                            <input id={`req-mandatory-${r.id}`} type="checkbox" className="form-check-input" checked={r.mandatory}
                                                onChange={(e) => save(r.id, "mandatory", e.target.checked)} />
                                            <label className="form-check-label" htmlFor={`req-mandatory-${r.id}`}>{t("Mandatory")}</label>
                                        </div>
                                        <input aria-label={t("Evidence")} placeholder={t("Evidence")} className="form-control form-control-sm grant-evidence"
                                            value={r.evidenceNote || ""} onChange={(e) => edit(r.id, { evidenceNote: e.target.value })}
                                            onBlur={(e) => save(r.id, "evidenceNote", e.target.value || null)} />
                                        {canWrite && <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: r.description })}
                                            onClick={() => remove(r)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                    </div>
                                </div>
                            </li>
                        ))}
                    </ul>
                )}
                {canWrite && (
                    <form className="grant-add" onSubmit={add}>
                        <div className="grant-add-wide">
                            <label className="form-label" htmlFor="requirement-new">{t("New requirement")}</label>
                            <input id="requirement-new" className="form-control" value={draft} onChange={(e) => setDraft(e.target.value)} required />
                        </div>
                        <button type="submit" className="btn btn-outline-primary" disabled={!draft.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </form>
                )}
            </fieldset>
        </section>
    );
}

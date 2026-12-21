import React, { useCallback, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { useInlineRows } from "../../hooks/useInlineRows.js";
import { ChoiceCell, TextCell } from "../InlineCells.jsx";
import { ReadOnlyCells } from "../../context/readOnlyCells.js";
import { labelled } from "../../utils/format.js";

const INFLUENCE = ["CRITICAL", "HIGH", "MEDIUM", "LOW"];
const INTEREST = ["LOW", "MEDIUM", "HIGH"];
const CHANNELS = ["EMAIL", "PHONE", "MEETING", "PORTAL"];

/** The usual approach for a stakeholder: high influence is HIGH or CRITICAL, high interest is HIGH. */
function approach(stakeholder) {
    const influential = ["HIGH", "CRITICAL"].includes(stakeholder.influenceLevel);
    const interested = stakeholder.interestLevel === "HIGH";
    if (influential) return interested ? "manage" : "satisfy";
    return interested ? "inform" : "monitor";
}
const APPROACH_LABELS = { manage: "Manage Closely", satisfy: "Keep Satisfied", inform: "Keep Informed", monitor: "Monitor" };

/**
 * The stakeholder register and its influence/interest matrix. The matrix is a table: each cell names the people in
 * it, and choosing a name moves to that person's row in the register.
 */
/** From the matrix to the person's row: its name field when it can change, the row itself when read only. */
function goTo(id) {
    const name = document.getElementById(`stakeholder-name-${id}`);
    if (name && !name.disabled) { name.focus(); return; }
    const row = document.getElementById(`stakeholder-row-${id}`);
    row?.focus();
    row?.scrollIntoView({ block: "nearest" });
}

export default function StakeholderMapTab({ projectId, canWrite, navContext }) {
    const { t } = useTranslation();
    const modal = useModal();
    const stakeholders = useInlineRows((id, change) => librepm.stakeholderUpdate(projectId, id, change));
    const { replace } = stakeholders;
    const [draft, setDraft] = useState("");
    const [open, setOpen] = useState(null);

    const load = useCallback(async () => {
        try {
            replace(await librepm.stakeholdersList(projectId));
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, replace, t]);

    useEffect(() => { load(); }, [load]);

    // A person found by the search opens on their row, once per navigation, as soon as the register has it.
    const wanted = navContext?.stakeholderId;
    const shownFor = useRef(null);
    useEffect(() => {
        if (!wanted || shownFor.current === navContext || !stakeholders.rows.some((s) => s.id === wanted)) return;
        shownFor.current = navContext;
        goTo(wanted);
    }, [wanted, navContext, stakeholders.rows]);

    const add = async (event) => {
        event.preventDefault();
        try {
            stakeholders.add(await librepm.stakeholderCreate(projectId, { name: draft }));
            setDraft("");
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (s) => {
        const ok = await modal.confirm({ title: t("Delete this stakeholder?"), message: s.name, danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.stakeholderDelete(projectId, s.id);
            stakeholders.remove(s.id);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const rows = stakeholders.rows;
    const level = (s, field) => s[field] || "MEDIUM";

    return (
        <div className="fin-tab">
            <section className="time-panel" aria-labelledby="matrix-title">
                <h2 className="time-panel-title" id="matrix-title"><i className="bi bi-grid-3x3" aria-hidden="true"></i>{t("Influence / Interest Matrix")}</h2>
                <div className="table-responsive">
                    <table className="stk-matrix">
                        <caption className="visually-hidden">{t("Stakeholders by influence (rows) and interest (columns)")}</caption>
                        <thead>
                            <tr>
                                <td className="stk-axis">{t("Influence")} ↓ · {t("Interest")} →</td>
                                {INTEREST.map((i) => <th key={i} scope="col">{t(`stakeholder.interestLevel.${i}`)}</th>)}
                            </tr>
                        </thead>
                        <tbody>
                            {INFLUENCE.map((inf) => (
                                <tr key={inf}>
                                    <th scope="row">{t(`stakeholder.level.${inf}`)}</th>
                                    {INTEREST.map((int) => {
                                        const here = rows.filter((s) => level(s, "influenceLevel") === inf && level(s, "interestLevel") === int);
                                        return (
                                            <td key={int} className={`stk-cell is-${approach({ influenceLevel: inf, interestLevel: int })}`}>
                                                {here.map((s) => (
                                                    <button key={s.id} type="button" className="stk-person"
                                                        onClick={() => goTo(s.id)}>{s.name}</button>
                                                ))}
                                            </td>
                                        );
                                    })}
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
                <ul className="stk-legend">
                    {Object.entries(APPROACH_LABELS).map(([key, label]) => (
                        <li key={key}><span className={`stk-swatch is-${key}`} aria-hidden="true"></span>{t(label)}</li>
                    ))}
                </ul>
            </section>

            <ReadOnlyCells.Provider value={!canWrite}>
            <section className="fin-tab" aria-labelledby="register-title">
                <h2 className="fin-section-title" id="register-title"><i className="bi bi-person-lines-fill" aria-hidden="true"></i>{t("Stakeholder Register")}</h2>
                {canWrite && (
                    <form className="grant-add" onSubmit={add}>
                        <div className="grant-add-wide">
                            <label className="form-label" htmlFor="stakeholder-new">{t("New stakeholder")}</label>
                            <input id="stakeholder-new" className="form-control" value={draft} onChange={(e) => setDraft(e.target.value)} required />
                        </div>
                        <button type="submit" className="btn btn-primary" disabled={!draft.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </form>
                )}
                {rows.length === 0 ? (
                    <p className="text-muted mb-0">{t("No stakeholders")}</p>
                ) : (
                    <div className="table-responsive">
                        <table className="table table-sm align-middle fin-table">
                            <caption className="visually-hidden">{t("Stakeholder Register")}</caption>
                            <thead>
                                <tr className="small">
                                    <th scope="col">{t("Name")}</th>
                                    <th scope="col">{t("Organization")}</th>
                                    <th scope="col">{t("Role")}</th>
                                    <th scope="col">{t("Influence")}</th>
                                    <th scope="col">{t("Interest")}</th>
                                    <th scope="col">{t("Approach")}</th>
                                    <th scope="col">{t("Channel")}</th>
                                    <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                                </tr>
                            </thead>
                            <tbody>
                                {rows.map((s) => (
                                    <React.Fragment key={s.id}>
                                        <tr data-testid="stakeholder-row" id={`stakeholder-row-${s.id}`} tabIndex={-1} className="stk-row">
                                            <td className="fin-cell-name"><TextCell rows={stakeholders} row={s} field="name" label={t("Name")} id={`stakeholder-name-${s.id}`} required /></td>
                                            <td><TextCell rows={stakeholders} row={s} field="organization" label={t("Organization")} /></td>
                                            <td><TextCell rows={stakeholders} row={s} field="roleDescription" label={t("Role")} /></td>
                                            <td><ChoiceCell rows={stakeholders} row={s} field="influenceLevel" label={t("Influence")} options={INFLUENCE}
                                                labelOf={(o) => t(`stakeholder.level.${o}`)} /></td>
                                            <td><ChoiceCell rows={stakeholders} row={s} field="interestLevel" label={t("Interest")} options={INTEREST}
                                                labelOf={(o) => t(`stakeholder.interestLevel.${o}`)} /></td>
                                            <td className="text-nowrap">{t(APPROACH_LABELS[approach(s)])}</td>
                                            <td><ChoiceCell rows={stakeholders} row={s} field="channel" label={t("Channel")} options={CHANNELS}
                                                labelOf={(o) => t(`stakeholder.channel.${o}`)} none={t("Not set")} /></td>
                                            <td className="text-end text-nowrap">
                                                <button type="button" className="btn btn-sm btn-link" aria-expanded={open === s.id}
                                                    aria-label={t("Details of {{name}}", { name: s.name })} onClick={() => setOpen(open === s.id ? null : s.id)}>
                                                    <i className={`bi ${open === s.id ? "bi-chevron-up" : "bi-chevron-down"}`} aria-hidden="true"></i>
                                                </button>
                                                {canWrite && <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: s.name })}
                                                    onClick={() => remove(s)}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                            </td>
                                        </tr>
                                        {open === s.id && (
                                            <tr>
                                                <td colSpan={8} className="stk-details">
                                                    <TextCell rows={stakeholders} row={s} field="engagementStrategy" label={t("Engagement strategy")} placeholder={t("Engagement strategy")} />
                                                    <TextCell rows={stakeholders} row={s} field="notes" label={t("Notes")} placeholder={t("Notes")} />
                                                </td>
                                            </tr>
                                        )}
                                    </React.Fragment>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
            </ReadOnlyCells.Provider>
        </div>
    );
}

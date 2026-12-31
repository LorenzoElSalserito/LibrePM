import { useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { labelled } from "../../utils/format.js";

const EMPTY = { title: "", decision: "", rationale: "", agendaItemId: "" };

/** What the meeting decided, in the project's decision log; a decision can lead to a change request. */
export default function MeetingDecisions({ meeting, projectId, canWrite, canRequest, busy, apply }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [draft, setDraft] = useState(EMPTY);
    const items = (meeting.sections || []).flatMap((s) => s.items);
    const itemTitle = (id) => items.find((i) => i.id === id)?.title;
    const set = (field) => (event) => setDraft({ ...draft, [field]: event.target.value });

    const remove = async (decision) => {
        const ok = await modal.confirm({ title: t("Delete this decision?"), name: decision.title, message: t("It also leaves the decision log of the project."),
            danger: true, confirmLabel: t("Delete") });
        if (ok) apply(() => librepm.meetingPartDelete(projectId, meeting.id, "decisions", decision.id));
    };

    const add = async (event) => {
        event.preventDefault();
        if (await apply(() => librepm.meetingPartAdd(projectId, meeting.id, "decisions", { ...draft, agendaItemId: draft.agendaItemId || null }))) setDraft(EMPTY);
    };

    return (
        <section className="time-panel" aria-labelledby="meeting-decisions-title">
            <h3 className="time-panel-title" id="meeting-decisions-title"><i className="bi bi-check2-square" aria-hidden="true"></i>{t("Decisions")}</h3>
            <p className="mtg-hint">{t("Decisions also appear in the decision log of Change Control.")}</p>
            {meeting.decisions.length === 0 ? <p className="text-muted small">{t("No decisions recorded")}</p> : (
                <ul className="mtg-records">
                    {meeting.decisions.map((d) => (
                        <li key={d.id}>
                            <div className="mtg-record-head">
                                <span className="mtg-item-title">{d.title}</span>
                                {d.agendaItemId && itemTitle(d.agendaItemId) && <span className="grant-meta">{t("On: {{item}}", { item: itemTitle(d.agendaItemId) })}</span>}
                                <div className="mtg-tools">
                                    {d.changeRequest ? (
                                        <StatusChip tone="info"><i className="bi bi-signpost-split me-1" aria-hidden="true"></i>{t("Change request opened")}</StatusChip>
                                    ) : canWrite && canRequest && (
                                        <button type="button" className="btn btn-sm btn-outline-primary" disabled={busy}
                                            aria-label={labelled(t("Open a change request"), d.title)}
                                            onClick={() => apply(() => librepm.meetingChangeRequest(projectId, meeting.id, d.id))}>
                                            <i className="bi bi-signpost-split me-1" aria-hidden="true"></i>{t("Open a change request")}
                                        </button>
                                    )}
                                    {canWrite && (!d.changeRequest || canRequest) && (
                                        <button type="button" className="btn btn-sm btn-outline-danger" disabled={busy} aria-label={t("Remove {{name}}", { name: d.title })}
                                            onClick={() => remove(d)}>
                                            <i className="bi bi-x-lg" aria-hidden="true"></i>
                                        </button>
                                    )}
                                </div>
                            </div>
                            <p className="mtg-record-text">{d.decision}</p>
                            {d.rationale && <p className="grant-meta mb-0">{labelled(t("Rationale"), d.rationale)}</p>}
                        </li>
                    ))}
                </ul>
            )}
            {canWrite && (
                <form className="grant-form mt-3" onSubmit={add}>
                    <div>
                        <label className="form-label" htmlFor="decision-title">{t("Decision")}</label>
                        <input id="decision-title" className="form-control form-control-sm" value={draft.title} onChange={set("title")} required maxLength={255}
                            placeholder={t("In a few words")} />
                    </div>
                    <div>
                        <label className="form-label" htmlFor="decision-item">{t("Agenda item")}</label>
                        <select id="decision-item" className="form-select form-select-sm" value={draft.agendaItemId} onChange={set("agendaItemId")}>
                            <option value="">{t("None")}</option>
                            {items.map((i) => <option key={i.id} value={i.id}>{i.title}</option>)}
                        </select>
                    </div>
                    <div className="grant-field-wide">
                        <label className="form-label" htmlFor="decision-text">{t("What was decided")}</label>
                        <textarea id="decision-text" className="form-control form-control-sm" rows={2} value={draft.decision} onChange={set("decision")} required />
                    </div>
                    <div className="grant-field-wide">
                        <label className="form-label" htmlFor="decision-rationale">{t("Rationale")}</label>
                        <input id="decision-rationale" className="form-control form-control-sm" value={draft.rationale} onChange={set("rationale")} />
                    </div>
                    <div className="grant-field-wide fin-actions">
                        <button type="submit" className="btn btn-sm btn-primary" disabled={busy || !draft.title.trim() || !draft.decision.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Record decision")}
                        </button>
                    </div>
                </form>
            )}
        </section>
    );
}

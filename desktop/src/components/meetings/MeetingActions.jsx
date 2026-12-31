import { useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { dayLabel } from "../../utils/format.js";
import { statusLabel } from "../../utils/status-labels.js";

const EMPTY = { title: "", assigneeId: "", deadline: "", agendaItemId: "" };
const personName = (user) => user?.displayName || user?.username || "";

/** What is to be done after the meeting: each action is a task of the project, for someone and by a day. */
export default function MeetingActions({ meeting, projectId, canWrite, busy, apply, people }) {
    const { t } = useTranslation();
    const modal = useModal();
    const heading = useRef(null);
    const [draft, setDraft] = useState(EMPTY);
    const items = (meeting.sections || []).flatMap((s) => s.items);
    const set = (field) => (event) => setDraft({ ...draft, [field]: event.target.value });

    const add = async (event) => {
        event.preventDefault();
        const body = { title: draft.title, assigneeId: draft.assigneeId || null, deadline: draft.deadline || null, agendaItemId: draft.agendaItemId || null };
        if (await apply(() => librepm.meetingPartAdd(projectId, meeting.id, "actions", body))) setDraft(EMPTY);
    };

    const remove = async (action) => {
        const ok = await modal.confirm({ title: t("Remove this action from the meeting?"), name: action.title,
            message: t("The task stays in the project"), danger: true, confirmLabel: t("Remove") });
        if (!ok) return;
        await apply(() => librepm.meetingPartDelete(projectId, meeting.id, "actions", action.id));
        // Its button is gone: the keyboard goes on from the list.
        heading.current?.focus();
    };

    return (
        <section className="time-panel" aria-labelledby="meeting-actions-title">
            <h3 className="time-panel-title" id="meeting-actions-title" ref={heading} tabIndex={-1}><i className="bi bi-list-check" aria-hidden="true"></i>{t("Actions")}</h3>
            <p className="mtg-hint">{t("Each action is a task of the project: it is followed in the Planner like any other.")}</p>
            {meeting.actions.length === 0 ? <p className="text-muted small">{t("No actions yet")}</p> : (
                <div className="table-responsive">
                    <table className="table table-sm align-middle mb-0">
                        <caption className="visually-hidden">{t("Actions")}</caption>
                        <thead>
                            <tr><th scope="col">{t("Task")}</th><th scope="col">{t("Assignee")}</th><th scope="col">{t("Due")}</th>
                                <th scope="col">{t("Status")}</th>{canWrite && <th scope="col"><span className="visually-hidden">{t("Remove")}</span></th>}</tr>
                        </thead>
                        <tbody>
                            {meeting.actions.map((a) => (
                                <tr key={a.id}>
                                    <td>{a.title}</td>
                                    <td>{a.assignee || <span className="text-muted">—</span>}</td>
                                    <td className="mtg-num">{a.deadline ? dayLabel(a.deadline) : <span className="text-muted">—</span>}</td>
                                    <td><StatusChip tone={a.done ? "success" : "neutral"}>{statusLabel(t, a.status) || t("To do")}</StatusChip></td>
                                    {canWrite && (
                                        <td className="text-end">
                                            <button type="button" className="btn btn-sm btn-outline-secondary" disabled={busy}
                                                aria-label={t("Remove {{name}} from the meeting (the task stays)", { name: a.title })}
                                                title={t("The task stays in the project")}
                                                onClick={() => remove(a)}>
                                                <i className="bi bi-link-45deg" aria-hidden="true"></i><i className="bi bi-x" aria-hidden="true"></i>
                                            </button>
                                        </td>
                                    )}
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
            {canWrite && (
                <form className="grant-form mt-3" onSubmit={add}>
                    <div className="grant-field-wide">
                        <label className="form-label" htmlFor="action-title">{t("New action")}</label>
                        <input id="action-title" className="form-control form-control-sm" value={draft.title} onChange={set("title")} required maxLength={255} />
                    </div>
                    <div>
                        <label className="form-label" htmlFor="action-assignee">{t("Assignee")}</label>
                        <select id="action-assignee" className="form-select form-select-sm" value={draft.assigneeId} onChange={set("assigneeId")}>
                            <option value="">{t("Unassigned")}</option>
                            {people.map((p) => <option key={p.id} value={p.id}>{personName(p)}</option>)}
                        </select>
                    </div>
                    <div>
                        <label className="form-label" htmlFor="action-deadline">{t("Due")}</label>
                        <input id="action-deadline" type="date" className="form-control form-control-sm" value={draft.deadline} onChange={set("deadline")} />
                    </div>
                    <div>
                        <label className="form-label" htmlFor="action-item">{t("Agenda item")}</label>
                        <select id="action-item" className="form-select form-select-sm" value={draft.agendaItemId} onChange={set("agendaItemId")}>
                            <option value="">{t("None")}</option>
                            {items.map((i) => <option key={i.id} value={i.id}>{i.title}</option>)}
                        </select>
                    </div>
                    <div className="grant-field-wide fin-actions">
                        <button type="submit" className="btn btn-sm btn-primary" disabled={busy || !draft.title.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Create task")}
                        </button>
                    </div>
                </form>
            )}
        </section>
    );
}

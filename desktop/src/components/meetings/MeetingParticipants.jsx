import { useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";

const ATTENDANCE = ["INVITED", "PRESENT", "ABSENT", "EXCUSED"];
const personName = (user) => user?.displayName || user?.username || "";

/** Who takes part: people of the project once each, or guests by name, with whether they came. Nobody is notified. */
export default function MeetingParticipants({ meeting, projectId, canWrite, busy, apply, people }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [member, setMember] = useState("");
    const [guest, setGuest] = useState("");
    const participants = meeting.participants || [];
    const listed = new Set(participants.map((p) => p.userId).filter(Boolean));
    const available = people.filter((p) => !listed.has(p.id));

    const remove = async (participant) => {
        const ok = await modal.confirm({ title: t("Remove this participant?"), message: participant.name, danger: true, confirmLabel: t("Remove") });
        if (ok) apply(() => librepm.meetingPartDelete(projectId, meeting.id, "participants", participant.id));
    };

    // The field empties once added, unless something else was typed meanwhile.
    const add = async (event, body, value, reset) => {
        event.preventDefault();
        if (await apply(() => librepm.meetingPartAdd(projectId, meeting.id, "participants", body))) reset((current) => (current === value ? "" : current));
    };

    return (
        <section className="time-panel" aria-labelledby="meeting-people-title">
            <h3 className="time-panel-title" id="meeting-people-title"><i className="bi bi-people" aria-hidden="true"></i>{t("Participants")}</h3>
            {participants.length === 0 ? <p className="text-muted small">{t("Nobody is listed yet")}</p> : (
                <ul className="mtg-people">
                    {participants.map((p) => (
                        <li key={p.id}>
                            <span className="mtg-person">
                                <i className={`bi ${p.userId ? "bi-person" : "bi-person-badge"}`} aria-hidden="true"></i>
                                {p.name}{!p.userId && <span className="grant-meta"> · {t("Guest")}</span>}
                            </span>
                            <select className="form-select form-select-sm mtg-attendance" value={p.attendance} disabled={!canWrite || busy}
                                aria-label={t("Attendance of {{name}}", { name: p.name })}
                                onChange={(e) => apply(() => librepm.meetingPartUpdate(projectId, meeting.id, "participants", p.id, { attendance: e.target.value }))}>
                                {ATTENDANCE.map((a) => <option key={a} value={a}>{t(`meetings.attendance.${a}`)}</option>)}
                            </select>
                            {canWrite && (
                                <button type="button" className="btn btn-sm btn-outline-danger" disabled={busy} aria-label={t("Remove {{name}}", { name: p.name })}
                                    onClick={() => remove(p)}>
                                    <i className="bi bi-x-lg" aria-hidden="true"></i>
                                </button>
                            )}
                        </li>
                    ))}
                </ul>
            )}
            {canWrite && (
                <div className="mtg-add-people">
                    <form className="grant-new" onSubmit={(e) => add(e, { userId: member }, member, setMember)}>
                        <label className="visually-hidden" htmlFor="meeting-member">{t("Person of the project")}</label>
                        <select id="meeting-member" className="form-select form-select-sm" value={member} onChange={(e) => setMember(e.target.value)}>
                            <option value="">{available.length ? t("Person of the project") : t("Everyone in the project is listed")}</option>
                            {available.map((p) => <option key={p.id} value={p.id}>{personName(p)}</option>)}
                        </select>
                        <button type="submit" className="btn btn-sm btn-outline-primary" disabled={busy || !member}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </form>
                    <form className="grant-new" onSubmit={(e) => add(e, { name: guest }, guest, setGuest)}>
                        <label className="visually-hidden" htmlFor="meeting-guest">{t("Guest's name")}</label>
                        <input id="meeting-guest" className="form-control form-control-sm" placeholder={t("Guest's name")} maxLength={255}
                            value={guest} onChange={(e) => setGuest(e.target.value)} />
                        <button type="submit" className="btn btn-sm btn-outline-primary" disabled={busy || !guest.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add guest")}
                        </button>
                    </form>
                </div>
            )}
        </section>
    );
}

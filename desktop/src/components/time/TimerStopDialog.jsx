import { useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import PortalModal from "../PortalModal.jsx";
import { localeTag, labelled } from "../../utils/format.js";
import { ACTIVITIES, FORGOTTEN_MINUTES, MAX_ENTRY_MINUTES, elapsedMinutes, formatMinutes, localDay } from "../../utils/time-tracking.js";

/**
 * Asks what to do with a stopped timer: save the time (minutes, kind of work, day and note can be corrected first),
 * discard it, or keep the timer running. Nothing is recorded without this choice.
 */
export default function TimerStopDialog({ session, onFinish, onCancel }) {
    const { t } = useTranslation();
    const measured = elapsedMinutes(session.startedAt);
    const [minutes, setMinutes] = useState(String(Math.min(measured, MAX_ENTRY_MINUTES)));
    const [activity, setActivity] = useState("WORK");
    const [day, setDay] = useState(localDay());
    const [description, setDescription] = useState("");
    const [busy, setBusy] = useState(false);
    const value = Number.parseInt(minutes, 10);
    const valid = Number.isInteger(value) && value >= 1 && value <= MAX_ENTRY_MINUTES && Boolean(day);

    const decide = async (decision) => {
        setBusy(true);
        try {
            await onFinish(decision);
            toast.success(decision.save ? t("Time saved: {{time}}", { time: formatMinutes(decision.durationMinutes, t) }) : t("Time discarded"));
        } catch (e) {
            toast.error(labelled(t("Timer error"), e.message));
            setBusy(false);
        }
    };

    const save = (event) => {
        event.preventDefault();
        if (!valid || busy) return;
        decide({ save: true, durationMinutes: value, activity, description: description.trim() || null, entryDate: day });
    };

    const started = new Date(session.startedAt).toLocaleString(localeTag(), { dateStyle: "medium", timeStyle: "short" });
    return (
        <PortalModal onClick={busy ? undefined : onCancel} labelledBy="timer-stop-title">
            <form onSubmit={save} noValidate>
                <div className="modal-header">
                    <h2 className="modal-title h5" id="timer-stop-title">{t("Stop the timer")}</h2>
                    <button type="button" className="btn-close" aria-label={t("Close")} onClick={onCancel} disabled={busy}></button>
                </div>
                <div className="modal-body time-stop">
                    <p className="time-stop-task">{session.taskTitle}</p>
                    <p className="text-muted small mb-3">
                        {t("Started at {{time}}", { time: started })} · {t("Measured time: {{time}}", { time: formatMinutes(measured, t) })}
                    </p>
                    {measured > FORGOTTEN_MINUTES && (
                        <div className="alert alert-warning small" role="status">
                            <i className="bi bi-exclamation-triangle me-2" aria-hidden="true"></i>
                            {t("This timer has been running for more than 12 hours: check the time before saving it.")}
                        </div>
                    )}
                    <div className="time-form-grid">
                        <div>
                            <label className="form-label" htmlFor="timer-minutes">{t("Minutes")}</label>
                            <input id="timer-minutes" type="number" inputMode="numeric" min="1" max={MAX_ENTRY_MINUTES}
                                className={`form-control ${minutes && !valid ? "is-invalid" : ""}`} value={minutes}
                                onChange={(e) => setMinutes(e.target.value)} aria-describedby="timer-minutes-help" autoFocus />
                            <div id="timer-minutes-help" className="form-text">{t("From 1 minute to 24 hours.")}</div>
                        </div>
                        <div>
                            <label className="form-label" htmlFor="timer-day">{t("Day")}</label>
                            <input id="timer-day" type="date" className="form-control" value={day} onChange={(e) => setDay(e.target.value)} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor="timer-activity">{t("Kind of work")}</label>
                            <select id="timer-activity" className="form-select" value={activity} onChange={(e) => setActivity(e.target.value)}>
                                {ACTIVITIES.map((a) => <option key={a} value={a}>{t(`activity.${a}`)}</option>)}
                            </select>
                        </div>
                        <div className="time-form-wide">
                            <label className="form-label" htmlFor="timer-description">{t("Description (optional)")}</label>
                            <input id="timer-description" type="text" maxLength={500} className="form-control" value={description}
                                onChange={(e) => setDescription(e.target.value)} />
                        </div>
                    </div>
                </div>
                <div className="modal-footer time-stop-actions">
                    <button type="button" className="btn btn-outline-danger" onClick={() => decide({ save: false })} disabled={busy}>
                        <i className="bi bi-x-circle me-1" aria-hidden="true"></i>{t("Discard time")}
                    </button>
                    <span className="flex-grow-1" />
                    <button type="button" className="btn btn-outline-secondary" onClick={onCancel} disabled={busy}>{t("Keep running")}</button>
                    <button type="submit" className="btn btn-primary" disabled={!valid || busy}>
                        <i className="bi bi-check2 me-1" aria-hidden="true"></i>{t("Save time")}
                    </button>
                </div>
            </form>
        </PortalModal>
    );
}

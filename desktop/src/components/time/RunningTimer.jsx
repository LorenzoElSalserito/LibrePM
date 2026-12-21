import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { clock } from "../../utils/time-tracking.js";
import { labelOnly } from "../../utils/format.js";

/** The running timer in the header, on every page: its task and elapsed time; pressing it stops the timer. */
export default function RunningTimer({ session, onStop }) {
    const { t } = useTranslation();
    const [now, setNow] = useState(() => Date.now());
    useEffect(() => {
        if (!session) return undefined;
        const tick = window.setInterval(() => setNow(Date.now()), 1000);
        return () => window.clearInterval(tick);
    }, [session]);
    if (!session) return null;
    const elapsed = clock(session.startedAt, now);
    return (
        <button type="button" className="btn jl-cmd-btn time-running" onClick={onStop} data-testid="running-timer" title={t("Stop the timer")}>
            <i className="bi bi-stop-circle" aria-hidden="true" />
            <span className="visually-hidden">{labelOnly(t("Stop the timer"))} </span>
            <span className="time-running-clock">{elapsed}</span>
            <span className="time-running-task">{session.taskTitle}</span>
        </button>
    );
}

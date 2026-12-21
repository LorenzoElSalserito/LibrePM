import { useCallback, useEffect, useMemo, useState } from "react";
import { librepm } from "@api/librepm.js";

/** Fired on window after a time entry is recorded, so open pages reload their totals. */
export const TIME_RECORDED = "librepm:time-recorded";

/**
 * The person's running timer, kept on the server: it survives a page change and a restart. Stopping asks first
 * (`stopping` opens the dialog); `finish` records the confirmed time or discards it.
 */
export function useRunningTimer(userId) {
    const [session, setSession] = useState(null);
    const [stopping, setStopping] = useState(false);

    const reload = useCallback(async () => {
        if (!userId) { setSession(null); return; }
        try {
            const running = await librepm.focusRunningAll();
            setSession(Array.isArray(running) && running.length > 0 ? running[0] : null);
        } catch {
            setSession(null);
        }
    }, [userId]);

    useEffect(() => { reload(); }, [reload]);

    const start = useCallback(async (taskId) => {
        const started = await librepm.focusStart(taskId);
        setSession(started);
        return started;
    }, []);

    const requestStop = useCallback(() => setStopping(true), []);
    const cancelStop = useCallback(() => setStopping(false), []);

    /** `decision`: { save: false } or { save: true, durationMinutes, activity, description, entryDate }. */
    const finish = useCallback(async (decision) => {
        if (!session) return null;
        const entry = await librepm.focusStop(session.id, decision);
        setSession(null);
        setStopping(false);
        if (entry) window.dispatchEvent(new CustomEvent(TIME_RECORDED, { detail: entry }));
        return entry;
    }, [session]);

    // One object per change of state, so the shell that carries it is not rebuilt on every render.
    return useMemo(() => ({ session, stopping, start, requestStop, cancelStop, finish, reload }),
        [session, stopping, start, requestStop, cancelStop, finish, reload]);
}

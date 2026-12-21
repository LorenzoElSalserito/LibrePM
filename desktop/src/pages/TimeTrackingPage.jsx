import React, { useCallback, useEffect, useMemo, useState } from "react";
import { librepm } from "@api/librepm.js";
import { toast } from "react-toastify";
import { useTranslation } from "react-i18next";
import { localeTag, labelled } from "../utils/format.js";
import { useModal } from "../hooks/useModal.js";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import { useManagesProject } from "../hooks/useManagesProject.js";
import { TIME_RECORDED } from "../hooks/useRunningTimer.js";
import { ACTIVITIES, MAX_ENTRY_MINUTES, clock, formatMinutes, groupByDay, localDay, totalsByActivity } from "../utils/time-tracking.js";

/** Fields of an entry form, shared by "record time" and the edit of an entry. */
function EntryFields({ idPrefix, value, onChange, tasks, t }) {
    const set = (field) => (event) => onChange({ ...value, [field]: event.target.value });
    return (
        <div className="time-form-grid">
            {tasks && (
                <div className="time-form-wide">
                    <label className="form-label" htmlFor={`${idPrefix}-task`}>{t("Task")}</label>
                    <select id={`${idPrefix}-task`} className="form-select" value={value.taskId} onChange={set("taskId")} required>
                        <option value="">{t("Select Task...")}</option>
                        {tasks.map((task) => <option key={task.id} value={task.id}>{task.title}</option>)}
                    </select>
                </div>
            )}
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-day`}>{t("Day")}</label>
                <input id={`${idPrefix}-day`} type="date" className="form-control" value={value.entryDate} onChange={set("entryDate")} required />
            </div>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-minutes`}>{t("Minutes")}</label>
                <input id={`${idPrefix}-minutes`} type="number" inputMode="numeric" min="1" max={MAX_ENTRY_MINUTES} className="form-control"
                    value={value.durationMinutes} onChange={set("durationMinutes")} required />
            </div>
            <div>
                <label className="form-label" htmlFor={`${idPrefix}-activity`}>{t("Kind of work")}</label>
                <select id={`${idPrefix}-activity`} className="form-select" value={value.activity} onChange={set("activity")}>
                    {ACTIVITIES.map((a) => <option key={a} value={a}>{t(`activity.${a}`)}</option>)}
                </select>
            </div>
            <div className="time-form-wide">
                <label className="form-label" htmlFor={`${idPrefix}-description`}>{t("Description (optional)")}</label>
                <input id={`${idPrefix}-description`} type="text" maxLength={500} className="form-control"
                    value={value.description} onChange={set("description")} />
            </div>
        </div>
    );
}

const emptyEntry = () => ({ taskId: "", entryDate: localDay(), durationMinutes: "", activity: "WORK", description: "" });

function validMinutes(value) {
    const minutes = Number.parseInt(value, 10);
    return Number.isInteger(minutes) && minutes >= 1 && minutes <= MAX_ENTRY_MINUTES ? minutes : null;
}

/**
 * Time of the current project: the person's timer, time recorded by hand, totals by kind of work and the entries by
 * day. An entry is changed by its author or by the project's owner and administrators.
 */
export default function TimeTrackingPage({ shell }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [entries, setEntries] = useState([]);
    const [tasks, setTasks] = useState([]);
    const [loading, setLoading] = useState(true);
    const [draft, setDraft] = useState(emptyEntry);
    const [saving, setSaving] = useState(false);
    const [timerTaskId, setTimerTaskId] = useState("");
    const [editing, setEditing] = useState(null);
    const [kind, setKind] = useState("all");
    const [now, setNow] = useState(() => Date.now());

    const projectId = shell?.currentProject?.id;
    const me = shell?.currentUser?.id;
    const timer = shell?.timer;
    const can = useProjectPermissions(projectId, me);
    const canWrite = can("TIME_ENTRY_WRITE");
    // The owner and the project's administrators may correct anyone's entry (the server checks the same).
    const managesProject = useManagesProject(projectId, me, shell?.currentProject?.ownerId);

    useEffect(() => {
        shell?.setTitle?.(t("Time Tracking"));
        shell?.setHeaderActions?.(null);
        shell?.setRightPanel?.(null);
    }, [shell, t]);

    const loadData = useCallback(async () => {
        if (!projectId) return;
        try {
            const [entriesData, tasksData] = await Promise.all([
                librepm.timeEntriesByProject(projectId),
                librepm.tasksList(projectId),
            ]);
            setEntries(entriesData || []);
            setTasks(tasksData || []);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        } finally {
            setLoading(false);
        }
    }, [projectId, t]);

    useEffect(() => { setLoading(true); loadData(); }, [loadData]);
    // A timer stopped anywhere (header, Kanban) adds an entry here.
    useEffect(() => {
        window.addEventListener(TIME_RECORDED, loadData);
        return () => window.removeEventListener(TIME_RECORDED, loadData);
    }, [loadData]);

    const session = timer?.session;
    useEffect(() => {
        if (!session) return undefined;
        const tick = window.setInterval(() => setNow(Date.now()), 1000);
        return () => window.clearInterval(tick);
    }, [session]);

    const startTimer = async () => {
        if (!timerTaskId) { toast.warn(t("Select a task first")); return; }
        try {
            await timer.start(timerTaskId);
        } catch (e) {
            toast.error(labelled(t("Timer error"), e.message));
        }
    };

    const recordTime = async (event) => {
        event.preventDefault();
        const minutes = validMinutes(draft.durationMinutes);
        if (!draft.taskId) { toast.warn(t("Select a task first")); return; }
        if (!minutes || !draft.entryDate) { toast.warn(t("Enter a valid duration")); return; }
        setSaving(true);
        try {
            await librepm.timeEntriesCreate({ taskId: draft.taskId, entryDate: draft.entryDate, durationMinutes: minutes,
                activity: draft.activity, description: draft.description.trim() || null });
            toast.success(t("Time entry saved"));
            setDraft((prev) => ({ ...emptyEntry(), taskId: prev.taskId, entryDate: prev.entryDate, activity: prev.activity }));
            loadData();
        } catch (e) {
            toast.error(e.message);
        } finally {
            setSaving(false);
        }
    };

    const saveEdit = async (event) => {
        event.preventDefault();
        const minutes = validMinutes(editing.durationMinutes);
        if (!minutes || !editing.entryDate) { toast.warn(t("Enter a valid duration")); return; }
        try {
            const saved = await librepm.timeEntriesUpdate(editing.id, { entryDate: editing.entryDate, durationMinutes: minutes,
                activity: editing.activity, description: editing.description.trim() });
            setEntries((prev) => prev.map((e) => (e.id === saved.id ? saved : e)));
            setEditing(null);
            toast.success(t("Time entry saved"));
        } catch (e) {
            toast.error(e.message);
        }
    };

    const remove = async (entry) => {
        const ok = await modal.confirm({
            title: t("Delete this time entry?"),
            message: t("{{time}} on {{task}} will no longer count in the spent time.", { time: formatMinutes(entry.durationMinutes, t), task: entry.taskTitle }),
            danger: true, confirmLabel: t("Delete"),
        });
        if (!ok) return;
        try {
            await librepm.timeEntriesDelete(entry.id);
            setEntries((prev) => prev.filter((e) => e.id !== entry.id));
            toast.success(t("Entry deleted"));
        } catch (e) {
            toast.error(e.message);
        }
    };

    const shown = useMemo(() => (kind === "all" ? entries : entries.filter((e) => e.activity === kind)), [entries, kind]);
    const days = useMemo(() => groupByDay(shown), [shown]);
    const byKind = useMemo(() => totalsByActivity(entries), [entries]);
    const totalMinutes = shown.reduce((sum, e) => sum + (e.durationMinutes || 0), 0);

    if (!projectId) {
        return (
            <div className="text-center py-5">
                <i className="bi bi-clock fs-1 text-muted d-block mb-3" aria-hidden="true"></i>
                <h2 className="h5 text-muted">{t("Select a project to track time")}</h2>
            </div>
        );
    }
    if (loading) return <div className="d-flex justify-content-center py-5" role="status"><div className="spinner-border text-primary"></div><span className="visually-hidden">{t("Loading")}</span></div>;

    const dayTitle = (day) => (day ? new Date(`${day}T00:00:00`).toLocaleDateString(localeTag(), { weekday: "long", year: "numeric", month: "long", day: "numeric" }) : t("No date"));
    const otherProject = session && session.projectId !== projectId;

    return (
        <div className="time-page">
            <div className="time-layout">
                <section className="time-panel" aria-labelledby="time-timer-title">
                    <h2 className="time-panel-title" id="time-timer-title"><i className="bi bi-stopwatch" aria-hidden="true"></i>{t("Timer")}</h2>
                    {session ? (
                        <div className="time-timer-running" data-testid="timer-running">
                            <div className="time-timer-clock" aria-hidden="true">{clock(session.startedAt, now)}</div>
                            <p className="time-timer-task">{session.taskTitle}</p>
                            {otherProject && <p className="small text-muted mb-2">{t("This timer belongs to another project.")}</p>}
                            <button type="button" className="btn btn-primary" onClick={timer.requestStop}>
                                <i className="bi bi-stop-fill me-1" aria-hidden="true"></i>{t("Stop the timer")}
                            </button>
                        </div>
                    ) : (
                        <div className="time-timer-idle">
                            <label className="form-label" htmlFor="timer-task">{t("Task")}</label>
                            <select id="timer-task" className="form-select" value={timerTaskId} onChange={(e) => setTimerTaskId(e.target.value)} disabled={!canWrite}>
                                <option value="">{t("Select Task...")}</option>
                                {tasks.map((task) => <option key={task.id} value={task.id}>{task.title}</option>)}
                            </select>
                            <p className="form-text">{t("When you stop it, you choose whether to save the time.")}</p>
                            <button type="button" className="btn btn-outline-primary" onClick={startTimer} disabled={!canWrite || !timerTaskId}>
                                <i className="bi bi-play-fill me-1" aria-hidden="true"></i>{t("Start timer")}
                            </button>
                        </div>
                    )}
                </section>

                {canWrite && (
                    <section className="time-panel" aria-labelledby="time-record-title">
                        <h2 className="time-panel-title" id="time-record-title"><i className="bi bi-pencil-square" aria-hidden="true"></i>{t("Manual Entry")}</h2>
                        <form onSubmit={recordTime} noValidate>
                            <EntryFields idPrefix="time-new" value={draft} onChange={setDraft} tasks={tasks} t={t} />
                            <button type="submit" className="btn btn-primary mt-3" disabled={saving}>
                                <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add Entry")}
                            </button>
                        </form>
                    </section>
                )}
            </div>

            <section className="time-summary" aria-labelledby="time-summary-title">
                <h2 className="visually-hidden" id="time-summary-title">{t("Total")}</h2>
                <dl className="time-totals">
                    <div><dt>{t("Total")}</dt><dd data-testid="time-total">{formatMinutes(totalMinutes, t)}</dd></div>
                    {byKind.map(({ activity, minutes }) => (
                        <div key={activity}><dt>{t(`activity.${activity}`)}</dt><dd>{formatMinutes(minutes, t)}</dd></div>
                    ))}
                </dl>
                <div className="time-filter">
                    <label className="form-label mb-0" htmlFor="time-kind-filter">{t("Kind of work")}</label>
                    <select id="time-kind-filter" className="form-select form-select-sm" value={kind} onChange={(e) => setKind(e.target.value)}>
                        <option value="all">{t("All")}</option>
                        {ACTIVITIES.map((a) => <option key={a} value={a}>{t(`activity.${a}`)}</option>)}
                    </select>
                </div>
            </section>

            {days.length === 0 ? (
                <div className="text-center text-muted py-4">
                    <i className="bi bi-clock-history fs-1 d-block mb-2" aria-hidden="true"></i>
                    <p>{t("No time entries yet")}</p>
                </div>
            ) : days.map(({ day, entries: dayEntries, minutes }) => (
                <section key={day} className="time-day" aria-label={dayTitle(day)}>
                    <h3 className="time-day-title">
                        <span>{dayTitle(day)}</span>
                        <span className="time-day-total">{formatMinutes(minutes, t)}</span>
                    </h3>
                    <ul className="time-entries">
                        {dayEntries.map((entry) => {
                            const mine = entry.userId === me;
                            const changeable = canWrite && (mine || managesProject);
                            if (editing?.id === entry.id) {
                                return (
                                    <li key={entry.id} className="time-entry is-editing">
                                        <form onSubmit={saveEdit} aria-label={t("Edit {{name}}", { name: entry.taskTitle })} noValidate>
                                            <EntryFields idPrefix={`time-edit-${entry.id}`} value={editing} onChange={setEditing} t={t} />
                                            <div className="d-flex gap-2 justify-content-end mt-2">
                                                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setEditing(null)}>{t("Cancel")}</button>
                                                <button type="submit" className="btn btn-sm btn-primary">{t("Save Changes")}</button>
                                            </div>
                                        </form>
                                    </li>
                                );
                            }
                            return (
                                <li key={entry.id} className="time-entry" data-testid="time-entry">
                                    <i className={`bi ${entry.type === "TIMER" ? "bi-stopwatch" : "bi-keyboard"} time-entry-icon`} aria-hidden="true"></i>
                                    <span className="visually-hidden">{entry.type === "TIMER" ? t("Timer") : t("Manual Entry")}</span>
                                    <div className="time-entry-main">
                                        <div className="time-entry-task">{entry.taskTitle || t("Unknown Task")}</div>
                                        <div className="time-entry-meta">
                                            <span>{t(`activity.${entry.activity || "WORK"}`)}</span>
                                            {!mine && entry.userDisplayName && <span>{entry.userDisplayName}</span>}
                                            {entry.description && <span>{entry.description}</span>}
                                        </div>
                                    </div>
                                    <span className="time-entry-duration">{formatMinutes(entry.durationMinutes, t)}</span>
                                    {changeable && (
                                        <span className="time-entry-actions">
                                            <button type="button" className="btn btn-sm btn-link" aria-label={t("Edit {{name}}", { name: entry.taskTitle })}
                                                onClick={() => setEditing({ id: entry.id, entryDate: entry.entryDate, durationMinutes: String(entry.durationMinutes),
                                                    activity: entry.activity || "WORK", description: entry.description || "" })}>
                                                <i className="bi bi-pencil" aria-hidden="true"></i>
                                            </button>
                                            <button type="button" className="btn btn-sm btn-link text-danger" aria-label={t("Delete {{name}}", { name: entry.taskTitle })}
                                                onClick={() => remove(entry)}>
                                                <i className="bi bi-trash" aria-hidden="true"></i>
                                            </button>
                                        </span>
                                    )}
                                </li>
                            );
                        })}
                    </ul>
                </section>
            ))}
        </div>
    );
}

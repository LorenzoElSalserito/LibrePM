import { useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { backlogTasks, sprintLoad } from "../../utils/board.js";
import { priorityLabel, statusLabel } from "../../utils/status-labels.js";
import { localeTag, labelOnly, labelled, shortDay } from "../../utils/format.js";

const STATE_TONE = { PLANNED: "neutral", ACTIVE: "primary", CLOSED: "success" };
const EMPTY_SPRINT = { name: "", goal: "", startDate: "", endDate: "", capacityHours: "" };

function number(value) {
    return value.toLocaleString(localeTag());
}

function hours(minutes) {
    return number(Math.round(((minutes || 0) / 60) * 10) / 10);
}

function NewSprintForm({ projectId, onCreated }) {
    const { t } = useTranslation();
    const [open, setOpen] = useState(false);
    const [form, setForm] = useState(EMPTY_SPRINT);
    const [saving, setSaving] = useState(false);
    const set = (key) => (event) => setForm((current) => ({ ...current, [key]: event.target.value }));

    const submit = async (event) => {
        event.preventDefault();
        if (!form.name.trim()) return;
        setSaving(true);
        try {
            await librepm.sprintsCreate(projectId, {
                name: form.name.trim(),
                goal: form.goal.trim() || null,
                startDate: form.startDate || null,
                endDate: form.endDate || null,
                capacityHours: form.capacityHours === "" ? null : Number(form.capacityHours),
            });
            setForm(EMPTY_SPRINT);
            setOpen(false);
            onCreated();
        } catch (error) {
            toast.error(labelled(t("Could not create the iteration"), error.message));
        } finally {
            setSaving(false);
        }
    };

    if (!open) {
        return (
            <button type="button" className="btn btn-sm btn-primary" onClick={() => setOpen(true)}>
                <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("New iteration")}
            </button>
        );
    }
    return (
        <form className="agile-sprint-form" onSubmit={submit} aria-label={t("New iteration")}>
            <div className="agile-form-grid">
                <label className="form-label" htmlFor="sprint-name">{t("Name")}</label>
                <input id="sprint-name" className="form-control form-control-sm" value={form.name} onChange={set("name")} required maxLength={200} />
                <label className="form-label" htmlFor="sprint-goal">{t("Goal")}</label>
                <input id="sprint-goal" className="form-control form-control-sm" value={form.goal} onChange={set("goal")} maxLength={2000} />
                <label className="form-label" htmlFor="sprint-start">{t("Start")}</label>
                <input id="sprint-start" type="date" className="form-control form-control-sm" value={form.startDate} onChange={set("startDate")} />
                <label className="form-label" htmlFor="sprint-end">{t("End")}</label>
                <input id="sprint-end" type="date" className="form-control form-control-sm" value={form.endDate} min={form.startDate || undefined} onChange={set("endDate")} />
                <label className="form-label" htmlFor="sprint-capacity">{t("Capacity in hours")}</label>
                <input id="sprint-capacity" type="number" min="0" step="0.5" className="form-control form-control-sm" value={form.capacityHours} onChange={set("capacityHours")} />
            </div>
            <div className="agile-actions">
                <button type="submit" className="btn btn-sm btn-primary" disabled={saving || !form.name.trim()}>{t("Create iteration")}</button>
                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => { setOpen(false); setForm(EMPTY_SPRINT); }}>{t("Cancel")}</button>
            </div>
        </form>
    );
}

function SprintSummary({ summary }) {
    const { t } = useTranslation();
    if (!summary) return null;
    return (
        <dl className="agile-summary" data-testid="sprint-summary">
            <div><dt>{t("Tasks committed")}</dt><dd>{summary.committed}</dd></div>
            <div><dt>{t("Tasks completed")}</dt><dd>{summary.completed}</dd></div>
            <div><dt>{t("Back to the backlog")}</dt><dd>{summary.carriedOver}</dd></div>
            <div><dt>{t("Hours completed")}</dt><dd>{hours(summary.completedMinutes)} / {hours(summary.committedMinutes)}</dd></div>
            {summary.capacityHours != null && (
                <div><dt>{t("Capacity in hours")}</dt><dd>{number(summary.capacityHours)}</dd></div>
            )}
            {(summary.startDate || summary.endDate) && (
                <div><dt>{t("Period")}</dt><dd>{shortDay(summary.startDate) || "—"} – {shortDay(summary.endDate) || "—"}</dd></div>
            )}
        </dl>
    );
}

function Retrospective({ projectId, sprint, canWrite, onSaved }) {
    const { t } = useTranslation();
    const [text, setText] = useState(sprint.retrospective || "");
    const [saving, setSaving] = useState(false);
    const id = `retro-${sprint.id}`;
    const save = async () => {
        setSaving(true);
        try {
            await librepm.sprintsUpdate(projectId, sprint.id, { retrospective: text });
            toast.success(t("Retrospective saved"));
            onSaved();
        } catch (error) {
            toast.error(labelled(t("Could not save the retrospective"), error.message));
        } finally {
            setSaving(false);
        }
    };
    if (!canWrite) {
        return sprint.retrospective ? <p className="agile-retro-text"><strong>{labelOnly(t("Retrospective"))}</strong> {sprint.retrospective}</p> : null;
    }
    return (
        <div className="agile-retro">
            <label className="form-label" htmlFor={id}>{t("Retrospective")}</label>
            <textarea id={id} className="form-control form-control-sm" rows={2} value={text} maxLength={10000}
                      placeholder={t("What went well, what to change")} onChange={(event) => setText(event.target.value)} />
            <button type="button" className="btn btn-sm btn-outline-secondary" disabled={saving || text === (sprint.retrospective || "")} onClick={save}>
                {t("Save retrospective")}
            </button>
        </div>
    );
}

function SprintCard({ projectId, sprint, tasks, statusName, canWrite, hasActive, onChanged, onEdit }) {
    const { t } = useTranslation();
    const modal = useModal();
    const load = sprintLoad(sprint);
    const closed = sprint.status === "CLOSED";
    const titleId = `sprint-${sprint.id}`;
    const dates = [shortDay(sprint.startDate), shortDay(sprint.endDate)].filter(Boolean).join(" – ");

    const act = async (action) => {
        try {
            if (action === "start") await librepm.sprintsStart(projectId, sprint.id);
            if (action === "close") {
                const ok = await modal.confirm({
                    title: t("Close {{name}}?", { name: sprint.name }),
                    message: t("Unfinished tasks go back to the backlog. The totals are kept as the iteration summary."),
                    confirmLabel: t("Close iteration"),
                });
                if (!ok) return;
                await librepm.sprintsClose(projectId, sprint.id);
                toast.success(t("Iteration closed"));
            }
            if (action === "delete") {
                const ok = await modal.confirm({
                    title: t("Delete {{name}}?", { name: sprint.name }),
                    message: t("Its tasks go back to the backlog."),
                    confirmLabel: t("Delete"),
                    danger: true,
                });
                if (!ok) return;
                await librepm.sprintsDelete(projectId, sprint.id);
            }
            onChanged();
        } catch (error) {
            toast.error(labelled(t("The iteration could not be changed"), error.message));
        }
    };

    const removeTask = async (task) => {
        try {
            await librepm.tasksUpdate(projectId, task.id, { sprintId: "" });
            onChanged();
        } catch (error) {
            toast.error(labelled(t("Update error"), error.message));
        }
    };

    return (
        <section className={`agile-sprint is-${sprint.status.toLowerCase()}`} aria-labelledby={titleId} data-testid="sprint-card">
            <header className="agile-sprint-head">
                <div>
                    <h3 id={titleId} className="agile-sprint-title">{sprint.name}</h3>
                    {dates && <span className="agile-muted">{dates}</span>}
                </div>
                <StatusChip tone={STATE_TONE[sprint.status]}>{t(`iterationState.${sprint.status}`)}</StatusChip>
            </header>
            {sprint.goal && <p className="agile-goal"><strong>{labelOnly(t("Goal"))}</strong> {sprint.goal}</p>}
            {closed ? <SprintSummary summary={sprint.summary} /> : (
                <div className="agile-load">
                    <div className="agile-muted">
                        {load.capacity !== null
                            ? t("{{committed}} h committed of {{capacity}} h", { committed: number(load.committed), capacity: number(load.capacity) })
                            : t("{{committed}} h committed", { committed: number(load.committed) })}
                        {" · "}{t("{{done}} of {{total}} done", { done: sprint.doneCount, total: sprint.taskCount })}
                    </div>
                    {load.ratio !== null && (
                        <div className={`agile-meter${load.ratio > 1 ? " is-over" : ""}`} role="meter" aria-label={t("Committed hours against capacity")}
                             aria-valuemin={0} aria-valuemax={load.capacity} aria-valuenow={load.committed}>
                            <span style={{ width: `${Math.min(100, load.ratio * 100)}%` }} />
                        </div>
                    )}
                    {load.ratio !== null && load.ratio > 1 && <p className="agile-warning"><i className="bi bi-exclamation-triangle me-1" aria-hidden="true"></i>{t("More work than capacity")}</p>}
                </div>
            )}
            {!closed && (
                tasks.length === 0 ? <p className="agile-muted mb-0">{t("No tasks in this iteration yet.")}</p> : (
                    <ul className="agile-list" aria-label={t("Tasks of {{name}}", { name: sprint.name })}>
                        {tasks.map((task) => (
                            <li key={task.id}>
                                <button type="button" className="btn btn-link agile-task-title" onClick={() => onEdit(task)}>{task.title}</button>
                                <span className="agile-muted">{statusName(task)}</span>
                                {canWrite && (
                                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => removeTask(task)}
                                            aria-label={t("Back to the backlog: {{title}}", { title: task.title })}>
                                        <i className="bi bi-arrow-return-left" aria-hidden="true"></i>
                                    </button>
                                )}
                            </li>
                        ))}
                    </ul>
                )
            )}
            {sprint.status !== "PLANNED" && <Retrospective projectId={projectId} sprint={sprint} canWrite={canWrite} onSaved={onChanged} />}
            {canWrite && !closed && (
                <div className="agile-actions">
                    {sprint.status === "PLANNED" && (
                        <button type="button" className="btn btn-sm btn-primary" onClick={() => act("start")} disabled={hasActive}
                                title={hasActive ? t("Close the active iteration first") : undefined}>
                            {t("Start iteration")}
                        </button>
                    )}
                    {sprint.status === "ACTIVE" && <button type="button" className="btn btn-sm btn-primary" onClick={() => act("close")}>{t("Close iteration")}</button>}
                    <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => act("delete")}>{t("Delete")}</button>
                </div>
            )}
        </section>
    );
}

/** Backlog and sprints of a project: the same tasks as the board, planned into time boxes. */
export default function BacklogView({ projectId, tasks, sprints, statuses, canWrite, onChanged, onEdit }) {
    const { t } = useTranslation();
    const open = sprints.filter((sprint) => sprint.status !== "CLOSED")
        .sort((a, b) => (a.status === "ACTIVE" ? -1 : b.status === "ACTIVE" ? 1 : 0));
    const closed = sprints.filter((sprint) => sprint.status === "CLOSED").reverse();
    const hasActive = sprints.some((sprint) => sprint.status === "ACTIVE");
    const backlog = backlogTasks(tasks, statuses);
    const statusName = (task) => statusLabel(t, task.statusName);

    const addToSprint = async (task, sprintId) => {
        if (!sprintId) return;
        try {
            await librepm.tasksUpdate(projectId, task.id, { sprintId });
            onChanged();
        } catch (error) {
            toast.error(labelled(t("Update error"), error.message));
        }
    };

    return (
        <div className="agile-plan">
            <div className="agile-column">
                <div className="agile-column-head">
                    <h2 className="agile-heading">{t("Iterations")}</h2>
                    {canWrite && <NewSprintForm projectId={projectId} onCreated={onChanged} />}
                </div>
                {open.length === 0 && <p className="agile-muted">{t("No open iterations. Create one to plan the next weeks.")}</p>}
                {open.map((sprint) => (
                    <SprintCard key={sprint.id} projectId={projectId} sprint={sprint} canWrite={canWrite} hasActive={hasActive}
                                tasks={tasks.filter((task) => task.sprintId === sprint.id && !task.archived)}
                                statusName={statusName} onChanged={onChanged} onEdit={onEdit} />
                ))}
                {closed.length > 0 && (
                    <details className="agile-closed">
                        <summary>{t("Closed iterations ({{n}})", { n: closed.length })}</summary>
                        {closed.map((sprint) => (
                            <SprintCard key={sprint.id} projectId={projectId} sprint={sprint} canWrite={canWrite} hasActive={hasActive}
                                        tasks={[]} statusName={statusName} onChanged={onChanged} onEdit={onEdit} />
                        ))}
                    </details>
                )}
            </div>
            <section className="agile-column" aria-labelledby="backlog-heading" data-testid="backlog">
                <div className="agile-column-head">
                    <h2 id="backlog-heading" className="agile-heading">{t("Backlog")} <span className="agile-count">{backlog.length}</span></h2>
                </div>
                {backlog.length === 0 ? <p className="agile-muted">{t("The backlog is empty: every open task is in an iteration.")}</p> : (
                    <ul className="agile-list">
                        {backlog.map((task) => (
                            <li key={task.id}>
                                <button type="button" className="btn btn-link agile-task-title" onClick={() => onEdit(task)}>{task.title}</button>
                                <span className="agile-muted">{priorityLabel(t, task.priorityName)}</span>
                                {canWrite && open.length > 0 && (
                                    <select className="form-select form-select-sm agile-move" value=""
                                            aria-label={t("Add {{title}} to an iteration", { title: task.title })}
                                            onChange={(event) => addToSprint(task, event.target.value)}>
                                        <option value="">{t("Add to iteration…")}</option>
                                        {open.map((sprint) => <option key={sprint.id} value={sprint.id}>{sprint.name}</option>)}
                                    </select>
                                )}
                            </li>
                        ))}
                    </ul>
                )}
            </section>
        </div>
    );
}

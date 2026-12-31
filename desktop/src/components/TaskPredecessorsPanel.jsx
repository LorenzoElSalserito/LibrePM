import { useCallback, useEffect, useId, useRef, useState } from "react";
import { toast } from "react-toastify";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import { DAY_MINUTES, LINK_TYPES, lagDays } from "../utils/gantt-dates.js";
import { labelled } from "../utils/format.js";

/**
 * Predecessors of a saved task, the links the Gantt chart schedules with. An automatic task starts after them on
 * the first working day they allow. A link that would close a loop is refused by the server.
 */
export default function TaskPredecessorsPanel({ projectId, taskId, onChange }) {
    const { t } = useTranslation();
    const ids = useId();
    const modal = useModal();
    const heading = useRef(null);
    const can = useProjectPermissions(projectId, librepm.getCurrentUser());
    const canLink = can("DEPENDENCY_WRITE");
    const [links, setLinks] = useState([]);
    const [candidates, setCandidates] = useState([]);
    const [type, setType] = useState("FINISH_TO_START");
    const [predecessorId, setPredecessorId] = useState("");
    const [lag, setLag] = useState("0");
    const [busy, setBusy] = useState(false);

    const load = useCallback(async () => {
        const [all, tasks] = await Promise.all([librepm.dependenciesList(projectId), librepm.tasksList(projectId)]);
        const mine = (all || []).filter((link) => link.successorId === taskId);
        const linked = new Set(mine.map((link) => link.predecessorId));
        setLinks(mine);
        setCandidates((tasks || []).filter((task) => task.id !== taskId && !linked.has(task.id)));
    }, [projectId, taskId]);

    useEffect(() => {
        load().catch(() => toast.error(t("Could not load predecessors")));
    }, [load, t]);

    const add = async () => {
        if (!predecessorId) return;
        setBusy(true);
        try {
            await librepm.dependenciesCreate(projectId, {
                predecessorId, successorId: taskId, type, lag: Math.round(Number(lag) || 0) * DAY_MINUTES,
            });
            setPredecessorId("");
            setLag("0");
            await load();
            onChange?.();
        } catch (error) {
            // Tasks already linked are not offered, so a conflict means the link would close a loop.
            toast.error(error?.status === 409 ? t("This link would make the tasks wait for each other") : t("Could not add the predecessor"));
        } finally {
            setBusy(false);
        }
    };

    const remove = async (link) => {
        const ok = await modal.confirm({ title: t("Remove this predecessor?"), name: link.predecessorTitle,
            message: t("Both tasks stay: only their link is removed."), danger: true, confirmLabel: t("Remove") });
        if (!ok) return;
        setBusy(true);
        try {
            await librepm.dependenciesDelete(projectId, link.id);
            await load();
            onChange?.();
        } catch {
            toast.error(t("Could not remove the predecessor"));
        } finally {
            setBusy(false);
        }
        // Its button is gone: the keyboard goes on from the list.
        heading.current?.focus();
    };

    return (
        <section className="mb-3" aria-labelledby={`${ids}-title`} data-testid="task-predecessors">
            <h3 id={`${ids}-title`} ref={heading} tabIndex={-1} className="form-label fw-bold fs-6">{t("Predecessors")}</h3>
            {links.length === 0 ? (
                <p className="text-muted small mb-2">{t("No predecessors yet")}</p>
            ) : (
                <ul className="list-group mb-2">
                    {links.map((link) => (
                        <li key={link.id} className="list-group-item d-flex align-items-center gap-2">
                            <span className="badge text-bg-light border">{t(LINK_TYPES[link.type] ?? link.type)}</span>
                            <span className="flex-grow-1 text-truncate">{link.predecessorTitle}</span>
                            {lagDays(link) !== 0 && (
                                <span className="small text-muted">{labelled(t("Lag in working days"), lagDays(link) > 0 ? `+${lagDays(link)}` : lagDays(link))}</span>
                            )}
                            {canLink && (
                                <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => remove(link)} disabled={busy}
                                    aria-label={t("Remove predecessor {{title}}", { title: link.predecessorTitle })}>
                                    <i className="bi bi-x-lg" aria-hidden="true"></i>
                                </button>
                            )}
                        </li>
                    ))}
                </ul>
            )}
            {canLink && (
                <div className="d-flex flex-wrap gap-2 align-items-end">
                    <div className="flex-grow-1">
                        <label htmlFor={`${ids}-task`} className="form-label small mb-1">{t("Predecessor")}</label>
                        <select id={`${ids}-task`} className="form-select form-select-sm" value={predecessorId}
                            onChange={(e) => setPredecessorId(e.target.value)} disabled={busy}>
                            <option value="">{t("Choose a task")}</option>
                            {candidates.map((task) => <option key={task.id} value={task.id}>{task.title}</option>)}
                        </select>
                    </div>
                    <div>
                        <label htmlFor={`${ids}-type`} className="form-label small mb-1">{t("Link type")}</label>
                        <select id={`${ids}-type`} className="form-select form-select-sm" value={type}
                            onChange={(e) => setType(e.target.value)} disabled={busy}>
                            {Object.entries(LINK_TYPES).map(([value, label]) => <option key={value} value={value}>{t(label)}</option>)}
                        </select>
                    </div>
                    <div style={{ width: "7rem" }}>
                        <label htmlFor={`${ids}-lag`} className="form-label small mb-1">{t("Lag in working days")}</label>
                        <input id={`${ids}-lag`} type="number" step="1" className="form-control form-control-sm" value={lag}
                            onChange={(e) => setLag(e.target.value)} disabled={busy} />
                    </div>
                    <button type="button" className="btn btn-sm btn-outline-primary" onClick={add} disabled={busy || !predecessorId}>
                        {t("Add predecessor")}
                    </button>
                </div>
            )}
        </section>
    );
}

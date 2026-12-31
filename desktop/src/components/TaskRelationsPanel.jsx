import { useCallback, useEffect, useId, useRef, useState } from "react";
import { toast } from "react-toastify";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { relationLabel } from "../utils/task-activity.js";

/**
 * "Relates to" / "duplicates" links of a saved task (PRD-03). The picker offers the other tasks of the
 * same project; parent/child and blockers have their own fields.
 */
export default function TaskRelationsPanel({ projectId, taskId, disabled = false, onChange }) {
    const { t } = useTranslation();
    const ids = useId();
    const modal = useModal();
    const heading = useRef(null);
    const [relations, setRelations] = useState([]);
    const [candidates, setCandidates] = useState([]);
    const [type, setType] = useState("RELATES");
    const [targetId, setTargetId] = useState("");
    const [busy, setBusy] = useState(false);

    const load = useCallback(async () => {
        const [current, tasks] = await Promise.all([
            librepm.taskRelationsList(projectId, taskId),
            librepm.tasksList(projectId),
        ]);
        setRelations(current || []);
        setCandidates((tasks || []).filter(task => task.id !== taskId));
    }, [projectId, taskId]);

    useEffect(() => {
        load().catch(() => toast.error(t("Could not load relations")));
    }, [load, t]);

    const add = async () => {
        if (!targetId) return;
        setBusy(true);
        try {
            await librepm.taskRelationsCreate(projectId, taskId, targetId, type);
            setTargetId("");
            await load();
            onChange?.();
        } catch (error) {
            toast.error(error?.status === 409 ? t("This relation already exists") : t("Could not add the relation"));
        } finally {
            setBusy(false);
        }
    };

    const remove = async (relation) => {
        const ok = await modal.confirm({ title: t("Remove this relation?"), name: relation.taskTitle,
            message: t("Both tasks stay: only their link is removed."), danger: true, confirmLabel: t("Remove") });
        if (!ok) return;
        setBusy(true);
        try {
            await librepm.taskRelationsDelete(projectId, taskId, relation.id);
            await load();
            onChange?.();
        } catch {
            toast.error(t("Could not remove the relation"));
        } finally {
            setBusy(false);
        }
        // Its button is gone: the keyboard goes on from the list.
        heading.current?.focus();
    };

    return (
        <section className="mb-3" aria-labelledby={`${ids}-title`}>
            <h3 id={`${ids}-title`} ref={heading} tabIndex={-1} className="form-label fw-bold fs-6">{t("Relations")}</h3>
            {relations.length === 0 ? (
                <p className="text-muted small mb-2">{t("No relations yet")}</p>
            ) : (
                <ul className="list-group mb-2">
                    {relations.map(relation => (
                        <li key={relation.id} className="list-group-item d-flex align-items-center gap-2">
                            <span className="badge text-bg-light border">{relationLabel(t, relation)}</span>
                            <span className="flex-grow-1 text-truncate">{relation.taskTitle}</span>
                            <button
                                type="button"
                                className="btn btn-sm btn-outline-danger"
                                onClick={() => remove(relation)}
                                disabled={disabled || busy}
                                aria-label={t("Remove relation with {{title}}", { title: relation.taskTitle })}
                            >
                                <i className="bi bi-x-lg" aria-hidden="true"></i>
                            </button>
                        </li>
                    ))}
                </ul>
            )}
            <div className="d-flex flex-wrap gap-2 align-items-end">
                <div>
                    <label htmlFor={`${ids}-type`} className="form-label small mb-1">{t("Relation type")}</label>
                    <select id={`${ids}-type`} className="form-select form-select-sm" value={type}
                            onChange={e => setType(e.target.value)} disabled={disabled || busy}>
                        <option value="RELATES">{t("Relates to")}</option>
                        <option value="DUPLICATES">{t("Duplicates")}</option>
                    </select>
                </div>
                <div className="flex-grow-1">
                    <label htmlFor={`${ids}-target`} className="form-label small mb-1">{t("Related task")}</label>
                    <select id={`${ids}-target`} className="form-select form-select-sm" value={targetId}
                            onChange={e => setTargetId(e.target.value)} disabled={disabled || busy}>
                        <option value="">{t("Choose a task")}</option>
                        {candidates.map(task => <option key={task.id} value={task.id}>{task.title}</option>)}
                    </select>
                </div>
                <button type="button" className="btn btn-sm btn-outline-primary" onClick={add}
                        disabled={disabled || busy || !targetId}>
                    {t("Add relation")}
                </button>
            </div>
        </section>
    );
}

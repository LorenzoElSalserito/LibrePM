import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { localeTag, labelled } from "../../utils/format.js";

const TONES = { DRAFT: "info", SUBMITTED: "primary", WITHDRAWN: "neutral" };

/**
 * The submissions of a call. A draft is sent when the call is eligible; a sent one stays on record and can only be
 * withdrawn. {@code onSent} lets the page reload the call, whose status follows the first submission.
 */
export default function Submissions({ projectId, callId, canWrite, eligible, onSent }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [submissions, setSubmissions] = useState([]);
    const [notes, setNotes] = useState("");

    const load = useCallback(async () => {
        try {
            setSubmissions((await librepm.grantSubmissionsList(projectId, callId)) || []);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, callId, t]);

    useEffect(() => { load(); }, [load]);

    const put = (updated) => setSubmissions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));

    const create = async (event) => {
        event.preventDefault();
        try {
            const created = await librepm.grantSubmissionCreate(projectId, callId, { notes: notes || null });
            setSubmissions((prev) => [created, ...prev]);
            setNotes("");
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const send = async (s) => {
        try {
            put(await librepm.grantSubmissionUpdate(projectId, callId, s.id, { status: "SUBMITTED" }));
            toast.success(t("Submission sent"));
            onSent?.();
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const withdraw = async (s) => {
        const ok = await modal.confirm({ title: t("Withdraw this submission?"), name: s.notes, message: t("A withdrawn submission stays on record and can no longer change."),
            danger: true, confirmLabel: t("Withdraw") });
        if (!ok) return;
        try {
            put(await librepm.grantSubmissionUpdate(projectId, callId, s.id, { status: "WITHDRAWN" }));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (s) => {
        const ok = await modal.confirm({ title: t("Delete this draft?"), name: s.notes, danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.grantSubmissionDelete(projectId, callId, s.id);
            setSubmissions((prev) => prev.filter((x) => x.id !== s.id));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    return (
        <section className="time-panel" aria-labelledby="submissions-title">
            <h3 className="time-panel-title" id="submissions-title"><i className="bi bi-send" aria-hidden="true"></i>{t("Submissions")}</h3>
            {!eligible && submissions.some((s) => s.status === "DRAFT") && (
                <p className="fin-note"><i className="bi bi-info-circle" aria-hidden="true"></i>{t("A draft is sent once every mandatory requirement is met.")}</p>
            )}
            {submissions.length === 0 ? (
                <p className="text-muted">{t("No submissions yet")}</p>
            ) : (
                <ul className="grant-submissions">
                    {submissions.map((s) => (
                        <li key={s.id} data-testid="submission-row">
                            <div className="grant-submission-head">
                                <StatusChip tone={TONES[s.status] || "neutral"}>{t(`grants.submissionStatus.${s.status}`, { defaultValue: s.status })}</StatusChip>
                                {s.submittedAt && <span className="grant-meta">{t("Sent on {{date}}", { date: new Date(s.submittedAt).toLocaleString(localeTag()) })}</span>}
                            </div>
                            {s.notes && <p className="mb-0">{s.notes}</p>}
                            {canWrite && (
                                <div className="fin-actions">
                                    {s.status === "DRAFT" && <>
                                        <button type="button" className="btn btn-sm btn-primary" disabled={!eligible} onClick={() => send(s)}>
                                            <i className="bi bi-send me-1" aria-hidden="true"></i>{t("Send")}
                                        </button>
                                        <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => remove(s)}>
                                            <i className="bi bi-trash me-1" aria-hidden="true"></i>{t("Delete")}
                                        </button>
                                    </>}
                                    {s.status === "SUBMITTED" && (
                                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => withdraw(s)}>
                                            <i className="bi bi-arrow-counterclockwise me-1" aria-hidden="true"></i>{t("Withdraw")}
                                        </button>
                                    )}
                                </div>
                            )}
                        </li>
                    ))}
                </ul>
            )}
            {canWrite && (
                <form className="grant-add" onSubmit={create}>
                    <div className="grant-add-wide">
                        <label className="form-label" htmlFor="submission-notes">{t("Notes for a new draft")}</label>
                        <input id="submission-notes" className="form-control" value={notes} onChange={(e) => setNotes(e.target.value)} />
                    </div>
                    <button type="submit" className="btn btn-outline-primary">
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("New draft")}
                    </button>
                </form>
            )}
        </section>
    );
}

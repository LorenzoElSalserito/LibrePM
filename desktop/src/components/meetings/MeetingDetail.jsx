import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { localeTag, labelled } from "../../utils/format.js";
import { downloadBlob, exportFileName } from "../../utils/chart-export.js";
import { languageCode } from "../../languages.js";
import { MEETING_TONES, meetingWhen, shiftDay, splitLocal } from "../../utils/meetings.js";
import MeetingAgenda from "./MeetingAgenda.jsx";
import MeetingParticipants from "./MeetingParticipants.jsx";
import MeetingDecisions from "./MeetingDecisions.jsx";
import MeetingActions from "./MeetingActions.jsx";
import { orEmpty } from "../../utils/load-failed.js";

const STATUSES = ["PLANNED", "HELD", "CANCELLED"];
const FREQUENCIES = { "WEEKLY:1": "Every week", "WEEKLY:2": "Every two weeks", "MONTHLY:1": "Every month" };

const toForm = (m) => {
    const start = splitLocal(m.startsAt);
    return { title: m.title, date: start.date, start: start.time, end: splitLocal(m.endsAt).time, endDate: splitLocal(m.endsAt).date,
        location: m.location || "", description: m.description || "", status: m.status };
};

/** Only what changed: times as one local date-time, an empty place or description as none. */
function changes(form, meeting) {
    const before = toForm(meeting);
    const out = {};
    if (form.date !== before.date || form.start !== before.start) out.startsAt = `${form.date}T${form.start}`;
    // Moving the day moves the end by as many days, so a meeting past midnight still ends the day after.
    if (form.date !== before.date || form.end !== before.end) out.endsAt = `${shiftDay(before.endDate, before.date, form.date)}T${form.end}`;
    for (const field of ["title", "location", "description", "status"]) if (form[field] !== before[field]) out[field] = form[field];
    return out;
}

/** One meeting: its details, agenda, participants, general notes, decisions and actions, and its PDF. */
export default function MeetingDetail({ projectId, meetingId, can, onChanged, onDeleted }) {
    const { t, i18n } = useTranslation();
    const modal = useModal();
    const [meeting, setMeeting] = useState(null);
    const [form, setForm] = useState(null);
    const [scope, setScope] = useState("THIS");
    const [notes, setNotes] = useState("");
    const [people, setPeople] = useState([]);
    const [tasks, setTasks] = useState([]);
    const [busy, setBusy] = useState(false);
    const canWrite = can("MEETING_WRITE");

    const show = useCallback((m) => {
        setMeeting(m);
        setForm(toForm(m));
        setNotes(m.minutes || "");
    }, []);

    useEffect(() => {
        (async () => {
            try {
                const [m, readers, taskList] = await Promise.all([librepm.meetingGet(projectId, meetingId),
                    librepm.meetingPeople(projectId).catch(orEmpty([])), librepm.tasksList(projectId).catch(orEmpty([]))]);
                show(m);
                setPeople(readers || []);
                setTasks((taskList || []).filter((task) => !task.archived));
            } catch (e) {
                toast.error(labelled(t("Error loading data"), e.message));
            }
        })();
    }, [projectId, meetingId, show, t]);

    // Every change answers with the whole meeting.
    const apply = useCallback(async (request) => {
        setBusy(true);
        try {
            const updated = await request();
            setMeeting(updated);
            onChanged?.();
            return updated;
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
            return null;
        } finally {
            setBusy(false);
        }
    }, [onChanged, t]);

    if (!meeting || !form) {
        return <div className="grant-empty text-muted"><span className="spinner-border spinner-border-sm" role="status"><span className="visually-hidden">{t("Loading")}</span></span></div>;
    }

    const pending = changes(form, meeting);
    const dirty = Object.keys(pending).length > 0;
    const set = (field) => (event) => setForm({ ...form, [field]: event.target.value });
    const series = meeting.series;
    const seriesLabel = series && t(FREQUENCIES[`${series.frequency}:${series.interval}`] || "Repeats");

    const save = async (event) => {
        event.preventDefault();
        const updated = await apply(() => librepm.meetingUpdate(projectId, meeting.id, pending, scope));
        if (updated) { show(updated); toast.success(t("Changes saved")); }
    };

    const saveNotes = async () => {
        const updated = await apply(() => librepm.meetingUpdate(projectId, meeting.id, { minutes: notes }));
        if (updated) toast.success(t("Notes saved"));
    };

    const remove = async () => {
        const following = series && scope === "FOLLOWING";
        const ok = await modal.confirm({
            title: following ? t("Delete this and the following meetings?") : t("Delete this meeting?"), name: meeting.title,
            message: t("Its agenda and notes are deleted. Decisions stay in the decision log and tasks stay in the project."),
            danger: true, confirmLabel: t("Delete"),
        });
        if (!ok) return;
        try {
            await librepm.meetingDelete(projectId, meeting.id, following ? "FOLLOWING" : "THIS");
            onDeleted();
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const pdf = async () => {
        try {
            const blob = await librepm.meetingPdf(projectId, meeting.id, languageCode(i18n.language));
            downloadBlob(blob, exportFileName(meeting.title, "meeting", "pdf", new Date(`${meeting.startsAt.slice(0, 10)}T00:00`)));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const field = (name, label, props = {}) => (
        <div className={props.wide ? "grant-field-wide" : undefined}>
            <label className="form-label" htmlFor={`meeting-${name}`}>{label}</label>
            {props.multiline
                ? <textarea id={`meeting-${name}`} className="form-control" rows={2} value={form[name]} onChange={set(name)} />
                : <input id={`meeting-${name}`} className="form-control" value={form[name]} onChange={set(name)} type={props.type || "text"}
                    required={props.required} maxLength={props.maxLength} />}
        </div>
    );

    return (
        <div className="grant-detail">
            <div className="fin-head">
                <h2 className="fin-title">{meeting.title}</h2>
                <StatusChip tone={MEETING_TONES[meeting.status]}>{t(`meetings.status.${meeting.status}`)}</StatusChip>
                {series && <span className="grant-meta"><i className="bi bi-arrow-repeat me-1" aria-hidden="true"></i>{seriesLabel}</span>}
                <div className="mtg-head-actions">
                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={pdf}>
                        <i className="bi bi-file-earmark-pdf me-1" aria-hidden="true"></i>{t("Meeting notes (PDF)")}
                    </button>
                    {canWrite && (
                        <button type="button" className="btn btn-sm btn-outline-danger" onClick={remove}>
                            <i className="bi bi-trash me-1" aria-hidden="true"></i>{t("Delete")}
                        </button>
                    )}
                </div>
            </div>
            <p className="mtg-when"><i className="bi bi-clock" aria-hidden="true"></i>{meetingWhen(meeting, localeTag())}
                {meeting.location && <><span aria-hidden="true">·</span><i className="bi bi-geo-alt" aria-hidden="true"></i>{meeting.location}</>}</p>

            <section className="time-panel" aria-labelledby="meeting-details-title">
                <h3 className="time-panel-title" id="meeting-details-title"><i className="bi bi-card-text" aria-hidden="true"></i>{t("Details")}</h3>
                <form onSubmit={save}>
                    <fieldset disabled={!canWrite || busy} className="grant-form">
                        <legend className="visually-hidden">{t("Details")}</legend>
                        {field("title", t("Title"), { required: true, wide: true, maxLength: 255 })}
                        {field("date", t("Date"), { type: "date", required: true })}
                        {field("start", t("Starts at"), { type: "time", required: true })}
                        {field("end", t("Ends at"), { type: "time", required: true })}
                        <div>
                            <label className="form-label" htmlFor="meeting-status">{t("Status")}</label>
                            <select id="meeting-status" className="form-select" value={form.status} onChange={set("status")}>
                                {STATUSES.map((s) => <option key={s} value={s}>{t(`meetings.status.${s}`)}</option>)}
                            </select>
                        </div>
                        {field("location", t("Place or link"), { wide: true, maxLength: 500 })}
                        {field("description", t("Purpose"), { multiline: true, wide: true })}
                        {series && canWrite && (
                            <fieldset className="grant-field-wide mtg-scope">
                                <legend className="form-label">{t("Changes and deletion apply to")}</legend>
                                {[["THIS", "This meeting only"], ["FOLLOWING", "This and the following meetings of the series"]].map(([value, label]) => (
                                    <div className="form-check form-check-inline" key={value}>
                                        <input className="form-check-input" type="radio" name="meeting-scope" id={`meeting-scope-${value}`} value={value}
                                            checked={scope === value} onChange={() => setScope(value)} />
                                        <label className="form-check-label" htmlFor={`meeting-scope-${value}`}>{t(label)}</label>
                                    </div>
                                ))}
                                <p className="mtg-hint">{t("Status and notes always stay with this meeting.")}</p>
                            </fieldset>
                        )}
                        {canWrite && (
                            <div className="grant-field-wide fin-actions">
                                <button type="submit" className="btn btn-primary" disabled={!dirty || busy}>
                                    <i className="bi bi-check-lg me-1" aria-hidden="true"></i>{t("Save Changes")}
                                </button>
                                <button type="button" className="btn btn-outline-secondary" disabled={!dirty || busy} onClick={() => setForm(toForm(meeting))}>
                                    {t("Undo changes")}
                                </button>
                            </div>
                        )}
                    </fieldset>
                </form>
            </section>

            <MeetingAgenda meeting={meeting} projectId={projectId} canWrite={canWrite} busy={busy} apply={apply} tasks={tasks} />
            <MeetingParticipants meeting={meeting} projectId={projectId} canWrite={canWrite} busy={busy} apply={apply} people={people} />

            <section className="time-panel" aria-labelledby="meeting-notes-title">
                <h3 className="time-panel-title" id="meeting-notes-title"><i className="bi bi-journal-text" aria-hidden="true"></i>{t("General notes")}</h3>
                <label className="visually-hidden" htmlFor="meeting-notes">{t("General notes")}</label>
                <textarea id="meeting-notes" className="form-control" rows={4} value={notes} readOnly={!canWrite}
                    placeholder={canWrite ? t("What was said outside the agenda items") : undefined} onChange={(e) => setNotes(e.target.value)} />
                {canWrite && (
                    <div className="fin-actions mt-2">
                        <button type="button" className="btn btn-sm btn-primary" disabled={busy || notes === (meeting.minutes || "")} onClick={saveNotes}>
                            <i className="bi bi-check-lg me-1" aria-hidden="true"></i>{t("Save notes")}
                        </button>
                    </div>
                )}
            </section>

            <MeetingDecisions meeting={meeting} projectId={projectId} canWrite={canWrite} canRequest={can("PROJECT_WRITE")} busy={busy} apply={apply} />
            <MeetingActions meeting={meeting} projectId={projectId} canWrite={canWrite && can("TASK_WRITE")} busy={busy} apply={apply} people={people} />
        </div>
    );
}

import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import MeetingDetail from "./MeetingDetail.jsx";
import NewMeeting from "./NewMeeting.jsx";
import { localeTag, labelled } from "../../utils/format.js";
import { MEETING_TONES, meetingGroups, meetingWhen } from "../../utils/meetings.js";

/**
 * The meetings of the project: upcoming and past ones, and the selected meeting with its agenda, participants,
 * notes, decisions and actions. Meetings here are work meetings of the project.
 */
/** The meeting to open that means "a new one". */
export const NEW_MEETING = "new";

export default function MeetingsView({ projectId, can, openId, onOpened }) {
    const { t } = useTranslation();
    const [meetings, setMeetings] = useState([]);
    const [selectedId, setSelectedId] = useState(null);
    const [creating, setCreating] = useState(false);
    const [shownProject, setShownProject] = useState(projectId);
    // Refused by the server too: the permissions of a role without project read cannot be asked for beforehand.
    const [refused, setRefused] = useState(false);
    const canWrite = can("MEETING_WRITE");

    // Another project: the meeting of the previous one closes (a meeting opened from the calendar is selected below).
    if (shownProject !== projectId) {
        setShownProject(projectId);
        setSelectedId(null);
        setCreating(false);
        setMeetings([]);
        setRefused(false);
    }

    const load = useCallback(async () => {
        try {
            setMeetings((await librepm.meetingsList(projectId)) || []);
        } catch (e) {
            if (e.status === 403) setRefused(true);
            else toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, t]);

    useEffect(() => { load(); }, [load]);

    // A meeting opened from the calendar, or a new one asked for from the command palette (openId NEW_MEETING).
    useEffect(() => {
        if (!openId) return;
        const fresh = openId === NEW_MEETING;
        setSelectedId(fresh ? null : openId);
        setCreating(fresh);
        onOpened?.();
    }, [openId, onOpened]);

    if (refused || !can("MEETING_READ")) {
        return (
            <div className="text-center py-5 text-muted">
                <i className="bi bi-lock fs-1 d-block mb-3" aria-hidden="true"></i>
                <p>{t("Your role in this project does not include meetings.")}</p>
            </div>
        );
    }

    const { upcoming, past } = meetingGroups(meetings);
    const locale = localeTag();

    const created = async (meeting) => {
        setCreating(false);
        await load();
        setSelectedId(meeting.id);
    };

    const list = (items, title, id) => items.length > 0 && (
        <div className="mtg-group">
            <h3 className="mtg-group-title" id={id}>{title}</h3>
            <ul className="grant-calls" aria-labelledby={id}>
                {items.map((m) => (
                    <li key={m.id}>
                        <button type="button" className={`grant-call ${m.id === selectedId ? "is-selected" : ""}`}
                            aria-current={m.id === selectedId ? "true" : undefined}
                            onClick={() => { setSelectedId(m.id); setCreating(false); }}>
                            <span className="grant-call-title">
                                {m.seriesId && <i className="bi bi-arrow-repeat me-1" aria-label={t("Repeats")} role="img"></i>}
                                {m.title}
                            </span>
                            <StatusChip tone={MEETING_TONES[m.status]}>{t(`meetings.status.${m.status}`)}</StatusChip>
                            <span className={`grant-meta ${m.status === "CANCELLED" ? "mtg-cancelled" : ""}`}>{meetingWhen(m, locale)}</span>
                        </button>
                    </li>
                ))}
            </ul>
        </div>
    );

    return (
        <div className="grant-layout">
            <section className="grant-list" aria-labelledby="meetings-title">
                <div className="mtg-list-head">
                    <h2 className="fin-section-title" id="meetings-title"><i className="bi bi-people" aria-hidden="true"></i>{t("Meetings")}</h2>
                    {canWrite && (
                        <button type="button" className="btn btn-sm btn-primary" aria-pressed={creating} onClick={() => setCreating(true)}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("New meeting")}
                        </button>
                    )}
                </div>
                {meetings.length === 0 && <p className="text-muted small mb-0">{t("No meetings yet")}</p>}
                {list(upcoming, t("Upcoming"), "meetings-upcoming")}
                {list(past, t("Past"), "meetings-past")}
            </section>

            {creating ? (
                <NewMeeting projectId={projectId} onCreated={created} onCancel={() => setCreating(false)} />
            ) : selectedId ? (
                <MeetingDetail key={selectedId} projectId={projectId} meetingId={selectedId} can={can}
                    onChanged={load} onDeleted={() => { setSelectedId(null); load(); }} />
            ) : (
                <div className="grant-empty text-muted">
                    <i className="bi bi-people fs-1 d-block mb-3" aria-hidden="true"></i>
                    <p className="mb-0">{t("Select a meeting to see its agenda and notes")}</p>
                </div>
            )}
        </div>
    );
}

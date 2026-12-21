import { useState, useEffect, useCallback, useMemo } from "react";
import StatusChip from "../components/StatusChip.jsx";
import { Calendar, dateFnsLocalizer } from "react-big-calendar";
import { format, parse, parseISO, startOfWeek, getDay, setMonth, setYear, addDays } from "date-fns";
import { it, enGB, de, es, fr, nl, pl, pt } from "date-fns/locale";
import { languageCode } from "../languages.js";
import "react-big-calendar/lib/css/react-big-calendar.css";
import { librepm } from "@api/librepm.js";
import { toast } from "react-toastify";
import TaskEditorModal from "../components/TaskEditorModal.jsx";
import { useTranslation } from 'react-i18next';
import { priorityLabel, statusLabel } from "../utils/status-labels.js";
import { calendarEvents } from "../utils/roadmap.js";
import RoadmapView from "../components/planning/RoadmapView.jsx";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import MeetingsView, { NEW_MEETING } from "../components/meetings/MeetingsView.jsx";
import { meetingEvents, meetingWhen } from "../utils/meetings.js";
import { localeTag, labelled } from "../utils/format.js";

/**
 * Calendar, roadmap and meetings of the current project, or calendar and roadmap of every project the person reads.
 * The calendar shows tasks by their dates, milestones, version release days and meetings; the roadmap lists versions,
 * milestones and iterations by month and manages the versions of the project; the meetings view keeps each meeting's
 * agenda, participants, notes, decisions and actions. A click on an empty day creates a task in the current project.
 */

// ========================================
// Configurazione Localizer date-fns
// ========================================

// One date-fns locale per interface language (English in its European form, like the rest of the app).
const locales = { it, en: enGB, de, es, fr, nl, pl, pt };

const localizer = dateFnsLocalizer({
    format,
    parse,
    startOfWeek: () => startOfWeek(new Date(), { weekStartsOn: 1 }), // Monday
    getDay,
    locales,
});

// ========================================
// CalendarPage Component
// ========================================

// Tasks expose their workflow state as statusName/priorityName (TaskResponse).
const STATUS_TONES = {
    IN_PROGRESS: "primary", REVIEW: "info", BLOCKED: "danger",
    DONE: "success", CANCELLED: "neutral",
};
const PRIORITY_TONES = { MEDIUM: "warning", HIGH: "danger", CRITICAL: "danger" };

/** The meeting the navigation asks for: one by id, a new one, or none. */
function requestedMeeting(navContext) {
    return navContext?.newMeeting ? NEW_MEETING : navContext?.meetingId || null;
}

export default function CalendarPage({ shell }) {
    const { t, i18n } = useTranslation();
    const projectId = shell?.currentProject?.id;
    const can = useProjectPermissions(projectId, shell?.currentUser?.id);
    const navContext = shell?.navContext;
    const [mode, setMode] = useState(navContext?.mode === "meetings" ? "meetings" : "calendar");
    const [openMeetingId, setOpenMeetingId] = useState(requestedMeeting(navContext));
    const [meetings, setMeetings] = useState([]);
    const [scope, setScope] = useState("project");
    const allProjects = scope === "all" || !projectId;
    const [tasks, setTasks] = useState([]);
    const [roadmapItems, setRoadmapItems] = useState([]);
    const [versions, setVersions] = useState([]);
    const [loading, setLoading] = useState(true);
    const [selectedEvent, setSelectedEvent] = useState(null);
    const [currentDate, setCurrentDate] = useState(new Date());
    const [currentView, setCurrentView] = useState("month");
    const [showTaskModal, setShowTaskModal] = useState(false);
    const [taskDefaults, setTaskDefaults] = useState(null);

    const messages = useMemo(() => ({
        allDay: t("All Day"),
        previous: t("Back"),
        next: t("Next"),
        today: t("Today"),
        month: t("Month"),
        week: t("Week"),
        day: t("Day"),
        agenda: t("Agenda"),
        date: t("Date"),
        time: t("Time"),
        event: t("Event"),
        noEventsInRange: t("No events in this range"),
        showMore: (total) => `+ ${total} ${t("more")}`,
    }), [t]);

    // Nomi mesi localizzati
    const MONTHS = useMemo(() => {
        const months = [];
        for (let i = 0; i < 12; i++) {
            months.push(format(new Date(2023, i, 1), 'MMMM', { locale: locales[languageCode(i18n.language)] }));
        }
        return months;
    }, [i18n.language]);

    // Ten years before and after the current one
    const years = useMemo(() => {
        const currentYear = new Date().getFullYear();
        const yearsArray = [];
        for (let y = currentYear - 10; y <= currentYear + 10; y++) {
            yearsArray.push(y);
        }
        return yearsArray;
    }, []);

    const handleMonthChange = useCallback((e) => {
        const newMonth = parseInt(e.target.value, 10);
        setCurrentDate(prev => setMonth(prev, newMonth));
    }, []);

    const handleYearChange = useCallback((e) => {
        const newYear = parseInt(e.target.value, 10);
        setCurrentDate(prev => setYear(prev, newYear));
    }, []);

    // Setup shell
    const projects = shell?.projects;
    const loadTasks = useCallback(async () => {
        try {
            const scopeIds = allProjects ? (projects || []).map((p) => p.id) : [projectId];
            const [lists, items, versionList] = await Promise.all([
                // A project the person can no longer read simply adds nothing.
                Promise.all(scopeIds.map((id) => librepm.tasksList(id).catch(() => []))),
                librepm.roadmap(allProjects ? null : projectId).catch(() => []),
                allProjects ? Promise.resolve([]) : librepm.versionsList(projectId).catch(() => []),
            ]);
            setTasks(lists.flat().filter(Boolean));
            setRoadmapItems(Array.isArray(items) ? items : []);
            setVersions(Array.isArray(versionList) ? versionList : []);
        } catch (e) {
            toast.error(labelled(t("Error loading tasks"), e.message));
        } finally {
            setLoading(false);
        }
    }, [allProjects, projectId, projects, t]);

    // Meetings of the weeks around the month shown, from every project the person reads.
    const month = format(currentDate, "yyyy-MM");
    const loadMeetings = useCallback(async () => {
        const first = parseISO(`${month}-01`);
        const from = addDays(first, -7);
        const to = addDays(new Date(first.getFullYear(), first.getMonth() + 1, 0), 14);
        const found = await librepm.meetingsCalendar(format(from, "yyyy-MM-dd"), format(to, "yyyy-MM-dd")).catch(() => []);
        setMeetings((found || []).filter((m) => allProjects || m.projectId === projectId));
    }, [month, allProjects, projectId]);

    useEffect(() => { if (mode === "calendar") loadMeetings(); }, [mode, loadMeetings]);

    // A meeting asked for by the navigation opens in the meetings view, even when the page is already shown.
    useEffect(() => {
        if (navContext?.mode !== "meetings") return;
        setMode("meetings");
        setOpenMeetingId(requestedMeeting(navContext));
    }, [navContext]);

    useEffect(() => {
        shell?.setTitle?.(t("Calendar"));
        if (mode === "meetings") {
            shell?.setHeaderActions?.(null);
            return undefined;
        }
        shell?.setHeaderActions?.(
            <div className="d-flex gap-2 align-items-center flex-wrap">
                <select aria-label={t("Month")}
                    className="form-select form-select-sm calendar-month-field"
                    value={currentDate.getMonth()}
                    onChange={handleMonthChange}
                >
                    {MONTHS.map((month, idx) => (
                        <option key={idx} value={idx}>{month}</option>
                    ))}
                </select>

                <select aria-label={t("Year")}
                    className="form-select form-select-sm calendar-year-field"
                    value={currentDate.getFullYear()}
                    onChange={handleYearChange}
                >
                    {years.map(year => (
                        <option key={year} value={year}>{year}</option>
                    ))}
                </select>

                <div className="vr d-none d-md-block"></div>

                <button
                    type="button"
                    className="btn btn-sm btn-outline-primary"
                    onClick={() => setCurrentDate(new Date())}
                    title={t("Go to today")}
                >
                    <i className="bi bi-calendar-date me-1" aria-hidden="true"></i>
                    {t("Today")}
                </button>

                <button
                    type="button"
                    className="btn btn-sm btn-outline-secondary"
                    onClick={() => { loadTasks(); loadMeetings(); }}
                    title={t("Refresh")}
                    aria-label={t("Refresh")}
                >
                    <i className="bi bi-arrow-clockwise" aria-hidden="true"></i>
                </button>
            </div>
        );

        return () => {
            shell?.setHeaderActions?.(null);
        };
    }, [shell, currentDate, handleMonthChange, handleYearChange, years, t, MONTHS, loadTasks, loadMeetings, mode]);

    const projectNames = useMemo(() => (allProjects
        ? Object.fromEntries((projects || []).map((p) => [p.id, p.name])) : null), [allProjects, projects]);
    const events = useMemo(() => [...calendarEvents(tasks, roadmapItems, { projectNames, versionLabel: t("Version") }),
        ...meetingEvents(meetings, { projectNames })], [tasks, roadmapItems, meetings, projectNames, t]);

    // A meeting from the calendar opens in the meetings view of its project.
    const openMeeting = useCallback((meeting) => {
        const project = (projects || []).find((p) => p.id === meeting.projectId);
        if (project && project.id !== projectId) shell?.setCurrentProject?.(project);
        setScope("project");
        setOpenMeetingId(meeting.id);
        setMode("meetings");
    }, [projects, projectId, shell]);
    const meetingOpened = useCallback(() => setOpenMeetingId(null), []);

    useEffect(() => {
        if (mode === "meetings") {
            shell?.setRightPanel?.(null);
            return;
        }
        shell?.setRightPanel?.(
            <div className="d-flex flex-column gap-3">
                <div className="fw-bold">{t("Task Calendar")}</div>
                <div className="jl-muted small">
                    {t("View tasks with deadlines on the calendar. Click on a day to create a new event.")}
                </div>
                <ul className="calendar-legend small" aria-label={t("Legend")}>
                    <li><span className="calendar-swatch calendar-milestone" aria-hidden="true"></span>◆ {t("Milestone")}</li>
                    <li><span className="calendar-swatch calendar-version" aria-hidden="true"></span>{t("Version release")}</li>
                    <li><span className="calendar-swatch calendar-meeting" aria-hidden="true"></span>{t("Meeting")}</li>
                    <li><span className="calendar-swatch calendar-overdue" aria-hidden="true"></span>{t("Overdue")}</li>
                </ul>

                {selectedEvent?.kind === "meeting" && (
                    <div className="p-3 border rounded-3 bg-white">
                        <div className="fw-bold mb-2">{selectedEvent.resource.title}</div>
                        <div className="small text-muted mb-2">
                            <i className="bi bi-clock me-1" aria-hidden="true"></i>{meetingWhen(selectedEvent.resource, localeTag())}
                        </div>
                        {selectedEvent.resource.location && (
                            <div className="small text-muted mb-2"><i className="bi bi-geo-alt me-1" aria-hidden="true"></i>{selectedEvent.resource.location}</div>
                        )}
                        <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => openMeeting(selectedEvent.resource)}>
                            <i className="bi bi-box-arrow-up-right me-1" aria-hidden="true"></i>{t("Open meeting")}
                        </button>
                    </div>
                )}

                {selectedEvent && selectedEvent.kind !== "version" && selectedEvent.kind !== "meeting" && (
                    <div className="p-3 border rounded-3 bg-white">
                        <div className="fw-bold mb-2">{selectedEvent.title}</div>
                        <div className="small text-muted mb-2">
                            <i className="bi bi-calendar3 me-1"></i>
                            {format(selectedEvent.start, "dd MMMM yyyy", { locale: locales[languageCode(i18n.language)] })}
                        </div>
                        <div className="d-flex gap-2">
                            <StatusChip tone={STATUS_TONES[selectedEvent.resource?.statusName]}>
                                {statusLabel(t, selectedEvent.resource?.statusName)}
                            </StatusChip>
                            <StatusChip tone={PRIORITY_TONES[selectedEvent.resource?.priorityName]}>
                                {priorityLabel(t, selectedEvent.resource?.priorityName) || t('Medium')}
                            </StatusChip>
                        </div>
                    </div>
                )}

                <div className="p-2 border rounded-3 bg-white">
                    <div className="small fw-bold mb-2">{t("Statistics")}</div>
                    <div className="small text-muted">
                        <div>{labelled(t("Events on calendar"), tasks.filter(t => !t.archived && (t.plannedStart || t.deadline)).length)}</div>
                        <div>{labelled(t("Tasks with deadline"), tasks.filter(t => t.deadline).length)}</div>
                        <div>{labelled(t("This month"), tasks.filter(t => {
                            if (t.archived) return false;
                            const d = t.plannedStart ? new Date(t.plannedStart) : t.deadline ? parseISO(t.deadline) : null;
                            if (!d) return false;
                            return d.getMonth() === currentDate.getMonth() &&
                                d.getFullYear() === currentDate.getFullYear();
                        }).length)}</div>
                        <div>{labelled(t("Overdue"), events.filter((event) => event.isOverdue).length)}</div>
                    </div>
                </div>
            </div>
        );
    }, [shell, selectedEvent, tasks, events, currentDate, t, i18n.language, openMeeting, mode]);


    useEffect(() => {
        loadTasks();
    }, [loadTasks]);

    // Colours come from the theme tokens (styles/planning.css); the shape and the ◆ tell milestones and versions apart.
    const eventStyleGetter = useCallback((event) => {
        const state = event.kind === "meeting" ? (event.resource.status === "CANCELLED" ? "cancelled" : "open")
            : event.isOverdue ? "overdue" : event.resource?.statusName === "DONE" ? "done"
            : event.resource?.statusName === "IN_PROGRESS" ? "active" : "open";
        return { className: `calendar-event calendar-${event.kind} calendar-${state}` };
    }, []);

    // Click su evento
    const handleSelectEvent = useCallback((event) => {
        setSelectedEvent(event);
    }, []);

    // A click on an empty day opens the task editor with that day, in the current project.
    const handleSelectSlot = useCallback((slotInfo) => {
        if (allProjects) return;
        const clickedDate = slotInfo.start;
        setTaskDefaults({
            plannedStart: clickedDate,
            plannedFinish: addDays(clickedDate, 1),
            deadline: addDays(clickedDate, 1),
        });
        setShowTaskModal(true);
    }, [allProjects]);

    // Render loading
    if (loading) {
        return (
            <div className="d-flex justify-content-center align-items-center py-5">
                <div className="spinner-border text-primary" role="status">
                    <span className="visually-hidden">{t("Loading")}</span>
                </div>
            </div>
        );
    }

    return (
        <div className="calendar-page h-100 p-3">
            <div className="calendar-toolbar" role="toolbar" aria-label={t("Calendar options")}>
                <div className="jl-mode-switch" role="group" aria-label={t("View")}>
                    <button type="button" className="btn btn-sm" aria-pressed={mode === "calendar"} onClick={() => setMode("calendar")}>
                        <i className="bi bi-calendar3" aria-hidden="true"></i>{t("Calendar")}
                    </button>
                    <button type="button" className="btn btn-sm" aria-pressed={mode === "roadmap"} onClick={() => setMode("roadmap")}>
                        <i className="bi bi-signpost-2" aria-hidden="true"></i>{t("Roadmap")}
                    </button>
                    <button type="button" className="btn btn-sm" aria-pressed={mode === "meetings"} onClick={() => setMode("meetings")}>
                        <i className="bi bi-people" aria-hidden="true"></i>{t("Meetings")}
                    </button>
                </div>
                {mode !== "meetings" && (
                <div className="jl-mode-switch" role="group" aria-label={t("Projects shown")}>
                    <button type="button" className="btn btn-sm" aria-pressed={!allProjects} disabled={!projectId} onClick={() => setScope("project")}>
                        {t("This project")}
                    </button>
                    <button type="button" className="btn btn-sm" aria-pressed={allProjects} onClick={() => setScope("all")}>
                        {t("All projects")}
                    </button>
                </div>
                )}
                {allProjects && mode === "calendar" && (
                    <p className="jl-muted small mb-0">{t("To add a task from a day, show only the current project.")}</p>
                )}
            </div>
            {mode === "meetings" ? (
                projectId ? (
                    <MeetingsView projectId={projectId} can={can} openId={openMeetingId} onOpened={meetingOpened} />
                ) : (
                    <div className="text-center py-5 text-muted">
                        <i className="bi bi-folder2-open fs-1 d-block mb-3" aria-hidden="true"></i>
                        <p>{t("Select a project")}</p>
                    </div>
                )
            ) : mode === "roadmap" ? (
                <RoadmapView items={roadmapItems} allProjects={allProjects} projectId={projectId} versions={versions}
                    canWrite={can("TASK_WRITE")} onChanged={loadTasks} />
            ) : (
            <div className="calendar-container bg-white rounded shadow-sm p-3">
                <Calendar
                    localizer={localizer}
                    events={events}
                    startAccessor="start"
                    endAccessor="end"
                    style={{ height: "100%" }}
                    messages={messages}
                    culture={languageCode(i18n.language)}
                    views={["month", "week", "day", "agenda"]}
                    view={currentView}
                    onView={setCurrentView}
                    date={currentDate}
                    onNavigate={setCurrentDate}
                    eventPropGetter={eventStyleGetter}
                    onSelectEvent={handleSelectEvent}
                    popup
                    selectable={!allProjects}
                    onSelectSlot={handleSelectSlot}
                />
            </div>
            )}

            {shell?.currentProject && (
                <TaskEditorModal
                    projectReference={shell?.currentProject?.reference}
                    show={showTaskModal}
                    onHide={() => { setShowTaskModal(false); setTaskDefaults(null); }}
                    projectId={shell.currentProject.id}
                    onSaved={loadTasks}
                    defaults={taskDefaults}
                />
            )}

        </div>
    );
}

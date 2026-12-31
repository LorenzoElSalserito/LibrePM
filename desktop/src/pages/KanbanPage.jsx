import { parseISO } from "date-fns";
import { useState, useEffect, useCallback, useMemo, useRef } from "react";
import { librepm } from "@api/librepm.js";
import { toast } from "react-toastify";
import { useTranslation } from 'react-i18next';
import { useWorkflow } from "../hooks/useWorkflow.js";
import { priorityLabel, statusLabel } from "../utils/status-labels.js";
import ToneChip from "../components/ToneChip.jsx";
import ActionMenu from "../components/ActionMenu.jsx";
import TaskEditorModal from "../components/TaskEditorModal.jsx";
import ReadOnlyNote from "../components/ReadOnlyNote.jsx";
import BacklogView from "../components/agile/BacklogView.jsx";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import { useModal } from "../hooks/useModal.js";
import { localeTag, labelled } from "../utils/format.js";
import {
    BACKLOG, BOARD_FIELDS, LANE_FIELDS, NO_VERSION, TASK_TYPES, UNASSIGNED,
    columnKey, fieldChange, filterBySprint, transitionAllowed, wipState,
} from "../utils/board.js";
import { orEmpty } from "../utils/load-failed.js";

/**
 * Kanban: the project's tasks as cards in columns of one field (status by default, or assignee, priority, sprint,
 * type), optionally split into rows of another field. Moving a card changes that field of the task; the board keeps
 * no data of its own. The second view plans the backlog into sprints.
 */

const STATUS_ICONS = {
    "TODO": "bi-circle",
    "IN_PROGRESS": "bi-play-circle",
    "DONE": "bi-check-circle",
    "REVIEW": "bi-eye",
    "BLOCKED": "bi-x-circle",
};

// Status columns in the order work flows: to do, in progress, blocked, done, archived.
const CATEGORY_ORDER = ["TODO", "IN_PROGRESS", "BLOCKED", "DONE", "ARCHIVED"];
const categoryRank = (status) => {
    const rank = CATEGORY_ORDER.indexOf(status.category);
    return rank === -1 ? CATEGORY_ORDER.length : rank;
};

const FIELD_LABELS = { status: "Status", assignee: "Assignee", priority: "Priority", sprint: "Iteration", version: "Version", type: "Type", none: "None" };

// ========================================
// KanbanCard
// ========================================

function KanbanCard({ task, targets, readOnly, canTime, sprintName, onMove, onEdit, onDelete, onTimerToggle, timerTaskId, t }) {
    const [isDragging, setIsDragging] = useState(false);

    const priorityBg = task.priorityColor || "var(--text-muted)";
    const isOverdue = task.deadline && parseISO(task.deadline) < new Date() && task.statusName !== "DONE";
    const isTimerRunningOnThis = timerTaskId === task.id;
    const checklistProgress = task.checklistItems?.length > 0
        ? `${task.checklistItems.filter(i => i.done).length}/${task.checklistItems.length}`
        : null;

    return (
        <div
            className={`kanban-card card ${isDragging ? "dragging" : ""} ${isTimerRunningOnThis ? "is-timing" : ""}`}
            draggable={!readOnly}
            onDragStart={(e) => { e.dataTransfer.setData("taskId", task.id); setIsDragging(true); }}
            onDragEnd={() => setIsDragging(false)}
            style={{ "--card-accent": priorityBg }}
        >
            <div className="card-body">
                <div className="d-flex justify-content-between align-items-start gap-2">
                    <h6 className="kanban-card-title card-title mb-0 flex-grow-1">{task.title}</h6>
                    {!readOnly && <ActionMenu trigger={{ className: "btn btn-sm btn-link text-muted p-0", "aria-label": t("Actions"), title: t("Actions"),
                        children: <i className="bi bi-three-dots-vertical" aria-hidden="true"></i> }}>
                        <li>
                            <button className="dropdown-item" onClick={() => onEdit(task)}>
                                <i className="bi bi-pencil me-2"></i>{t("Edit")}
                            </button>
                        </li>
                        {/* Alternative to dragging (WCAG 2.5.7): move the card from its menu. */}
                        {targets.length > 0 && <>
                            <li><hr className="dropdown-divider" /></li>
                            <li><h6 className="dropdown-header">{t("Move to")}</h6></li>
                            {targets.map((column) => (
                                <li key={column.key}>
                                    <button className="dropdown-item" data-testid="kanban-move" onClick={() => onMove(task, column.key)}>
                                        <i className={`bi ${column.icon || "bi-arrow-right"} me-2`} aria-hidden="true"></i>{column.label}
                                    </button>
                                </li>
                            ))}
                        </>}
                        <li><hr className="dropdown-divider" /></li>
                        <li>
                            <button className="dropdown-item text-danger" onClick={() => onDelete(task)}>
                                <i className="bi bi-trash me-2"></i>{t("Delete")}
                            </button>
                        </li>
                    </ActionMenu>}
                </div>

                {task.description && <p className="kanban-card-text card-text text-muted small">{task.description}</p>}

                <div className="kanban-card-meta">
                    {task.priorityName && <ToneChip color={task.priorityColor}>{priorityLabel(t, task.priorityName)}</ToneChip>}
                    {checklistProgress && (
                        <span className="badge kanban-chip"><i className="bi bi-check2-square me-1" aria-hidden="true"></i>{checklistProgress}</span>
                    )}
                    {sprintName && <span className="badge kanban-chip" title={t("Iteration")}><i className="bi bi-flag me-1" aria-hidden="true"></i>{sprintName}</span>}
                    {task.deadline && (
                        <span className={`small ms-auto ${isOverdue ? "text-danger fw-bold" : "text-muted"}`}>
                            <i className={`bi ${isOverdue ? "bi-exclamation-triangle" : "bi-calendar"} me-1`} aria-hidden="true"></i>
                            {parseISO(task.deadline).toLocaleDateString(localeTag(), { day: "2-digit", month: "short" })}
                        </span>
                    )}
                    {(canTime || isTimerRunningOnThis) && <button
                        className={`btn btn-sm p-1 ${task.deadline ? "" : "ms-auto"} ${isTimerRunningOnThis ? "btn-success" : "btn-outline-secondary"}`}
                        onClick={() => onTimerToggle(task)}
                        aria-pressed={isTimerRunningOnThis}
                        title={isTimerRunningOnThis ? t("Stop timer") : t("Start timer")}
                        aria-label={isTimerRunningOnThis ? t("Stop timer") : t("Start timer")}
                    >
                        <i className={`bi ${isTimerRunningOnThis ? "bi-stop-fill" : "bi-play-fill"}`} aria-hidden="true"></i>
                    </button>}
                </div>
            </div>
        </div>
    );
}

// ========================================
// KanbanColumn
// ========================================

function KanbanColumn({ column, count, empty, limit, readOnly, onDropTask, children, t }) {
    const [isDragOver, setIsDragOver] = useState(false);
    const wip = wipState(count, limit);

    return (
        <div
            className={`kanban-column ${isDragOver ? "drag-over" : ""} ${wip ? `wip-${wip}` : ""}`}
            onDragOver={(e) => { if (!readOnly) { e.preventDefault(); setIsDragOver(true); } }}
            onDragLeave={() => setIsDragOver(false)}
            onDrop={(e) => {
                e.preventDefault();
                setIsDragOver(false);
                onDropTask(e.dataTransfer.getData("taskId"));
            }}
        >
            <div className="kanban-column-header" style={column.color ? { "--tone": column.color } : undefined}>
                <span className="fw-bold">
                    <i className={`bi ${column.icon} me-2`} aria-hidden="true"></i>
                    {column.label}
                </span>
                <span className="badge kanban-count" data-testid="kanban-count">
                    {limit ? `${count} / ${limit}` : count}
                </span>
            </div>
            {wip === "over" && (
                <p className="kanban-wip-note" role="status">
                    <i className="bi bi-exclamation-triangle me-1" aria-hidden="true"></i>{t("Over the WIP limit")}
                </p>
            )}
            <div className="kanban-column-body">
                {empty ? (
                    <div className="text-center text-muted py-4">
                        <i className="bi bi-inbox fs-1 d-block mb-2" aria-hidden="true"></i>
                        <small>{t("No tasks")}</small>
                    </div>
                ) : children}
            </div>
        </div>
    );
}

// ========================================
// WIP limits editor
// ========================================

function WipLimitsEditor({ columns, limits, onSave, onCancel, t }) {
    const [values, setValues] = useState(() => Object.fromEntries(columns.map((c) => [c.key, limits[c.key] ? String(limits[c.key]) : ""])));
    return (
        <form className="kanban-wip-editor" aria-label={t("WIP limits")}
              onSubmit={(e) => {
                  e.preventDefault();
                  onSave(Object.fromEntries(Object.entries(values).filter(([, v]) => v !== "" && Number(v) > 0).map(([k, v]) => [k, Number(v)])));
              }}>
            <p className="text-muted small mb-2">{t("The most tasks you want in each status at once. Leave empty for no limit.")}</p>
            <div className="kanban-wip-grid">
                {columns.map((column) => (
                    <label key={column.key} className="kanban-wip-field">
                        <span>{column.label}</span>
                        <input type="number" min="1" max="999" className="form-control form-control-sm" value={values[column.key]}
                               onChange={(e) => setValues((v) => ({ ...v, [column.key]: e.target.value }))} />
                    </label>
                ))}
            </div>
            <div className="d-flex gap-2 mt-2">
                <button type="submit" className="btn btn-sm btn-outline-primary">{t("Save limits")}</button>
                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={onCancel}>{t("Cancel")}</button>
            </div>
        </form>
    );
}

// ========================================
// KanbanPage
// ========================================

export default function KanbanPage({ shell }) {
    const { t } = useTranslation();
    const { statuses, priorities, transitions, getStatusByName } = useWorkflow();
    const modal = useModal();
    const projectId = shell?.currentProject?.id;
    const [tasks, setTasks] = useState([]);
    const [sprints, setSprints] = useState([]);
    const [versions, setVersions] = useState([]);
    // Null until they are read: saving replaces them all, so the editor needs to know the ones in force.
    const [wipLimits, setWipLimits] = useState(null);
    const [names, setNames] = useState({});
    // Members who do not read the project cannot be given a task: no column to drop on, unless a task already names them.
    const [nonReaders, setNonReaders] = useState(() => new Set());
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState("");
    const [showTaskModal, setShowTaskModal] = useState(false);
    const [selectedTask, setSelectedTask] = useState(null);
    const [view, setView] = useState("board");
    const [boardField, setBoardField] = useState("status");
    const [laneField, setLaneField] = useState("none");
    const [sprintFilter, setSprintFilter] = useState("all");
    const [editingWip, setEditingWip] = useState(false);

    const can = useProjectPermissions(projectId, shell?.currentUser?.id);
    const canWrite = can("TASK_WRITE");
    // The timer records time: it follows the time-entry permission, not the task one.
    const canTime = can("TIME_ENTRY_WRITE");

    const requestedProject = useRef(null);
    const loadTasks = useCallback(async () => {
        requestedProject.current = projectId;
        if (!projectId) {
            setTasks([]);
            setLoading(false);
            return;
        }
        try {
            const [tasksList, sprintList, limits, versionList] = await Promise.all([
                librepm.tasksList(projectId),
                librepm.sprintsList(projectId).catch(orEmpty([])),
                librepm.wipLimitsGet(projectId).catch(orEmpty(null)),
                librepm.versionsList(projectId).catch(orEmpty([])),
            ]);
            // Another project was chosen meanwhile: its tasks and limits are on their way.
            if (requestedProject.current !== projectId) return;
            setTasks(tasksList || []);
            setSprints(Array.isArray(sprintList) ? sprintList : []);
            setVersions(Array.isArray(versionList) ? versionList : []);
            setWipLimits(limits);
        } catch (e) {
            if (requestedProject.current === projectId) toast.error(labelled(t("Error loading"), e.message));
        } finally {
            if (requestedProject.current === projectId) setLoading(false);
        }
    }, [projectId, t]);

    useEffect(() => {
        setLoading(true);
        setSprintFilter("all");
        setEditingWip(false);
        setWipLimits(null);
        loadTasks();
    }, [loadTasks]);

    useEffect(() => {
        if (!projectId) return undefined;
        let alive = true;
        const me = shell?.currentUser;
        librepm.projectMembersList(projectId)
            .then((members) => {
                if (!alive) return;
                const byId = me ? { [me.id]: me.displayName || me.username } : {};
                for (const member of members || []) if (member.user) byId[member.user.id] = member.user.displayName || member.user.username;
                setNames(byId);
                setNonReaders(new Set((members || []).filter((member) => member.user && member.readsProject === false).map((member) => member.user.id)));
            })
            .catch((error) => {
                orEmpty()(error);
                if (alive) setNames(me ? { [me.id]: me.displayName || me.username } : {});
            });
        return () => { alive = false; };
    }, [projectId, shell?.currentUser]);

    useEffect(() => {
        shell?.setTitle?.(t("Kanban"));
        shell?.setHeaderActions?.(
            <div className="d-flex gap-2 align-items-center">
                <select aria-label={t("Project")}
                    className="form-select form-select-sm kanban-header-field"
                    value={projectId || "__SELECT__"}
                    onChange={(e) => {
                        if (e.target.value === "__SELECT__") {
                            shell?.navigate?.("menu");
                        } else {
                            const project = shell?.readableProjects?.find(p => p.id === e.target.value);
                            shell?.setCurrentProject?.(project);
                        }
                    }}
                >
                    <option value="__SELECT__">{t("Select project...")}</option>
                    {shell?.readableProjects?.map((p) => (
                        <option key={p.id} value={p.id}>{p.name}</option>
                    ))}
                </select>
                <input aria-label={t("Search tasks...")}
                    type="text"
                    className="form-control form-control-sm kanban-header-field"
                    placeholder={t("Search tasks...")}
                    value={searchTerm}
                    onChange={(e) => setSearchTerm(e.target.value)}
                />
                {canWrite && (
                    <button
                        className="btn btn-sm btn-primary"
                        onClick={() => { setSelectedTask(null); setShowTaskModal(true); }}
                        disabled={!projectId}
                    >
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>
                        {t("Task")}
                    </button>
                )}
                <button
                    className="btn btn-sm btn-outline-secondary"
                    onClick={loadTasks}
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
    }, [shell, projectId, searchTerm, t, loadTasks, canWrite]);

    const sprintNames = useMemo(() => Object.fromEntries(sprints.map((s) => [s.id, s.name])), [sprints]);
    const openSprints = useMemo(() => sprints.filter((s) => s.status !== "CLOSED"), [sprints]);

    // The values of a field, as columns (or rows): key, label, icon and, for status and priority, their colour.
    const optionsFor = useCallback((field) => {
        switch (field) {
            case "status":
                return [...statuses].sort((a, b) => categoryRank(a) - categoryRank(b)).map(s => ({ key: s.id, label: statusLabel(t, s.name), color: s.color, icon: STATUS_ICONS[s.name] || "bi-circle" }));
            case "priority":
                return priorities.map(p => ({ key: p.id, label: priorityLabel(t, p.name), color: p.color, icon: "bi-flag" }));
            case "assignee":
                return [{ key: UNASSIGNED, label: t("Unassigned"), icon: "bi-person-dash" },
                    ...Object.entries(names)
                        .filter(([id]) => !nonReaders.has(id) || tasks.some((task) => task.assignedToId === id))
                        .map(([id, name]) => ({ key: id, label: name, icon: "bi-person" }))];
            case "sprint":
                return [{ key: BACKLOG, label: t("Backlog"), icon: "bi-inbox" },
                    ...openSprints.map(s => ({ key: s.id, label: s.name, icon: s.status === "ACTIVE" ? "bi-lightning" : "bi-flag" }))];
            case "version": {
                // Archived versions take no tasks: a column only while some task still names one.
                const named = new Set(tasks.map((task) => task.versionId));
                return [{ key: NO_VERSION, label: t("No version"), icon: "bi-dash-circle" },
                    ...versions.filter((v) => v.status !== "ARCHIVED" || named.has(v.id))
                        // An archived version takes no new tasks: its column only shows the ones it still has.
                        .map((v) => ({ key: v.id, label: v.name, closed: v.status === "ARCHIVED",
                            icon: { PLANNED: "bi-box", RELEASED: "bi-box-seam", ARCHIVED: "bi-archive" }[v.status] }))];
            }
            case "type": {
                const enabled = shell?.currentProject?.enabledTaskTypes;
                const present = tasks.map((task) => task.type || "TASK");
                const offered = enabled?.length ? enabled : TASK_TYPES.filter((type) => type !== "SUMMARY_TASK");
                return [...new Set([...offered, ...present])].map((type) => ({ key: type, label: t(type), icon: "bi-tag" }));
            }
            default:
                return [{ key: "all", label: "", icon: "" }];
        }
    }, [statuses, priorities, names, nonReaders, openSprints, versions, tasks, shell?.currentProject?.enabledTaskTypes, t]);

    const columns = useMemo(() => optionsFor(boardField), [optionsFor, boardField]);

    const filteredTasks = useMemo(() => filterBySprint(tasks, sprintFilter, sprints).filter((task) => {
        if (searchTerm && !task.title?.toLowerCase().includes(searchTerm.toLowerCase())) return false;
        return !task.archived;
    }), [tasks, sprintFilter, sprints, searchTerm]);

    // Rows of the board: every value of the row field that has tasks on the board.
    const lanes = useMemo(() => {
        if (laneField === "none") return [{ key: "all", label: null }];
        const used = new Set(filteredTasks.map((task) => columnKey(task, laneField)));
        return optionsFor(laneField).filter((lane) => used.has(lane.key));
    }, [laneField, filteredTasks, optionsFor]);

    // A status change must be one the task's type allows; other fields move freely.
    const targetsFor = useCallback((task) => columns.filter((column) => !column.closed && column.key !== columnKey(task, boardField)
        && (boardField !== "status" || transitionAllowed(transitions, task.type, task.statusId, column.key))), [columns, boardField, transitions]);

    const moveTask = async (task, columnKeyValue, laneKey) => {
        if (!projectId || !task) return;
        const change = {};
        if (columnKeyValue !== undefined && columnKeyValue !== columnKey(task, boardField)) Object.assign(change, fieldChange(boardField, columnKeyValue));
        if (laneKey !== undefined && laneField !== "none" && laneKey !== columnKey(task, laneField)) Object.assign(change, fieldChange(laneField, laneKey));
        if (Object.keys(change).length === 0) return;
        if (change.statusId && !transitionAllowed(transitions, change.type || task.type, task.statusId, change.statusId)) {
            toast.warning(t("This type of task cannot move to that status"));
            return;
        }
        const label = columns.find(c => c.key === columnKeyValue)?.label;
        try {
            const onlyStatus = Object.keys(change).length === 1 && change.statusId;
            const updated = onlyStatus
                ? await librepm.tasksUpdateStatus(projectId, task.id, change.statusId)
                : await librepm.tasksUpdate(projectId, task.id, change);
            setTasks((prev) => prev.map((item) => (item.id === task.id ? { ...item, ...(updated || change) } : item)));
            if (label) toast.success(t("kanban.movedTo", { label }));
            // The figures of the iterations count their tasks: refresh them when a task in one changes.
            if (change.sprintId !== undefined || task.sprintId) librepm.sprintsList(projectId).then(setSprints).catch(orEmpty());
        } catch (e) {
            toast.error(labelled(t("Update error"), e.message));
            loadTasks();
        }
    };

    // One timer per person, shared with the header and the Time page: stopping it always goes through its dialog.
    const timer = shell?.timer;
    const handleTimerToggle = async (task) => {
        if (!timer) return;
        if (timer.session) {
            if (timer.session.taskId !== task.id) toast.info(t("A timer is already running on {{task}}: stop it first.", { task: timer.session.taskTitle }));
            timer.requestStop();
            return;
        }
        try {
            await timer.start(task.id);
            toast.success(labelled(t("Timer started on"), task.title));

            // Starting the timer moves the task to "IN_PROGRESS", when its type allows it.
            const inProgress = getStatusByName("IN_PROGRESS");
            if (canWrite && inProgress && task.statusId !== inProgress.id && transitionAllowed(transitions, task.type, task.statusId, inProgress.id)) {
                const updated = await librepm.tasksUpdateStatus(projectId, task.id, inProgress.id);
                setTasks((prev) => prev.map((item) => (item.id === task.id ? { ...item, ...(updated || { statusId: inProgress.id }) } : item)));
            }
        } catch (e) {
            toast.error(labelled(t("Timer error"), e.message));
        }
    };

    const handleEdit = (task) => { setSelectedTask(task); setShowTaskModal(true); };

    const handleDelete = async (task) => {
        if (!projectId) return;
        const confirmed = await modal.confirm({ title: t("Delete {{name}}?", { name: task.title }), danger: true, confirmLabel: t("Delete") });
        if (!confirmed) return;
        try {
            await librepm.tasksDelete(projectId, task.id);
            setTasks((prev) => prev.filter((item) => item.id !== task.id));
            toast.success(t("Task deleted"));
        } catch (e) {
            toast.error(labelled(t("Deletion error"), e.message));
        }
    };

    const saveWipLimits = async (limits) => {
        try {
            setWipLimits(await librepm.wipLimitsReplace(projectId, limits));
            setEditingWip(false);
            toast.success(t("WIP limits saved"));
        } catch (e) {
            toast.error(labelled(t("Update error"), e.message));
        }
    };

    if (loading) return <div className="d-flex justify-content-center align-items-center py-5"><div className="spinner-border text-primary"></div></div>;
    if (!projectId) return <div className="text-center py-5 text-muted">{t("Select a project")}</div>;

    const renderColumns = (lane) => columns.map((column) => {
        const inColumn = filteredTasks.filter((task) => columnKey(task, boardField) === column.key
            && (lane.key === "all" || columnKey(task, laneField) === lane.key));
        // The limit counts the whole column, across rows.
        const limit = boardField === "status" ? wipLimits?.[column.key] : undefined;
        const count = laneField === "none" ? inColumn.length : filteredTasks.filter((task) => columnKey(task, boardField) === column.key).length;
        return (
            <KanbanColumn key={column.key} column={column} count={count} empty={inColumn.length === 0} limit={limit}
                          readOnly={!canWrite || column.closed} t={t}
                          onDropTask={(taskId) => moveTask(tasks.find((task) => task.id === taskId), column.key, lane.key === "all" ? undefined : lane.key)}>
                {inColumn.map((task) => (
                    <KanbanCard key={task.id} task={task} targets={targetsFor(task)} readOnly={!canWrite} canTime={canTime}
                                sprintName={boardField !== "sprint" ? sprintNames[task.sprintId] : null}
                                onMove={(item, key) => moveTask(item, key)} onEdit={handleEdit} onDelete={handleDelete}
                                onTimerToggle={handleTimerToggle} timerTaskId={timer?.session?.taskId} t={t} />
                ))}
            </KanbanColumn>
        );
    });

    return (
        <div className="kanban-page h-100">
            {!canWrite && <div className="px-3 pt-3"><ReadOnlyNote /></div>}
            <div className="kanban-toolbar" role="toolbar" aria-label={t("Board options")}>
                <div className="jl-mode-switch" role="group" aria-label={t("View")}>
                    <button type="button" className="btn btn-sm" aria-pressed={view === "board"} onClick={() => setView("board")}>
                        <i className="bi bi-kanban" aria-hidden="true"></i>{t("Board")}
                    </button>
                    <button type="button" className="btn btn-sm" aria-pressed={view === "backlog"} onClick={() => setView("backlog")}>
                        <i className="bi bi-list-task" aria-hidden="true"></i>{t("Backlog and iterations")}
                    </button>
                </div>
                {view === "board" && <>
                    <label className="kanban-option">
                        <span>{t("Columns")}</span>
                        <select className="form-select form-select-sm" value={boardField}
                                onChange={(e) => { setBoardField(e.target.value); setEditingWip(false); if (e.target.value === laneField) setLaneField("none"); }}>
                            {BOARD_FIELDS.map((field) => <option key={field} value={field}>{t(FIELD_LABELS[field])}</option>)}
                        </select>
                    </label>
                    <label className="kanban-option">
                        <span>{t("Rows")}</span>
                        <select className="form-select form-select-sm" value={laneField} onChange={(e) => setLaneField(e.target.value)}>
                            {LANE_FIELDS.filter((field) => field !== boardField).map((field) => <option key={field} value={field}>{t(FIELD_LABELS[field])}</option>)}
                        </select>
                    </label>
                    <label className="kanban-option">
                        <span>{t("Iteration")}</span>
                        <select className="form-select form-select-sm" value={sprintFilter} onChange={(e) => setSprintFilter(e.target.value)}>
                            <option value="all">{t("All tasks")}</option>
                            <option value="active" disabled={!sprints.some((s) => s.status === "ACTIVE")}>{t("Active iteration")}</option>
                            <option value={BACKLOG}>{t("Backlog")}</option>
                            {sprints.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
                        </select>
                    </label>
                    {canWrite && boardField === "status" && (
                        <button type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={editingWip} disabled={!wipLimits}
                                onClick={() => setEditingWip((open) => !open)}>
                            <i className="bi bi-speedometer2 me-1" aria-hidden="true"></i>{t("WIP limits")}
                        </button>
                    )}
                </>}
            </div>

            {view === "backlog" ? (
                <BacklogView projectId={projectId} tasks={tasks} sprints={sprints} statuses={statuses} canWrite={canWrite}
                             onChanged={loadTasks} onEdit={handleEdit} />
            ) : <>
                {editingWip && <WipLimitsEditor columns={columns} limits={wipLimits} onSave={saveWipLimits} onCancel={() => setEditingWip(false)} t={t} />}
                {lanes.length === 0 && <p className="text-muted px-3">{t("No tasks")}</p>}
                {lanes.map((lane) => (
                    <section key={lane.key} className="kanban-lane" aria-label={lane.label || undefined}>
                        {lane.label && <h2 className="kanban-lane-title">{lane.label}</h2>}
                        <div className="kanban-board">{renderColumns(lane)}</div>
                    </section>
                ))}
            </>}

            {projectId && (
                <TaskEditorModal
                    projectReference={shell?.currentProject?.reference}
                    show={showTaskModal}
                    onHide={() => setShowTaskModal(false)}
                    task={selectedTask}
                    projectId={projectId}
                    onSaved={loadTasks}
                    onNavigateToNote={(note) => shell.navigate('notes', { noteId: note.id })}
                />
            )}
        </div>
    );
}

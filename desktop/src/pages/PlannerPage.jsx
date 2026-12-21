import { parseISO } from "date-fns";
import { useState, useEffect, useCallback, useRef } from "react";
import { librepm } from "@api/librepm.js";
import { toast } from "react-toastify";
import TaskEditorModal from "../components/TaskEditorModal.jsx";
import WorkItemsView from "../components/workitems/WorkItemsView.jsx";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import ReadOnlyNote from "../components/ReadOnlyNote.jsx";
import { useTranslation } from 'react-i18next';
import { useWorkflow } from "../hooks/useWorkflow.js";
import { useModal } from "../hooks/useModal";
import { textOn } from "../utils/contrast.js";
import { localeTag, labelled } from "../utils/format.js";
import { priorityLabel } from "../utils/status-labels.js";

/**
 * PlannerPage - the current project's tasks as a reorderable list or as a table with filters, grouping, saved views
 * and a detail beside it (WorkItemsView). The mode is remembered per user on this computer.
 *
 * @author Lorenzo DM
 * @since 0.2.0
 */

// ========================================
// PlannerPage Main Component
// ========================================

/** List or table, remembered per user on this computer. */
const modeKey = (userId) => `librepm_planner_mode:${userId}`;
function storedMode(userId) {
    try { return localStorage.getItem(modeKey(userId)) === "table" ? "table" : "list"; } catch { return "list"; }
}

export default function PlannerPage({ shell }) {
    const { t } = useTranslation();
    const userId = shell?.currentUser?.id;
    const [mode, setMode] = useState(() => storedMode(userId));
    const chooseMode = useCallback((next) => {
        setMode(next);
        if (next === "table") setSearchTerm("");
        try { localStorage.setItem(modeKey(userId), next); } catch { /* the choice lasts the session */ }
    }, [userId]);
    const modal = useModal();
    const { getStatusByName } = useWorkflow();
    const [tasks, setTasks] = useState([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState("");

    const [showTaskModal, setShowTaskModal] = useState(false);
    const [selectedTask, setSelectedTask] = useState(null);

    // Drag & Drop
    const dragItem = useRef(null);
    const dragOverItem = useRef(null);

    // Setup shell header
    // A viewer reads the tasks; the actions that change them are not offered (the server refuses them anyway).
    const can = useProjectPermissions(shell?.currentProject?.id, shell?.currentUser?.id);
    const canWrite = can("TASK_WRITE");

    useEffect(() => {
        shell?.setTitle?.(t("Planner"));
        shell?.setHeaderActions?.(
            <div className="d-flex gap-2 align-items-center">
                <div className="jl-mode-switch" role="group" aria-label={t("Display")}>
                    <button type="button" className="btn btn-sm" aria-pressed={mode === "list"} onClick={() => chooseMode("list")}>
                        <i className="bi bi-list-ul" aria-hidden="true"></i> {t("List")}
                    </button>
                    <button type="button" className="btn btn-sm" aria-pressed={mode === "table"} onClick={() => chooseMode("table")}>
                        <i className="bi bi-table" aria-hidden="true"></i> {t("Table")}
                    </button>
                </div>
                <select aria-label={t("Project")}
                    className="form-select form-select-sm"
                    value={shell?.currentProject?.id || "__SELECT__"}
                    onChange={(e) => {
                        if (e.target.value === "__SELECT__") {
                            shell?.navigate?.("menu");
                        } else {
                            const project = shell?.projects?.find(p => p.id === e.target.value);
                            shell?.setCurrentProject?.(project);
                        }
                    }}
                    style={{ width: "12.5rem" }}
                >
                    <option value="__SELECT__">{t("Select project...")}</option>
                    {shell?.projects?.map((p) => (
                        <option key={p.id} value={p.id}>{p.name}</option>
                    ))}
                </select>

                {mode === "list" && (
                    <input aria-label={t("Search...")}
                        type="text"
                        className="form-control form-control-sm"
                        placeholder={t("Search...")}
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        style={{ width: "9.375rem" }}
                    />
                )}

                {canWrite && (
                    <button
                        className="btn btn-sm btn-primary"
                        onClick={() => {
                            setSelectedTask(null); // Null per nuovo task
                            setShowTaskModal(true);
                        }}
                        disabled={!shell?.currentProject}
                    >
                        <i className="bi bi-plus-lg me-1"></i>
                        {t("Task")}
                    </button>
                )}
            </div>
        );

        return () => {
            shell?.setHeaderActions?.(null);
        };
    }, [shell, searchTerm, t, mode, chooseMode, canWrite]);

    // Load tasks
    // A quiet reload (after an edit) keeps the page mounted, so the table keeps its view, selection and scroll.
    const loadTasks = useCallback(async ({ quiet = false } = {}) => {
        if (!shell?.currentProject) {
            setTasks([]);
            setLoading(false);
            return;
        }
        try {
            if (!quiet) setLoading(true);
            const tasksList = await librepm.tasksList(shell.currentProject.id, {
                search: searchTerm || undefined,
            });
            setTasks(tasksList || []);
        } catch (e) {
            toast.error(labelled(t("Error loading tasks"), e.message));
        } finally {
            setLoading(false);
        }
    }, [shell?.currentProject, searchTerm, t]);

    useEffect(() => {
        loadTasks();
    }, [loadTasks]);

    // Open the task requested by navigation (e.g. a notification or the command palette) once it is loaded.
    const navTaskId = shell?.navContext?.taskId;
    const openedNavTask = useRef(null);
    useEffect(() => {
        if (!navTaskId || openedNavTask.current === navTaskId) return;
        const target = tasks.find((task) => task.id === navTaskId);
        if (target) {
            openedNavTask.current = navTaskId;
            setSelectedTask(target);
            setShowTaskModal(true);
        }
    }, [navTaskId, tasks]);

    // Handlers
    const handleDeleteTask = async (taskId) => {
        if (!shell?.currentProject) return;
        const confirmed = await modal.confirm({
            title: t("Delete Task"),
            message: t("Are you sure you want to delete this task? This action is irreversible.")
        });
        if (!confirmed) return;
        try {
            await librepm.tasksDelete(shell.currentProject.id, taskId);
            toast.success(t("Task deleted"));
            setShowTaskModal(false);
            loadTasks({ quiet: true });
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const handleSetStatus = async (taskId, statusName) => {
        if (!shell?.currentProject) return;
        const status = getStatusByName(statusName);
        if (!status) {
            toast.error(labelled(t("Error"), labelled(t("Status not found"), statusName)));
            return;
        }
        try {
            await librepm.tasksUpdateStatus(shell.currentProject.id, taskId, status.id);
            loadTasks({ quiet: true });
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const handleOpenNotes = (task) => {
        shell?.navigate?.("notes", { taskId: task.id, projectId: shell.currentProject.id });
    };

    // Drag & Drop Handlers
    const handleDragStart = (e, index) => {
        dragItem.current = index;
    };

    const handleDragEnter = (e, index) => {
        dragOverItem.current = index;
    };

    // One reorder path for dragging and for the «Move up/down» buttons (WCAG 2.5.7: no drag needed).
    const moveTask = async (from, to) => {
        if (from === to || to < 0 || to >= tasks.length) return;
        const newTasks = [...tasks];
        const [moved] = newTasks.splice(from, 1);
        newTasks.splice(to, 0, moved);
        setTasks(newTasks);
        try {
            await librepm.tasksReorder(shell.currentProject.id, newTasks.map(task => task.id));
            toast.success(t("Order updated"));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
            loadTasks({ quiet: true });
        }
    };

    const handleDragEnd = () => {
        const from = dragItem.current, to = dragOverItem.current;
        dragItem.current = null;
        dragOverItem.current = null;
        if (from !== null && to !== null) moveTask(from, to);
    };

    if (loading) return <div className="text-center py-5"><div className="spinner-border text-primary"></div></div>;
    if (!shell?.currentProject) return <div className="text-center py-5 text-muted">{t("No project selected")}</div>;

    const editor = shell?.currentProject && (
        <TaskEditorModal
            projectReference={shell?.currentProject?.reference}
            show={showTaskModal}
            onHide={() => setShowTaskModal(false)}
            task={selectedTask}
            projectId={shell.currentProject.id}
            onSaved={() => loadTasks({ quiet: true })}
            onNavigateToNote={(note) => shell.navigate('notes', { noteId: note.id })}
        />
    );

    if (mode === "table") {
        return (
            <div className="planner-page h-100 p-3">
                {!canWrite && <ReadOnlyNote />}
                <WorkItemsView tasks={tasks} project={shell.currentProject} user={shell.currentUser} onReload={() => loadTasks({ quiet: true })} readOnly={!canWrite}
                    onEdit={(task) => { setSelectedTask(task); setShowTaskModal(true); }} />
                {editor}
            </div>
        );
    }

    return (
        <div className="planner-page h-100 p-3">
            {!canWrite && <ReadOnlyNote />}
            <div className="list-group shadow-sm">
                {tasks.map((task, index) => {
                    const isOverdue = task.deadline && parseISO(task.deadline) < new Date() && task.statusName !== "DONE";
                    const checklistProgress = task.checklistItems?.length > 0
                        ? `${task.checklistItems.filter(i => i.done).length}/${task.checklistItems.length}`
                        : null;

                    return (
                        <div 
                            key={task.id} 
                            className={`list-group-item list-group-item-action d-flex align-items-center gap-3 ${isOverdue ? "border-danger" : ""}`}
                            draggable={canWrite}
                            onDragStart={(e) => handleDragStart(e, index)}
                            onDragEnter={(e) => handleDragEnter(e, index)}
                            onDragEnd={handleDragEnd}
                            onDragOver={(e) => e.preventDefault()}
                            style={{ cursor: canWrite ? "grab" : undefined }}
                        >
                            {canWrite && (<>
                            <div className="text-muted cursor-grab" title={t("Drag to reorder")}>
                                <i className="bi bi-grip-vertical" aria-hidden="true"></i>
                            </div>
                            <div className="jl-reorder" role="group" aria-label={labelled(t("Order"), task.title)}>
                                <button type="button" className="btn btn-sm jl-reorder-btn" title={t("Move up")} aria-label={labelled(t("Move up"), task.title)}
                                    disabled={index === 0} onClick={() => moveTask(index, index - 1)}>
                                    <i className="bi bi-chevron-up" aria-hidden="true"></i>
                                </button>
                                <button type="button" className="btn btn-sm jl-reorder-btn" title={t("Move down")} aria-label={labelled(t("Move down"), task.title)}
                                    disabled={index === tasks.length - 1} onClick={() => moveTask(index, index + 1)}>
                                    <i className="bi bi-chevron-down" aria-hidden="true"></i>
                                </button>
                            </div>
                            </>)}
                            <div className="form-check">
                                <input aria-label={labelled(t("Done"), task.title)}
                                    className="form-check-input"
                                    type="checkbox"
                                    checked={task.statusName === "DONE"}
                                    disabled={!canWrite}
                                    onChange={() => handleSetStatus(task.id, task.statusName === "DONE" ? "TODO" : "DONE")}
                                />
                            </div>
                            <div className="flex-grow-1" onClick={canWrite ? () => { setSelectedTask(task); setShowTaskModal(true); } : undefined} style={{ cursor: canWrite ? "pointer" : undefined }}>
                                <div className="d-flex align-items-center gap-2">
                                    <span className={`fw-bold ${task.statusName === "DONE" ? "text-decoration-line-through text-muted" : ""}`}>
                                        {task.title}
                                    </span>
                                    {isOverdue && <span className="badge bg-danger text-uppercase">{t("Overdue")}</span>}
                                    <span
                                        className="badge scale-75"
                                        style={{ backgroundColor: task.priorityColor || "#6c757d", color: textOn(task.priorityColor || "#6c757d") }}
                                    >
                                        {priorityLabel(t, task.priorityName) || "—"}
                                    </span>
                                </div>
                                <div className="small text-muted d-flex gap-3 mt-1">
                                    {task.deadline && (
                                        <span><i className="bi bi-calendar3 me-1"></i>{parseISO(task.deadline).toLocaleDateString(localeTag())}</span>
                                    )}
                                    {task.owner && (
                                        <span><i className="bi bi-person me-1"></i>{task.owner}</span>
                                    )}
                                    {task.assignedTo && (
                                        <span><i className="bi bi-person-check me-1"></i>{task.assignedTo.displayName || task.assignedTo.username}</span>
                                    )}
                                    {checklistProgress && (
                                        <span><i className="bi bi-check2-square me-1"></i>{checklistProgress}</span>
                                    )}
                                </div>
                            </div>
                            <button
                                className="btn btn-outline-secondary btn-sm"
                                onClick={(e) => { e.stopPropagation(); handleOpenNotes(task); }}
                                title={t("Open Notes")}
                            >
                                <i className="bi bi-journal-text me-1"></i>
                                {t("Notes")}
                            </button>
                            {canWrite && <div className="dropdown">
                                <button aria-label={t("Actions")} title={t("Actions")} className="btn btn-sm btn-link text-muted" type="button" data-bs-toggle="dropdown" aria-expanded="false">
                                    <i className="bi bi-three-dots-vertical"></i>
                                </button>
                                <ul className="dropdown-menu dropdown-menu-end">
                                    <li><button className="dropdown-item" onClick={() => handleSetStatus(task.id, task.statusName === "DONE" ? "TODO" : "DONE")}>{task.statusName === "DONE" ? t("Reopen") : t("Mark as complete")}</button></li>
                                    <li><hr className="dropdown-divider" /></li>
                                    <li><button className="dropdown-item text-danger" onClick={() => handleDeleteTask(task.id)}>{t("Delete Task")}</button></li>
                                </ul>
                            </div>}
                        </div>
                    );
                })}
                {tasks.length === 0 && (
                    <div className="list-group-item text-center text-muted py-5">
                        {t("No tasks found. Click on '+ Task' to create one.")}
                    </div>
                )}
            </div>

            {editor}
        </div>
    );
}

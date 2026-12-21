import { parseISO } from "date-fns";
import React, { useState, useEffect, useCallback, useRef } from 'react';
import { useTranslation } from 'react-i18next';
import { librepm } from '@api/librepm.js';
import GanttChart from '../components/gantt/GanttChart.jsx';
import TaskEditorModal from '../components/TaskEditorModal.jsx';
import ReadOnlyNote from '../components/ReadOnlyNote.jsx';
import { useProjectPermissions } from '../hooks/useProjectPermissions.js';
import { baselineDates, draggedDates } from '../utils/gantt-dates.js';
import { canvasBlob, downloadBlob, exportFileName, pdfWithImage, svgToCanvas } from '../utils/chart-export.js';
import { displayProgress } from "../utils/time-tracking.js";
import { labelled } from "../utils/format.js";

/**
 * GanttPage - Advanced planning view using a Gantt chart (PRD-10).
 *
 * Layout strategy: the page renders as a normal block flow inside .jl-page
 * (which provides vertical scroll). The GanttChart handles only horizontal
 * scroll for the timeline. No nested scroll containers.
 */
export default function GanttPage({ shell }) {
    const { t } = useTranslation();
    const [tasks, setTasks] = useState([]);
    const [loading, setLoading] = useState(true);
    const [showTaskModal, setShowTaskModal] = useState(false);
    const [selectedTask, setSelectedTask] = useState(null);
    const [viewMode, setViewMode] = useState('Week');
    const [error, setError] = useState('');
    const requestSequence = useRef(0);
    const editSequence = useRef(0);
    const projectId = shell?.currentProject?.id;
    const activeProject = useRef(projectId);
    activeProject.current = projectId;
    const can = useProjectPermissions(projectId, shell?.currentUser?.id);
    const canWrite = can("TASK_WRITE");
    const [baselines, setBaselines] = useState([]);
    const [baselineId, setBaselineId] = useState('');
    const [baseline, setBaseline] = useState(null);
    const [exporting, setExporting] = useState(false);
    const chartArea = useRef(null);

    // A quiet reload (after a bar was moved) keeps the chart and any message on screen.
    const loadGanttData = useCallback(async (options) => {
        if (!shell?.currentProject) return;
        const quiet = options?.quiet === true;
        const sequence = ++requestSequence.current;
        const requestedProject = projectId;
        if (!quiet) {
            setLoading(true);
            setError('');
        }
        try {
            let ganttData = [];
            try {
                ganttData = await librepm.tasksGantt(shell.currentProject.id);
            } catch (e) {
                console.warn("Gantt endpoint failed, trying fallback list", e);
            }

            if (!ganttData || ganttData.length === 0) {
                const tasksList = await librepm.tasksList(shell.currentProject.id);
                ganttData = tasksList;
            }

            const processedData = ganttData.map(task => {
                let start = task.plannedStart ? new Date(task.plannedStart) : null;
                let end = task.plannedFinish ? new Date(task.plannedFinish) : null;

                const createdAt = task.createdAt ? new Date(task.createdAt) : new Date();
                const deadline = task.deadline ? parseISO(task.deadline) : null;
                const effortMinutes = task.estimatedEffort ? parseInt(task.estimatedEffort) : 0;

                // --- START DATE INFERENCE ---
                if (!start) {
                    if (deadline && effortMinutes > 0) {
                        start = new Date(deadline);
                        const days = Math.ceil(effortMinutes / 480);
                        start.setDate(start.getDate() - days);
                    } else if (deadline) {
                        start = new Date(deadline);
                        start.setDate(start.getDate() - 1);
                    } else {
                        start = createdAt;
                    }
                }

                // --- END DATE INFERENCE ---
                if (!end) {
                    if (task.type === 'MILESTONE') {
                        end = new Date(start);
                    } else if (deadline) {
                        end = deadline;
                    } else if (effortMinutes > 0) {
                        end = new Date(start);
                        const days = Math.ceil(effortMinutes / 480);
                        end.setDate(end.getDate() + Math.max(1, days));
                    } else {
                        end = new Date(start);
                        end.setDate(end.getDate() + 1);
                    }
                }

                // Validation: End cannot be before Start
                if (end < start) {
                    end = new Date(start);
                    if (task.type !== 'MILESTONE') {
                        end.setHours(end.getHours() + 1);
                    }
                }

                if (isNaN(start.getTime())) start = new Date();
                if (isNaN(end.getTime())) {
                    end = new Date(start);
                    end.setDate(end.getDate() + 1);
                }

                return {
                    ...task,
                    // Dates stored on the server, without the ones inferred for display.
                    savedStart: task.plannedStart ?? null,
                    savedFinish: task.plannedFinish ?? null,
                    // Pass Date objects — GanttChart's formatDateStr will preserve time info
                    start: start,
                    end: end,
                    plannedStart: start,
                    plannedFinish: end,
                    type: task.type || 'TASK',
                    progress: displayProgress(task),
                    name: task.title
                };
            });

            if (sequence === requestSequence.current && activeProject.current === requestedProject) setTasks(processedData);
        } catch (e) {
            console.error("Error loading Gantt data:", e);
            if (sequence === requestSequence.current && activeProject.current === requestedProject) setError(e.message || t("Error loading Gantt data"));
        } finally {
            if (sequence === requestSequence.current && activeProject.current === requestedProject) setLoading(false);
        }
    }, [shell?.currentProject, projectId, t]);

    // Force re-render when switching projects
    useEffect(() => {
        editSequence.current++;
        setBaselineId('');
        setBaseline(null);
        setBaselines([]);
        if (projectId) librepm.baselinesList(projectId).then((list) => {
            if (activeProject.current === projectId) setBaselines(Array.isArray(list) ? list : []);
        }).catch(() => {});
        setShowTaskModal(false);
        setSelectedTask(null);
        setTasks([]);
        setLoading(true);
        if (projectId) {
            loadGanttData();
        } else {
            setLoading(false);
        }
    }, [projectId, loadGanttData]);

    useEffect(() => {
        shell?.setTitle?.(t("Gantt Chart"));
        shell?.setHeaderActions?.(
            <div className="d-flex gap-2 align-items-center">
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
                {canWrite && (
                    <button
                        className="btn btn-sm btn-primary"
                        onClick={() => { editSequence.current++; setSelectedTask(null); setShowTaskModal(true); }}
                        disabled={!shell?.currentProject}
                    >
                        <i className="bi bi-plus-lg me-1"></i>
                        {t("Task")}
                    </button>
                )}
                <button
                    className="btn btn-sm btn-outline-secondary"
                    onClick={loadGanttData}
                    title={t("Refresh")}
                >
                    <i className="bi bi-arrow-clockwise"></i>
                </button>
            </div>
        );

        return () => {
            shell?.setHeaderActions?.(null);
        };
    }, [shell, t, loadGanttData, canWrite]);

    const loadNonWorkingDays = useCallback((from, to) => librepm.tasksGanttNonWorkingDays(projectId, from, to), [projectId]);

    // A bar moved or stretched on the chart: its new days are saved, then the chart is read again, because the
    // server moves the tasks that follow it. A refused change puts the bar back.
    const handleDatesChange = useCallback(async (task, start, end) => {
        if (!task || activeProject.current !== projectId) return;
        try {
            setError('');
            await librepm.tasksUpdate(projectId, task.id, draggedDates({ plannedStart: task.savedStart, plannedFinish: task.savedFinish }, start, end));
        } catch (e) {
            if (activeProject.current === projectId) setError(labelled(t("The new dates were not saved"), e.message));
        }
        if (activeProject.current === projectId) loadGanttData({ quiet: true });
    }, [projectId, loadGanttData, t]);

    // Dragging the progress handle of a bar sets the task's progress.
    const handleProgressChange = useCallback(async (task, progress) => {
        if (!task || activeProject.current !== projectId) return;
        try {
            setError('');
            await librepm.tasksUpdate(projectId, task.id, { progress: Math.round(progress) });
        } catch (e) {
            if (activeProject.current === projectId) setError(labelled(t("The progress was not saved"), e.message));
        }
        if (activeProject.current === projectId) loadGanttData({ quiet: true });
    }, [projectId, loadGanttData, t]);

    const chooseBaseline = async (id) => {
        setBaselineId(id);
        if (!id) { setBaseline(null); return; }
        try {
            const chosen = await librepm.baselinesGet(projectId, id);
            if (activeProject.current === projectId) setBaseline(baselineDates(chosen));
        } catch (e) {
            setBaseline(null);
            setError(labelled(t("Error loading baseline"), e.message));
        }
    };

    const exportChart = async (format) => {
        const svg = chartArea.current?.querySelector('svg.gantt');
        if (!svg) return;
        setExporting(true);
        try {
            const background = getComputedStyle(chartArea.current.querySelector('.gantt-outer') || chartArea.current).backgroundColor || '#ffffff';
            const canvas = await svgToCanvas(svg, background);
            const name = shell.currentProject.name;
            if (format === 'png') {
                downloadBlob(await canvasBlob(canvas, 'image/png'), exportFileName(name, 'gantt', 'png'));
            } else {
                const jpeg = new Uint8Array(await (await canvasBlob(canvas, 'image/jpeg', 0.92)).arrayBuffer());
                downloadBlob(new Blob([pdfWithImage(jpeg, canvas.width, canvas.height)], { type: 'application/pdf' }), exportFileName(name, 'gantt', 'pdf'));
            }
        } catch (e) {
            setError(labelled(t("The chart could not be exported"), e.message));
        } finally {
            setExporting(false);
        }
    };

    const handleTaskClick = async (task) => {
        const sequence = ++editSequence.current;
        const requestedProject = projectId;
        try {
            setError('');
            // Chart responses omit editable fields and contain inferred display dates.
            const fullTask = await librepm.tasksGet(requestedProject, task.id);
            if (sequence !== editSequence.current || activeProject.current !== requestedProject) return;
            setSelectedTask(fullTask);
            setShowTaskModal(true);
        } catch (e) {
            if (sequence === editSequence.current && activeProject.current === requestedProject) {
                setError(labelled(t("Error loading tasks"), e.message));
            }
        }
    };

    if (loading) {
        return <div className="text-center py-5"><div className="spinner-border text-primary"></div></div>;
    }

    if (!shell?.currentProject) {
        return <div className="text-center py-5 text-muted">{t("Select a project to view the Gantt chart")}</div>;
    }

    return (
        <div className="gantt-page p-3">
            {error && <div className="alert alert-danger" role="alert">{error}<button className="btn btn-sm btn-outline-danger ms-3" onClick={loadGanttData}>{t("Retry")}</button></div>}
            {!canWrite && <ReadOnlyNote />}
            {/* Toolbar row */}
            <div className="gantt-toolbar">
                <div className="gantt-toolbar-title">
                    <h5 className="mb-0 fw-bold">
                        {shell.currentProject.name}{' '}
                        <span className="text-muted fw-light">| {t("Timeline")}</span>
                    </h5>

                    {tasks.length > 0 && (
                        <ul className="gantt-legend" aria-label={t("Legend")}>
                            <li><span className="gantt-swatch is-critical" aria-hidden="true"></span>{t("Critical")}</li>
                            <li><span className="gantt-swatch is-milestone" aria-hidden="true"></span>{t("Milestone")}</li>
                            <li><span className="gantt-swatch is-task" aria-hidden="true"></span>{t("Task")}</li>
                            {viewMode !== 'Month' && <li><span className="gantt-swatch is-off" aria-hidden="true"></span>{t("Non-working day")}</li>}
                            {baseline && <li><span className="gantt-swatch is-baseline" aria-hidden="true"></span>{t("Baseline")}</li>}
                        </ul>
                    )}
                </div>

                <div className="gantt-toolbar-actions">
                    <select
                        className="form-select form-select-sm gantt-baseline-select"
                        aria-label={t("Compare with baseline")}
                        value={baselineId}
                        onChange={(e) => chooseBaseline(e.target.value)}
                        disabled={baselines.length === 0}
                    >
                        <option value="">{baselines.length ? t("No baseline") : t("No baselines yet")}</option>
                        {baselines.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
                    </select>

                    {/* View mode selector */}
                    <div className="btn-group btn-group-sm" role="group" aria-label={t("View")}>
                        {['Day', 'Week', 'Month'].map(mode => (
                            <button
                                key={mode}
                                type="button"
                                data-view-mode={mode}
                                className={`btn ${viewMode === mode ? 'btn-primary' : 'btn-outline-secondary'}`}
                                aria-pressed={viewMode === mode}
                                onClick={() => setViewMode(mode)}
                            >
                                {t(mode)}
                            </button>
                        ))}
                    </div>

                    <div className="btn-group btn-group-sm" role="group" aria-label={t("Export")}>
                        <button type="button" className="btn btn-outline-secondary" onClick={() => exportChart('png')}
                            disabled={exporting || tasks.length === 0} aria-label={t("Export as PNG")} title={t("Export as PNG")}>
                            <i className="bi bi-image me-1" aria-hidden="true"></i>PNG
                        </button>
                        <button type="button" className="btn btn-outline-secondary" onClick={() => exportChart('pdf')}
                            disabled={exporting || tasks.length === 0} aria-label={t("Export as PDF")} title={t("Export as PDF")}>
                            <i className="bi bi-file-earmark-pdf me-1" aria-hidden="true"></i>PDF
                        </button>
                    </div>

                    <button
                        type="button"
                        className="btn btn-outline-secondary btn-sm"
                        onClick={loadGanttData}
                        title={t("Refresh")}
                        aria-label={t("Refresh")}
                    >
                        <i className="bi bi-arrow-clockwise" aria-hidden="true"></i>
                    </button>

                    {canWrite && (
                        <button
                            type="button"
                            className="btn btn-primary btn-sm d-flex align-items-center gap-2 px-3"
                            onClick={() => { editSequence.current++; setSelectedTask(null); setShowTaskModal(true); }}
                        >
                            <i className="bi bi-plus-lg" aria-hidden="true"></i> {t("Add Task")}
                        </button>
                    )}
                </div>
            </div>

            {/* Gantt chart — renders at natural SVG height, no wrapper constraints */}
            {tasks.length > 0 ? (
                <div ref={chartArea}>
                    <GanttChart
                        tasks={tasks}
                        viewMode={viewMode}
                        onTaskClick={handleTaskClick}
                        editable={canWrite}
                        onDatesChange={handleDatesChange}
                        onProgressChange={handleProgressChange}
                        loadNonWorkingDays={loadNonWorkingDays}
                        baseline={baseline}
                    />
                </div>
            ) : (
                <div className="text-center py-5 text-muted">
                    <i className="bi bi-calendar-range fs-1 d-block mb-3 opacity-50"></i>
                    <p className="mb-0">{t("No tasks available for Gantt chart.")}</p>
                    <small>{t("Add tasks with start and end dates.")}</small>
                </div>
            )}

            {shell?.currentProject && (
                <TaskEditorModal
                    projectReference={shell?.currentProject?.reference}
                    show={showTaskModal}
                    // Links added or removed in the detail move other tasks: the chart is read again on closing.
                    onHide={() => { setShowTaskModal(false); loadGanttData({ quiet: true }); }}
                    task={selectedTask}
                    projectId={shell.currentProject.id}
                    onSaved={loadGanttData}
                    onNavigateToNote={(note) => shell.navigate("notes", { noteId: note.id })}
                />
            )}
        </div>
    );
}

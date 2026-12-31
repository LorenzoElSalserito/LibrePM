import { useState, useEffect, useMemo } from "react";
import { toast } from "react-toastify";
import ProjectNotesWidget from "./ProjectNotesWidget.jsx";
import PortalModal from "./PortalModal.jsx";
import ProjectTeamModal from "./ProjectTeamModal.jsx";
import ProjectPluginsSection from "./ProjectPluginsSection.jsx";
import PluginListsPanel from "./PluginListsPanel.jsx";
import ProjectSuiteLinks from "./ProjectSuiteLinks.jsx";
import { librepm } from "@api/librepm.js";
import { useTranslation } from 'react-i18next';
import { useModal } from "../hooks/useModal.js";
import { LIFECYCLE_STAGES, PROJECT_STATUSES, descendantIds } from "../utils/project-states.js";
import { TASK_TYPES } from "../utils/board.js";
import { labelled } from "../utils/format.js";
import { orEmpty } from "../utils/load-failed.js";

// Types a project can switch off; plain tasks and summary tasks are always offered.
const OPTIONAL_TYPES = TASK_TYPES.filter((type) => type !== "TASK" && type !== "SUMMARY_TASK");

export default function ProjectDetailModal({ project, projects = [], onClose, onUpdate, onDelete, onArchive, onNavigateToPlanner, onNavigateToNotes }) {
    const { t } = useTranslation();
    const [activeTab, setActiveTab] = useState("info");
    const [pluginChoices, setPluginChoices] = useState(null);
    useEffect(() => {
        let live = true;
        librepm.projectPlugins(project.id).then((choices) => { if (live) setPluginChoices(choices); }).catch(orEmpty());
        return () => { live = false; };
    }, [project.id]);
    const listPlugins = (pluginChoices?.plugins ?? []).filter((entry) => entry.enabled && entry.plugin.views.length > 0).map((entry) => entry.plugin);
    const [editValues, setEditValues] = useState({ ...project });
    const [showTeamModal, setShowTeamModal] = useState(false);
    const modal = useModal();

    useEffect(() => {
        setEditValues({ ...project });
    }, [project]);

    // A project cannot move under itself or one of its own subprojects, nor under one the person cannot open.
    const parentOptions = useMemo(() => {
        const excluded = descendantIds(projects, project.id);
        return projects.filter(p => !excluded.has(p.id) && (p.id === project.parentProjectId || (!p.archived && p.readable !== false)));
    }, [projects, project.id, project.parentProjectId]);

    const handleSave = async () => {
        try {
            // An empty string clears status or stage; the API ignores null. The parent is sent only when it
            // changes: a move needs rights on the new parent, an ordinary save must not.
            const parent = editValues.parentProjectId || "";
            await onUpdate(project.id, {
                ...editValues,
                parentProjectId: parent === (project.parentProjectId || "") ? null : parent,
                status: editValues.status || "",
                lifecycleStage: editValues.lifecycleStage || "",
            });
            toast.success(t("Project updated"));
        } catch (e) {
            toast.error(labelled(t("Update error"), e.message));
        }
    };

    const handleDelete = async () => {
        const confirmed = await modal.confirm({
            title: t("Delete project?"), name: project.name,
            message: t("The project and its tasks are deleted. Its subprojects stay and move to the top level."),
            confirmLabel: t("Delete project"),
            danger: true,
        });
        if (confirmed) {
            onDelete(project.id);
        }
    };

    return (
        <>
            <PortalModal labelledBy="project-detail-title"
                className="modal-lg modal-dialog-scrollable"
                onClick={onClose}
                style={{ maxWidth: "50rem" }}
            >
                {/* NOTA: PortalModal fornisce già modal-dialog e modal-content,
                    le classi modal-lg e modal-dialog-scrollable vengono passate via className */}
                <div style={{ height: "80vh", display: "flex", flexDirection: "column" }}>
                    <div className="modal-header">
                        <h5 id="project-detail-title" className="modal-title">{labelled(t("Project Detail"), project.name)}</h5>
                        <button type="button" className="btn-close" aria-label={t("Close")} onClick={onClose}></button>
                    </div>
                    <div className="modal-body p-0 d-flex flex-column flex-grow-1" style={{ overflow: "hidden" }}>
                        <ul className="nav nav-tabs px-3 pt-3 bg-light">
                            <li className="nav-item">
                                <button className={`nav-link ${activeTab === "info" ? "active" : ""}`} onClick={() => setActiveTab("info")}>{t("Info")}</button>
                            </li>
                            <li className="nav-item">
                                <button className={`nav-link ${activeTab === "notes" ? "active" : ""}`} onClick={() => setActiveTab("notes")}>{t("Notes")}</button>
                            </li>
                            <li className="nav-item">
                                <button className={`nav-link ${activeTab === "team" ? "active" : ""}`} onClick={() => setActiveTab("team")}>{t("Team")}</button>
                            </li>
                            <li className="nav-item">
                                <button className={`nav-link ${activeTab === "modules" ? "active" : ""}`} onClick={() => setActiveTab("modules")}>{t("Modules")}</button>
                            </li>
                            {listPlugins.length > 0 && (
                                <li className="nav-item">
                                    <button className={`nav-link ${activeTab === "lists" ? "active" : ""}`} onClick={() => setActiveTab("lists")}>{t("Lists")}</button>
                                </li>
                            )}
                        </ul>

                        <div className="flex-grow-1 p-3 overflow-auto">
                            {activeTab === "info" && (
                                <div className="d-flex flex-column gap-3">
                                    <div>
                                        <label className="form-label fw-bold" htmlFor="project-detail-name">{t("Project Name")}</label>
                                        <input
                                            id="project-detail-name"
                                            type="text"
                                            className="form-control"
                                            maxLength={200}
                                            value={editValues.name}
                                            onChange={(e) => setEditValues({ ...editValues, name: e.target.value })}
                                        />
                                    </div>
                                    <div>
                                        <label className="form-label fw-bold" htmlFor="project-detail-description">{t("Description")}</label>
                                        <textarea
                                            id="project-detail-description"
                                            className="form-control"
                                            rows="4"
                                            value={editValues.description || ""}
                                            onChange={(e) => setEditValues({ ...editValues, description: e.target.value })}
                                        ></textarea>
                                    </div>
                                    <div className="row g-3">
                                        <div className="col-sm-4">
                                            <label className="form-label fw-bold" htmlFor="project-detail-parent">{t("Parent project")}</label>
                                            <select id="project-detail-parent" className="form-select"
                                                value={editValues.parentProjectId || ""}
                                                onChange={(e) => setEditValues({ ...editValues, parentProjectId: e.target.value })}>
                                                <option value="">{t("None (top level)")}</option>
                                                {project.parentProjectId && !parentOptions.some(p => p.id === project.parentProjectId) && (
                                                    <option value={project.parentProjectId}>{t("Current parent (not shared with you)")}</option>
                                                )}
                                                {parentOptions.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}
                                            </select>
                                        </div>
                                        <div className="col-sm-4">
                                            <label className="form-label fw-bold" htmlFor="project-detail-status">{t("Status")}</label>
                                            <select id="project-detail-status" className="form-select"
                                                value={editValues.status || ""}
                                                onChange={(e) => setEditValues({ ...editValues, status: e.target.value })}>
                                                <option value="">{t("Not set")}</option>
                                                {Object.entries(PROJECT_STATUSES).map(([key, s]) => <option key={key} value={key}>{t(s.label)}</option>)}
                                            </select>
                                        </div>
                                        <div className="col-sm-4">
                                            <label className="form-label fw-bold" htmlFor="project-detail-stage">{t("Lifecycle stage")}</label>
                                            <select id="project-detail-stage" className="form-select"
                                                value={editValues.lifecycleStage || ""}
                                                onChange={(e) => setEditValues({ ...editValues, lifecycleStage: e.target.value })}>
                                                <option value="">{t("Not set")}</option>
                                                {Object.entries(LIFECYCLE_STAGES).map(([key, s]) => <option key={key} value={key}>{t(s.label)}</option>)}
                                            </select>
                                        </div>
                                    </div>
                                    <div className="d-flex gap-2 mt-3">
                                        <button className="btn btn-primary" onClick={handleSave}>{t("Save Changes")}</button>
                                    </div>
                                    <ProjectSuiteLinks projectId={project.id} />
                                </div>
                            )}

                            {activeTab === "notes" && (
                                <ProjectNotesWidget
                                    projectId={project.id}
                                    onNavigateToNotes={onNavigateToNotes}
                                />
                            )}

                            {activeTab === "team" && (
                                <div className="text-center py-5 text-muted">
                                    <i className="bi bi-people fs-1 d-block mb-2" aria-hidden="true"></i>
                                    <p>{t("Manage team members for this project.")}</p>
                                    <button className="btn btn-outline-primary btn-sm" onClick={() => setShowTeamModal(true)}>
                                        {t("Open Team Management")}
                                    </button>
                                </div>
                            )}

                            {activeTab === "lists" && listPlugins.length > 0 && <PluginListsPanel projectId={project.id} plugins={listPlugins} />}
                            {activeTab === "modules" && (
                                <div className="d-flex flex-column gap-3">
                                    <p className="text-muted small mb-0">{t("Enable or disable feature modules for this project.")}</p>

                                    <div className="form-check form-switch">
                                        <input
                                            className="form-check-input"
                                            type="checkbox"
                                            id="mod-time-tracking"
                                            checked={editValues.timeTrackingEnabled ?? true}
                                            onChange={(e) => setEditValues({ ...editValues, timeTrackingEnabled: e.target.checked })}
                                        />
                                        <label className="form-check-label" htmlFor="mod-time-tracking">
                                            <i className="bi bi-stopwatch me-2" aria-hidden="true"></i>{t("Time Tracking")}
                                        </label>
                                        <div className="form-text">{t("Track time spent on tasks with timer and manual entries.")}</div>
                                    </div>

                                    <div className="form-check form-switch">
                                        <input
                                            className="form-check-input"
                                            type="checkbox"
                                            id="mod-planning"
                                            checked={editValues.planningEnabled ?? false}
                                            onChange={(e) => setEditValues({ ...editValues, planningEnabled: e.target.checked })}
                                        />
                                        <label className="form-check-label" htmlFor="mod-planning">
                                            <i className="bi bi-calendar3 me-2" aria-hidden="true"></i>{t("Planning")}
                                        </label>
                                        <div className="form-text">{t("Enable Gantt charts, baselines, and scheduling features.")}</div>
                                    </div>

                                    <div className="form-check form-switch">
                                        <input
                                            className="form-check-input"
                                            type="checkbox"
                                            id="mod-finance"
                                            checked={editValues.financeEnabled ?? false}
                                            onChange={(e) => setEditValues({ ...editValues, financeEnabled: e.target.checked })}
                                        />
                                        <label className="form-check-label" htmlFor="mod-finance">
                                            <i className="bi bi-cash-stack me-2" aria-hidden="true"></i>{t("Finance")}
                                        </label>
                                        <div className="form-text">{t("Budget tracking, cost management, and financial reports.")}</div>
                                    </div>

                                    <div className="form-check form-switch">
                                        <input
                                            className="form-check-input"
                                            type="checkbox"
                                            id="mod-grants"
                                            checked={editValues.grantsEnabled ?? false}
                                            onChange={(e) => setEditValues({ ...editValues, grantsEnabled: e.target.checked })}
                                        />
                                        <label className="form-check-label" htmlFor="mod-grants">
                                            <i className="bi bi-bank me-2" aria-hidden="true"></i>{t("Grants & Stakeholders")}
                                        </label>
                                        <div className="form-text">{t("Manage grants, sponsors, and stakeholder communications.")}</div>
                                    </div>

                                    <fieldset className="project-task-types" data-testid="project-task-types">
                                        <legend className="form-label fw-bold small">{t("Task types offered")}</legend>
                                        <p className="form-text mt-0">{t("Tasks and summary tasks are always available. Existing tasks keep their type.")}</p>
                                        <div className="project-task-types-grid">
                                            {OPTIONAL_TYPES.map((type) => {
                                                const enabled = editValues.enabledTaskTypes || [];
                                                const checked = enabled.length === 0 || enabled.includes(type);
                                                const toggle = () => {
                                                    const base = enabled.length === 0 ? OPTIONAL_TYPES : enabled.filter((item) => OPTIONAL_TYPES.includes(item));
                                                    const next = checked ? base.filter((item) => item !== type) : [...base, type];
                                                    setEditValues({ ...editValues, enabledTaskTypes: next.length === OPTIONAL_TYPES.length ? [] : ["TASK", ...next] });
                                                };
                                                return (
                                                    <div key={type} className="form-check">
                                                        <input className="form-check-input" type="checkbox" id={`type-${type}`} checked={checked} onChange={toggle} />
                                                        <label className="form-check-label" htmlFor={`type-${type}`}>{t(type)}</label>
                                                    </div>
                                                );
                                            })}
                                        </div>
                                    </fieldset>

                                    <div className="d-flex gap-2 mt-3">
                                        <button className="btn btn-primary" onClick={handleSave}>{t("Save Changes")}</button>
                                    </div>

                                    <div className="border-top pt-3">
                                        <ProjectPluginsSection projectId={project.id} onChange={setPluginChoices} />
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>
                    <div className="modal-footer bg-light justify-content-between">
                        <div>
                            <button
                                className="btn btn-outline-danger me-2"
                                onClick={handleDelete}
                            >
                                <i className="bi bi-trash me-1" aria-hidden="true"></i> {t("Delete")}
                            </button>
                            <button
                                className="btn btn-outline-secondary"
                                onClick={() => onArchive(project)}
                            >
                                <i className={`bi ${project.archived ? 'bi-arrow-counterclockwise' : 'bi-archive'} me-1`} aria-hidden="true"></i>
                                {project.archived ? t("Reopen") : t("Archive")}
                            </button>
                        </div>
                        <button className="btn btn-outline-primary" onClick={() => onNavigateToPlanner(project)}>
                            {t("Go to Planner")} <i className="bi bi-arrow-right ms-1" aria-hidden="true"></i>
                        </button>
                    </div>
                </div>
            </PortalModal>

            {showTeamModal && (
                <ProjectTeamModal
                    project={project}
                    onClose={() => setShowTeamModal(false)}
                />
            )}
        </>
    );
}

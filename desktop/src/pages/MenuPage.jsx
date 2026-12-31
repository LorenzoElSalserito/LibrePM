import { useState, useEffect, useCallback, useMemo } from "react";
import { librepm } from "@api/librepm.js";
import { toast } from "react-toastify";
import ProjectDetailModal from "../components/ProjectDetailModal.jsx";
import PortalModal from "../components/PortalModal.jsx";
import ActionMenu from "../components/ActionMenu.jsx";
import { useTranslation } from 'react-i18next';
import { useModal } from "../hooks/useModal.js";
import { LIFECYCLE_STAGES, PROJECT_STATUSES, projectTree } from "../utils/project-states.js";
import { labelled } from "../utils/format.js";
import { orEmpty } from "../utils/load-failed.js";

/**
 * Projects page: active or archived projects with subprojects after their parent, health, status and
 * lifecycle stage; creation (optionally under a parent), archive/restore, delete and the detail dialog.
 */
export default function MenuPage({ shell }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [projects, setProjects] = useState([]);
    const [loading, setLoading] = useState(true);
    const [showNewProjectModal, setShowNewProjectModal] = useState(false);
    const [newProjectName, setNewProjectName] = useState("");
    const [newProjectDesc, setNewProjectDesc] = useState("");
    const [newProjectParent, setNewProjectParent] = useState("");
    const [allProjects, setAllProjects] = useState([]);
    const [showArchived, setShowArchived] = useState(false);
    const [selectedProject, setSelectedProject] = useState(null);

    // Setup shell
    useEffect(() => {
        shell?.setTitle?.(t("Projects"));
        shell?.setHeaderActions?.(
            <div className="d-flex gap-2 align-items-center">
                <div className="form-check form-switch mb-0 me-2">
                    <input
                        className="form-check-input"
                        type="checkbox"
                        id="showArchived"
                        checked={showArchived}
                        onChange={(e) => setShowArchived(e.target.checked)}
                    />
                    <label className="form-check-label small" htmlFor="showArchived">{t("Show archived")}</label>
                </div>
                <button
                    className="btn btn-sm btn-primary"
                    onClick={() => openNewProject()}
                >
                    <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>
                    {t("New Project")}
                </button>
            </div>
        );
        shell?.setRightPanel?.(null);

        return () => {
            shell?.setHeaderActions?.(null);
        };
    }, [shell, showArchived, t]);

    // Handle Nav Actions (e.g. from Command Palette)
    useEffect(() => {
        if (shell?.navAction === "openNewProjectModal") {
            setShowNewProjectModal(true);
            shell.clearNavAction();
        }
    }, [shell?.navAction, shell]);

    const loadData = useCallback(async () => {
        try {
            setLoading(true);

            // All projects, so subprojects can name a parent that the current filter hides, and also those the person
            // belongs to with a role that does not open them: their card says so.
            const all = await librepm.projectsList({ unreadable: true });
            setAllProjects(all);
            const list = all.filter(p => Boolean(p.archived) === showArchived);

            // Add the task statistics of each project
            const enriched = await Promise.all(list.map(async (p) => {
                if (p.readable === false) return p;
                try {
                    const tasks = await librepm.tasksList(p.id);
                    const total = tasks.length;
                    const done = tasks.filter(t => t.statusName === "DONE").length;
                    const overdue = tasks.filter(t => {
                        if (!t.deadline || (t.statusName === 'DONE' || t.statusName === 'CANCELLED')) return false;
                        return new Date(t.deadline) < new Date();
                    }).length;

                    let health = "OK";
                    if (overdue > 3) health = "CRITICAL";
                    else if (overdue > 0) health = "WARNING";

                    return { ...p, stats: { total, done, overdue }, health };
                } catch (e) {
                    orEmpty()(e);
                    return { ...p, stats: { total: 0, done: 0, overdue: 0 }, health: "OK" };
                }
            }));

            setProjects(enriched);

        } catch (e) {
            toast.error(t("Error loading"));
        } finally {
            setLoading(false);
        }
    }, [showArchived, t]);

    useEffect(() => {
        loadData();
    }, [loadData]);

    const projectNames = useMemo(() => new Map(allProjects.map(p => [p.id, p.name])), [allProjects]);
    const parentOptions = useMemo(() => allProjects.filter(p => p.readable !== false && !p.archived), [allProjects]);
    const tree = useMemo(() => projectTree(projects), [projects]);

    const openNewProject = (parentId = "") => {
        setNewProjectParent(parentId);
        setShowNewProjectModal(true);
    };

    const closeNewProject = () => {
        setShowNewProjectModal(false);
        setNewProjectParent("");
    };

    const handleCreateProject = async (event) => {
        event?.preventDefault();
        if (!newProjectName.trim()) return;
        try {
            await shell?.createProject?.(newProjectName, newProjectDesc,
                newProjectParent ? { parentProjectId: newProjectParent } : {});
            setNewProjectName("");
            setNewProjectDesc("");
            closeNewProject();
            toast.success(t("Success"));
            loadData();
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const handleDeleteProject = async (projectId) => {
        try {
            await shell?.deleteProject?.(projectId);
            toast.success(t("Deleted successfully"));
            setSelectedProject(null); // Close modal if open
            loadData();
        } catch (e) {
            toast.error(labelled(t("Deletion error"), e.message));
        }
    };

    const handleUpdateProject = async (projectId, data) => {
        // Keep the server's view: the request may omit unchanged fields (null) or clear them ("").
        const updated = await librepm.projectsUpdate(projectId, data);
        loadData();
        // Only if the detail is still open on this project: closing it during the save must not reopen it.
        setSelectedProject(prev => (prev?.id === projectId ? { ...prev, ...updated } : prev));
    };

    const handleArchiveProject = async (project) => {
        const newStatus = !project.archived;
        
        try {
            await librepm.projectsSetArchived(project.id, newStatus);
            toast.success(t("Success"));
            loadData();
            if (selectedProject?.id === project.id) {
                setSelectedProject(prev => ({ ...prev, archived: newStatus }));
            }
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const handleNavigateToPlanner = (project) => {
        shell?.setCurrentProject?.(project);
        shell?.navigate?.("planner");
    };

    const handleNavigateToNotes = (note) => {
        shell?.navigate?.("notes", { projectId: selectedProject.id, noteId: note?.id });
    };

    if (loading) return <div className="d-flex justify-content-center align-items-center py-5"><div className="spinner-border text-primary"></div></div>;

    return (
        <div className="menu-page container-fluid py-3">
            {projects.length === 0 ? (
                <div className="text-center py-5">
                    <i className="bi bi-folder2-open fs-1 text-muted d-block mb-3" aria-hidden="true"></i>
                    <h5 className="text-muted">{showArchived ? t("No archived projects") : t("No active projects")}</h5>
                    {!showArchived && (
                        <>
                            <p className="text-muted small mb-3">{t("Start by creating your first project.")}</p>
                            <button className="btn btn-primary" onClick={() => openNewProject()}>
                                <i className="bi bi-plus-lg me-2" aria-hidden="true"></i>{t("Create Project")}
                            </button>
                        </>
                    )}
                </div>
            ) : (
                <div className="row g-3">
                    {tree.map(({ project, depth, childCount }) => {
                        const status = PROJECT_STATUSES[project.status];
                        const stage = LIFECYCLE_STAGES[project.lifecycleStage];
                        const parentName = projectNames.get(project.parentProjectId);
                        if (project.readable === false) return (
                            <div key={project.id} className="col-md-6 col-lg-4" data-testid="project-card" data-project-id={project.id}>
                                <div className="card h-100 shadow-sm project-card">
                                    <div className="card-body">
                                        <h5 className="card-title text-truncate" title={project.name}>{project.name}</h5>
                                        <p className="card-text text-muted small mb-0">
                                            <i className="bi bi-lock me-1" aria-hidden="true"></i>
                                            {t("Your role in this project does not let you open it. Ask whoever manages it.")}
                                        </p>
                                    </div>
                                </div>
                            </div>
                        );
                        return (
                        <div key={project.id} className="col-md-6 col-lg-4" data-testid="project-card" data-project-id={project.id}>
                            <div className={`card h-100 shadow-sm project-card ${depth > 0 ? 'project-card-subproject' : ''} ${project.health === 'CRITICAL' ? 'border-danger' : project.health === 'WARNING' ? 'border-warning' : ''} ${project.archived ? 'bg-light' : ''}`}>
                                <div className="card-body d-flex flex-column">
                                    {parentName && (
                                        <div className="project-card-parent mb-1">
                                            <i className="bi bi-diagram-2" aria-hidden="true"></i>
                                            <span>{t("Subproject of {{name}}", { name: parentName })}</span>
                                        </div>
                                    )}
                                    <div className="d-flex justify-content-between align-items-start mb-2">
                                        <h5 className={`card-title mb-0 text-truncate ${project.archived ? 'text-muted text-decoration-line-through' : ''}`} title={project.name}>
                                            {project.archived && <i className="bi bi-archive-fill me-2" aria-hidden="true"></i>}
                                            {project.name}
                                        </h5>
                                        <ActionMenu trigger={{ className: "btn btn-link btn-sm p-0 text-muted", "aria-label": t("Actions for {{name}}", { name: project.name }),
                                            children: <i className="bi bi-three-dots-vertical" aria-hidden="true"></i> }}>
                                            {!project.archived && (
                                                <li>
                                                    <button className="dropdown-item" onClick={() => openNewProject(project.id)}>
                                                        <i className="bi bi-diagram-2 me-2" aria-hidden="true"></i>
                                                        {t("New subproject")}
                                                    </button>
                                                </li>
                                            )}
                                            <li>
                                                <button className="dropdown-item" onClick={() => handleArchiveProject(project)}>
                                                    <i className={`bi ${project.archived ? 'bi-arrow-counterclockwise' : 'bi-archive'} me-2`} aria-hidden="true"></i>
                                                    {project.archived ? t('Reopen') : t('Archive')}
                                                </button>
                                            </li>
                                            <li><hr className="dropdown-divider" /></li>
                                            <li>
                                                <button className="dropdown-item text-danger" onClick={async () => {
                                                    const confirmed = await modal.confirm({
                                                        title: t("Delete project?"), name: project.name,
                                                        message: t("The project and its tasks are deleted. Its subprojects stay and move to the top level."),
                                                        confirmLabel: t("Delete project"),
                                                        danger: true,
                                                    });
                                                    if (confirmed) handleDeleteProject(project.id);
                                                }}>
                                                    <i className="bi bi-trash me-2" aria-hidden="true"></i>
                                                    {t("Delete")}
                                                </button>
                                            </li>
                                        </ActionMenu>
                                    </div>

                                    {(status || stage) && (
                                        <div className="d-flex flex-wrap gap-1 mb-2">
                                            {status && (
                                                <span className="lp-state-chip" data-tone={status.tone}>
                                                    <i className={`bi ${status.icon}`} aria-hidden="true"></i>{t(status.label)}
                                                </span>
                                            )}
                                            {stage && (
                                                <span className="lp-state-chip" data-tone="stage" title={t("Lifecycle stage")}>
                                                    <i className={`bi ${stage.icon}`} aria-hidden="true"></i>{t(stage.label)}
                                                </span>
                                            )}
                                        </div>
                                    )}

                                    <p className="card-text text-muted small mb-3 flex-grow-1" style={{ minHeight: "2.5rem" }}>
                                        {project.description || t("No content")}
                                    </p>

                                    <div className="d-flex justify-content-between align-items-center mb-3 small">
                                        <span className="text-muted">
                                            <i className="bi bi-list-check me-1" aria-hidden="true"></i>
                                            {t("{{done}}/{{count}} tasks", { done: project.stats.done, count: project.stats.total })}
                                        </span>
                                        {childCount > 0 && (
                                            <span className="text-muted">
                                                <i className="bi bi-diagram-3 me-1" aria-hidden="true"></i>
                                                {t("{{count}} subprojects", { count: childCount })}
                                            </span>
                                        )}
                                        {!project.archived && project.stats.overdue > 0 && (
                                            <span className="text-danger fw-bold">
                                                <i className="bi bi-exclamation-triangle me-1" aria-hidden="true"></i>
                                                {t("{{count}} late", { count: project.stats.overdue })}
                                            </span>
                                        )}
                                    </div>

                                    <div className="progress" style={{ height: "0.375rem" }}>
                                        <div
                                            className={`progress-bar ${project.health === 'CRITICAL' ? 'bg-danger' : 'bg-primary'}`}
                                            style={{ width: `${project.stats.total > 0 ? (project.stats.done / project.stats.total) * 100 : 0}%` }}
                                        ></div>
                                    </div>

                                    <button
                                        className="btn btn-outline-primary btn-sm w-100 mt-3"
                                        onClick={() => setSelectedProject(project)}
                                        disabled={project.archived}
                                    >
                                        {t("Open Project")}
                                    </button>
                                </div>
                            </div>
                        </div>
                        );
                    })}
                </div>
            )}

            {/* New Project Modal */}
            {showNewProjectModal && (
                <PortalModal labelledBy="new-project-title" onClick={closeNewProject}>
                    <form onSubmit={handleCreateProject}>
                        <div className="modal-header">
                            <h5 id="new-project-title" className="modal-title">
                                {newProjectParent ? t("New subproject") : t("New Project")}
                            </h5>
                            <button type="button" className="btn-close" aria-label={t("Close")} onClick={closeNewProject}></button>
                        </div>
                        <div className="modal-body">
                            <div className="mb-3">
                                <label className="form-label" htmlFor="new-project-name">{t("Title")}</label>
                                <input
                                    id="new-project-name"
                                    type="text"
                                    className="form-control"
                                    placeholder={t("Project name example")}
                                    value={newProjectName}
                                    onChange={(e) => setNewProjectName(e.target.value)}
                                    maxLength={200}
                                    required
                                    autoFocus
                                />
                            </div>
                            <div className="mb-3">
                                <label className="form-label" htmlFor="new-project-description">{t("Description")}</label>
                                <textarea
                                    id="new-project-description"
                                    className="form-control"
                                    rows="3"
                                    placeholder={t("Description...")}
                                    value={newProjectDesc}
                                    onChange={(e) => setNewProjectDesc(e.target.value)}
                                ></textarea>
                            </div>
                            <div className="mb-0">
                                <label className="form-label" htmlFor="new-project-parent">{t("Parent project")}</label>
                                <select
                                    id="new-project-parent"
                                    className="form-select"
                                    value={newProjectParent}
                                    onChange={(e) => setNewProjectParent(e.target.value)}
                                >
                                    <option value="">{t("None (top level)")}</option>
                                    {parentOptions.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}
                                </select>
                            </div>
                        </div>
                        <div className="modal-footer">
                            <button type="button" className="btn btn-secondary" onClick={closeNewProject}>
                                {t("Cancel")}
                            </button>
                            <button type="submit" className="btn btn-primary" disabled={!newProjectName.trim()}>
                                {t("Create")}
                            </button>
                        </div>
                    </form>
                </PortalModal>
            )}

            {/* Project Detail Modal */}
            {selectedProject && (
                <ProjectDetailModal
                    project={selectedProject}
                    projects={allProjects}
                    onClose={() => setSelectedProject(null)}
                    onUpdate={handleUpdateProject}
                    onDelete={handleDeleteProject}
                    onArchive={handleArchiveProject}
                    onNavigateToPlanner={handleNavigateToPlanner}
                    onNavigateToNotes={handleNavigateToNotes}
                />
            )}
        </div>
    );
}

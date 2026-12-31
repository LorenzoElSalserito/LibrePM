import { useState, useEffect, useCallback, useRef } from 'react';
import StatusChip from "../components/StatusChip.jsx";
import { librepm } from '@api/librepm.js';
import { toast } from 'react-toastify';
import { useTranslation } from 'react-i18next';
import { labelled } from "../utils/format.js";
import { useModal } from "../hooks/useModal.js";

const HEALTH_TONE = { OK: "success", WARNING: "warning", CRITICAL: "danger" };

/**
 * PortfolioPage — Manages programmes, project memberships, and milestones.
 */
export default function PortfolioPage({ shell }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [programmes, setProgrammes] = useState([]);
    const [selectedProg, setSelectedProg] = useState(null);
    const [overview, setOverview] = useState(null);
    const [milestones, setMilestones] = useState([]);
    const [projects, setProjects] = useState([]);
    const [allProjects, setAllProjects] = useState([]);

    useEffect(() => { shell?.setTitle?.(t("Portfolio")); }, [shell, t]);

    const failed = useCallback((e) => toast.error(labelled(t("Error"), e.message)), [t]);

    const loadProgrammes = useCallback(async () => {
        try { setProgrammes(await librepm.programmesList() || []); } catch (e) { failed(e); }
    }, [failed]);

    const loadAllProjects = useCallback(async () => {
        try { setAllProjects(await librepm.projectsList() || []); } catch (e) { failed(e); }
    }, [failed]);

    useEffect(() => { loadProgrammes(); loadAllProjects(); }, [loadProgrammes, loadAllProjects]);

    const selectedId = selectedProg?.id;
    const shownId = useRef(null);
    const projectsHeading = useRef(null);
    const [overviewFailed, setOverviewFailed] = useState(false);
    const loadOverview = useCallback(async () => {
        if (!selectedId) return;
        setOverviewFailed(false);
        try {
            const ov = await librepm.programmeOverview(selectedId);
            if (shownId.current !== selectedId) return;
            setOverview(ov);
            setMilestones(ov?.milestones || []);
            setProjects(ov?.projects || []);
        } catch (e) {
            failed(e);
            if (shownId.current === selectedId) setOverviewFailed(true);
        }
    }, [selectedId, failed]);

    // The projects and milestones of the programme shown before must not stay under the name of this one.
    useEffect(() => {
        shownId.current = selectedId;
        setOverview(null);
        loadOverview();
    }, [selectedId, loadOverview]);

    const handleCreateProgramme = async () => {
        try {
            const p = await librepm.programmeCreate({ name: t("New programme"), ownerId: shell?.currentUser?.id });
            setProgrammes(prev => [...prev, p]);
            setSelectedProg(p);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const handleUpdateProgramme = async (progId, data) => {
        try {
            const updated = await librepm.programmeUpdate(progId, data);
            setProgrammes(prev => prev.map(p => p.id === progId ? updated : p));
            setSelectedProg(prev => prev?.id === progId ? updated : prev);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const handleAddProject = async (projectId) => {
        if (!selectedProg) return;
        try {
            await librepm.programmeProjectAdd(selectedProg.id, { projectId });
            loadOverview();
            toast.success(t("Project added"));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const handleDeleteProgramme = async () => {
        const { id, name } = selectedProg;
        const confirmed = await modal.confirm({ title: t("Delete {{name}}?", { name }), message: t("Its milestones are deleted too. Its projects stay."), danger: true, confirmLabel: t("Delete") });
        if (!confirmed) return;
        try {
            await librepm.programmeDelete(id);
            setProgrammes(prev => prev.filter(p => p.id !== id));
            setSelectedProg(null);
        } catch (e) { failed(e); }
    };

    const handleRemoveProject = async (project) => {
        const confirmed = await modal.confirm({ title: t("Remove {{name}} from the programme?", { name: project.name }), message: t("The project stays: only its link to the programme is removed."), danger: true, confirmLabel: t("Remove") });
        if (!confirmed) return;
        try {
            await librepm.programmeProjectRemove(selectedId, project.membershipId);
            setProjects(prev => prev.filter(p => p.membershipId !== project.membershipId));
            // Its button is gone: the keyboard goes on from the list.
            projectsHeading.current?.focus();
        } catch (e) { failed(e); }
    };

    const handleUpdateMilestone = async (ms, data) => {
        setMilestones(prev => prev.map(x => x.id === ms.id ? { ...x, ...data } : x));
        try {
            await librepm.programmeMilestoneUpdate(selectedId, ms.id, data);
        } catch (e) { failed(e); loadOverview(); }
    };

    const handleDeleteMilestone = async (ms) => {
        const confirmed = await modal.confirm({ title: t("Delete {{name}}?", { name: ms.name }), danger: true, confirmLabel: t("Delete") });
        if (!confirmed) return;
        try {
            await librepm.programmeMilestoneDelete(selectedId, ms.id);
            setMilestones(prev => prev.filter(x => x.id !== ms.id));
        } catch (e) { failed(e); }
    };

    const handleAddMilestone = async () => {
        if (!selectedProg) return;
        try {
            const ms = await librepm.programmeMilestoneCreate(selectedProg.id, { name: t("New milestone") });
            if (shownId.current === selectedProg.id) setMilestones(prev => [...prev, ms]);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const progStatusColor = (status) => {
        const colors = { ACTIVE: 'success', ON_HOLD: 'warning', COMPLETED: 'primary', ARCHIVED: 'secondary' };
        return colors[status] || 'secondary';
    };

    const msStatusColor = (status) => {
        const colors = { PENDING: 'secondary', IN_PROGRESS: 'info', COMPLETED: 'success', OVERDUE: 'danger' };
        return colors[status] || 'secondary';
    };

    const PROG_STATUSES = ['ACTIVE', 'ON_HOLD', 'COMPLETED', 'ARCHIVED'];
    const MS_STATUSES = ['PENDING', 'IN_PROGRESS', 'COMPLETED', 'OVERDUE'];

    // Projects not yet in this programme
    const availableProjects = allProjects.filter(ap => !projects.find(p => p.id === ap.id));

    return (
        <div className="container-fluid p-4">
            <div className="row">
                {/* Programme list */}
                <div className="col-md-3">
                    <div className="d-flex flex-wrap gap-2 justify-content-between align-items-center mb-3">
                        <h2 className="h6 mb-0">{t("Programmes")}</h2>
                        <button className="btn btn-sm btn-primary" onClick={handleCreateProgramme}>
                            <i className="bi bi-plus me-1"></i>{t("New")}
                        </button>
                    </div>
                    <div className="list-group">
                        {programmes.map(p => (
                            <button key={p.id}
                                className={`list-group-item list-group-item-action ${selectedProg?.id === p.id ? 'active' : ''}`}
                                onClick={() => setSelectedProg(p)}>
                                <div className="d-flex justify-content-between align-items-center">
                                    <span className="fw-semibold">{p.name}</span>
                                    <StatusChip tone={progStatusColor(p.status)}>{t(`portfolio.progStatus.${p.status}`)}</StatusChip>
                                </div>
                            </button>
                        ))}
                        {programmes.length === 0 && <p className="text-muted small p-3">{t("No programmes")}</p>}
                    </div>
                </div>

                {/* Programme detail */}
                <div className="col-md-9">
                    {selectedProg ? (
                        <div>
                            {/* Header */}
                            <div className="d-flex justify-content-between align-items-center mb-4">
                                <div className="d-flex align-items-center gap-3">
                                    <input aria-label={t("Name")} className="form-control form-control-lg fw-bold border-0 p-0" value={selectedProg.name}
                                        onChange={e => setSelectedProg({ ...selectedProg, name: e.target.value })}
                                        onBlur={() => handleUpdateProgramme(selectedProg.id, { name: selectedProg.name })} />
                                    <select aria-label={t("Status")} className={`form-select form-select-sm text-${progStatusColor(selectedProg.status)}`} style={{ width: 'auto' }}
                                        value={selectedProg.status}
                                        onChange={e => handleUpdateProgramme(selectedProg.id, { status: e.target.value })}>
                                        {PROG_STATUSES.map(s => <option key={s} value={s}>{t(`portfolio.progStatus.${s}`)}</option>)}
                                    </select>
                                </div>
                                <button className="btn btn-sm btn-outline-danger" onClick={handleDeleteProgramme}><i className="bi bi-trash me-1" aria-hidden="true"></i>{t("Delete")}</button>
                            </div>

                            {!overview && (overviewFailed
                                ? <div className="alert alert-danger" role="alert">{t("Error loading data")}<button type="button" className="btn btn-sm btn-outline-danger ms-3" onClick={loadOverview}>{t("Retry")}</button></div>
                                : <div className="text-center py-4" role="status"><div className="spinner-border text-primary"></div><span className="visually-hidden">{t("Loading")}</span></div>)}
                            {overview && <>
                                {/* Overview stats */}
                                <div className="row g-3 mb-4">
                                    <div className="col-md-3">
                                        <div className="card text-center">
                                            <div className="card-body py-3">
                                                <div className="fs-3 fw-bold text-primary">{projects.length}</div>
                                                <div className="text-muted small">{t("Projects")}</div>
                                            </div>
                                        </div>
                                    </div>
                                    <div className="col-md-3">
                                        <div className="card text-center">
                                            <div className="card-body py-3">
                                                <div className="fs-3 fw-bold text-success">{milestones.filter(ms => ms.status === 'COMPLETED').length}</div>
                                                <div className="text-muted small">{t("Milestones Completed")}</div>
                                            </div>
                                        </div>
                                    </div>
                                    <div className="col-md-3">
                                        <div className="card text-center">
                                            <div className="card-body py-3">
                                                <div className="fs-3 fw-bold">{milestones.length}</div>
                                                <div className="text-muted small">{t("Total Milestones")}</div>
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                {/* Projects in programme */}
                                <div className="card mb-4">
                                    <div className="card-header d-flex justify-content-between align-items-center">
                                        <h6 className="mb-0" ref={projectsHeading} tabIndex={-1}><i className="bi bi-folder2-open me-2" aria-hidden="true"></i>{t("Projects")}</h6>
                                        {availableProjects.length > 0 && (
                                            <select aria-label={t("Add project...")} className="form-select form-select-sm" style={{ width: 'auto' }}
                                                value="" onChange={e => { if (e.target.value) handleAddProject(e.target.value); }}>
                                                <option value="">{t("Add project...")}</option>
                                                {availableProjects.map(ap => <option key={ap.id} value={ap.id}>{ap.name}</option>)}
                                            </select>
                                        )}
                                    </div>
                                    <div className="card-body">
                                        {projects.length > 0 ? (
                                            <div className="row g-3">
                                                {projects.map(p => (
                                                    <div className="col-md-4" key={p.id}>
                                                        <div className="card h-100">
                                                            <div className="card-body py-2 px-3 d-flex gap-2 align-items-start justify-content-between">
                                                                <div className="d-flex flex-column align-items-start gap-1 text-break">
                                                                    <span className="fw-semibold">{p.name}</span>
                                                                    {p.archived
                                                                        ? <StatusChip>{t("portfolio.progStatus.ARCHIVED")}</StatusChip>
                                                                        : <StatusChip tone={HEALTH_TONE[p.health]}>{t(`metric.level.${p.health}`)}</StatusChip>}
                                                                </div>
                                                                <button type="button" className="btn btn-sm btn-link jl-icon-btn" aria-label={t("Remove {{name}} from the programme", { name: p.name })}
                                                                    title={t("Remove {{name}} from the programme", { name: p.name })} onClick={() => handleRemoveProject(p)}>
                                                                    <i className="bi bi-x-lg" aria-hidden="true"></i>
                                                                </button>
                                                            </div>
                                                        </div>
                                                    </div>
                                                ))}
                                            </div>
                                        ) : (
                                            <p className="text-muted mb-0">{t("No projects in this programme")}</p>
                                        )}
                                    </div>
                                </div>

                                {/* Milestones */}
                                <div className="card">
                                    <div className="card-header d-flex justify-content-between align-items-center">
                                        <h6 className="mb-0"><i className="bi bi-flag me-2"></i>{t("Milestones")}</h6>
                                        <button className="btn btn-sm btn-outline-primary" onClick={handleAddMilestone}>
                                            <i className="bi bi-plus me-1"></i>{t("Add")}
                                        </button>
                                    </div>
                                    <div className="card-body">
                                        {milestones.length > 0 ? (
                                            <div className="table-responsive">
                                                <table className="table table-hover align-middle mb-0">
                                                    <thead>
                                                        <tr>
                                                            <th>{t("Name")}</th>
                                                            <th>{t("Target Date")}</th>
                                                            <th>{t("Status")}</th>
                                                            <th></th>
                                                        </tr>
                                                    </thead>
                                                    <tbody>
                                                        {milestones.map(ms => (
                                                            <tr key={ms.id}>
                                                                <td>
                                                                    <input aria-label={t("Milestone")} className="form-control form-control-sm border-0" value={ms.name || ''}
                                                                        onChange={e => setMilestones(prev => prev.map(x => x.id === ms.id ? { ...x, name: e.target.value } : x))}
                                                                        onBlur={() => handleUpdateMilestone(ms, { name: ms.name })} />
                                                                </td>
                                                                <td>
                                                                    <input aria-label={t("Deadline")} type="date" className="form-control form-control-sm border-0" value={ms.targetDate || ''}
                                                                        onChange={e => handleUpdateMilestone(ms, { targetDate: e.target.value || null })} />
                                                                </td>
                                                                <td>
                                                                    <select aria-label={t("Status")} className={`form-select form-select-sm border-0 text-${msStatusColor(ms.status)}`}
                                                                        value={ms.status}
                                                                        onChange={e => handleUpdateMilestone(ms, { status: e.target.value })}>
                                                                        {MS_STATUSES.map(s => <option key={s} value={s}>{t(`portfolio.msStatus.${s}`)}</option>)}
                                                                    </select>
                                                                </td>
                                                                <td>
                                                                    <button type="button" aria-label={t("Delete {{name}}", { name: ms.name })} title={t("Delete {{name}}", { name: ms.name })} className="btn btn-sm btn-outline-danger"
                                                                        onClick={() => handleDeleteMilestone(ms)}><i className="bi bi-trash" aria-hidden="true"></i></button>
                                                                </td>
                                                            </tr>
                                                        ))}
                                                    </tbody>
                                                </table>
                                            </div>
                                        ) : (
                                            <p className="text-muted mb-0">{t("No milestones")}</p>
                                        )}
                                    </div>
                                </div>
                            </>}
                        </div>
                    ) : (
                        <div className="text-center text-muted p-5">
                            <i className="bi bi-collection fs-1 d-block mb-3"></i>
                            <p>{t("Select a programme to view details")}</p>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
}

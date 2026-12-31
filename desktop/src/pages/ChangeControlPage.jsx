import { useState, useEffect, useCallback, useRef } from 'react';
import StatusChip from "../components/StatusChip.jsx";
import { librepm } from '@api/librepm.js';
import { toast } from 'react-toastify';
import { useTranslation } from 'react-i18next';
import { useModal } from '../hooks/useModal.js';
import BranchMergePanel from '../components/BranchMergePanel.jsx';
import { localeTag, labelled } from "../utils/format.js";

/**
 * ChangeControlPage — Manages change requests, branches, and decision log.
 * Tabs: Change Requests, Branches, Decision Log.
 */
export default function ChangeControlPage({ shell }) {
    return <ChangeControlWorkspace key={shell?.currentProject?.id || 'none'} shell={shell} />;
}

function ChangeControlWorkspace({ shell }) {
    const { t } = useTranslation();
    const modal = useModal();
    const projectId = shell?.currentProject?.id;
    const [tab, setTab] = useState('requests');

    const [requests, setRequests] = useState([]);
    const [branches, setBranches] = useState([]);
    const [decisions, setDecisions] = useState([]);
    const [editingCR, setEditingCR] = useState(null);
    const [selectedBranchId, setSelectedBranchId] = useState(null);
    const [branchPending, setBranchPending] = useState(false);
    const [error, setError] = useState('');
    const mounted = useRef(true);
    const sequences = useRef({ requests: 0, branches: 0, decisions: 0 });
    const branchOperation = useRef(false);

    useEffect(() => {
        mounted.current = true;
        return () => { mounted.current = false; };
    }, []);

    useEffect(() => { shell?.setTitle?.(t("Change Control")); }, [shell, t]);

    // =========== LOADERS ===========

    const loadRequests = useCallback(async () => {
        if (!projectId) return;
        const sequence = ++sequences.current.requests;
        try {
            const data = await librepm.changeRequestsList(projectId);
            if (mounted.current && sequence === sequences.current.requests) setRequests(data || []);
        } catch (failure) { if (mounted.current && sequence === sequences.current.requests) setError(failure.message); }
    }, [projectId]);

    const loadBranches = useCallback(async () => {
        if (!projectId) return;
        const sequence = ++sequences.current.branches;
        try {
            const data = await librepm.branchesList(projectId);
            if (mounted.current && sequence === sequences.current.branches) setBranches(data || []);
        } catch (failure) { if (mounted.current && sequence === sequences.current.branches) setError(failure.message); }
    }, [projectId]);

    const loadDecisions = useCallback(async () => {
        if (!projectId) return;
        const sequence = ++sequences.current.decisions;
        try {
            const data = await librepm.decisionLogList(projectId);
            if (mounted.current && sequence === sequences.current.decisions) setDecisions(data || []);
        } catch (failure) { if (mounted.current && sequence === sequences.current.decisions) setError(failure.message); }
    }, [projectId]);

    useEffect(() => { loadRequests(); loadBranches(); loadDecisions(); }, [loadRequests, loadBranches, loadDecisions]);

    const setPanelBusy = useCallback(value => { if (mounted.current) setBranchPending(value); }, []);
    const branchUpdated = useCallback(updated => {
        if (!mounted.current) return;
        setBranches(previous => previous.map(branch => branch.id === updated.id ? updated : branch));
        loadDecisions();
        loadRequests();
    }, [loadDecisions, loadRequests]);

    // =========== HANDLERS ===========

    const handleCreateCR = async () => {
        try {
            const cr = await librepm.changeRequestCreate(projectId, {
                title: t("New change request"),
                requestedBy: shell?.currentUser?.id
            });
            setRequests(prev => [cr, ...prev]);
            setEditingCR(cr);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const handleUpdateCR = async (crId, data) => {
        try {
            const updated = await librepm.changeRequestUpdate(projectId, crId, data);
            setRequests(prev => prev.map(r => r.id === crId ? updated : r));
            if (editingCR?.id === crId) setEditingCR(updated);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const handleDeleteCR = async ({ id: crId, title }) => {
        const confirmed = await modal.confirm({ title: t("Delete {{name}}?", { name: title }), message: t("This action cannot be undone."), danger: true, confirmLabel: t("Delete") });
        if (!confirmed) return;
        try {
            await librepm.changeRequestDelete(projectId, crId);
            setRequests(prev => prev.filter(r => r.id !== crId));
            if (editingCR?.id === crId) setEditingCR(null);
            toast.success(t("Deleted successfully"));
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    async function mutateBranch(action) {
        if (branchOperation.current || branchPending) return;
        branchOperation.current = true;
        ++sequences.current.branches;
        setBranchPending(true);
        setError('');
        try { await action(); }
        catch (failure) { if (mounted.current) setError(failure.message); }
        finally {
            if (mounted.current) {
                branchOperation.current = false;
                setBranchPending(false);
            }
        }
    }

    const handleCreateBranch = () => mutateBranch(async () => {
        const branch = await librepm.branchCreate(projectId, { name: t('New branch'), branchType: 'SCENARIO' });
        if (!mounted.current) return;
        setBranches(previous => [branch, ...previous]);
        setSelectedBranchId(branch.id);
    });

    const handleBranchStatus = (branch, status) => mutateBranch(async () => {
        const updated = await librepm.branchUpdate(projectId, branch.id, { status });
        if (mounted.current) setBranches(previous => previous.map(candidate => candidate.id === branch.id ? updated : candidate));
    });

    const handleDeleteBranch = branch => mutateBranch(async () => {
        const confirmed = await modal.confirm({ title: t('merge.deleteBranchTitle'), name: branch.name, message: t('merge.deleteBranchMessage'), danger: true, confirmLabel: t("Delete") });
        if (!confirmed || !mounted.current) return;
        await librepm.branchDelete(projectId, branch.id);
        if (!mounted.current) return;
        setBranches(previous => previous.filter(candidate => candidate.id !== branch.id));
        setSelectedBranchId(previous => previous === branch.id ? null : previous);
    });

    const handleUpdateDecision = async (id, data) => {
        try {
            const updated = await librepm.decisionLogUpdate(projectId, id, data);
            if (mounted.current) setDecisions(previous => previous.map(decision => decision.id === id ? { ...decision, ...data, immutable: updated.immutable } : decision));
        } catch (failure) { if (mounted.current) setError(failure.message); }
    };

    const handleDeleteDecision = async ({ id, title }) => {
        const confirmed = await modal.confirm({ title: t("Delete {{name}}?", { name: title }), message: t("This action cannot be undone."), danger: true, confirmLabel: t("Delete") });
        if (!confirmed || !mounted.current) return;
        try {
            await librepm.decisionLogDelete(projectId, id);
            if (mounted.current) setDecisions(previous => previous.filter(decision => decision.id !== id));
        } catch (failure) { if (mounted.current) setError(failure.message); }
    };

    const handleCreateDecision = async () => {
        try {
            const d = await librepm.decisionLogCreate(projectId, {
                title: t("New decision"),
                decision: '',
                decidedBy: shell?.currentUser?.id
            });
            setDecisions(prev => [d, ...prev]);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    // =========== STATUS HELPERS ===========

    const crStatusColor = (status) => {
        const colors = { DRAFT: 'secondary', SUBMITTED: 'info', IN_REVIEW: 'warning', APPROVED: 'success', REJECTED: 'danger', IMPLEMENTED: 'primary' };
        return colors[status] || 'secondary';
    };

    const branchStatusColor = (status) => {
        const colors = { ACTIVE: 'info', APPROVED: 'success', REJECTED: 'danger', MERGED: 'primary', ARCHIVED: 'secondary' };
        return colors[status] || 'secondary';
    };

    const priorityColor = (p) => {
        const colors = { LOW: 'success', MEDIUM: 'warning', HIGH: 'orange', CRITICAL: 'danger' };
        return colors[p] || 'secondary';
    };

    const CR_DECIDED = ['APPROVED', 'REJECTED', 'IMPLEMENTED'];
    const CR_SCOPES = ['SCHEDULE', 'BUDGET', 'SCOPE', 'RESOURCES', 'ALL'];
    const CR_PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
    const BRANCH_TYPES = ['SCENARIO', 'REFORECAST', 'CANDIDATURE', 'PIVOT', 'SPINOFF', 'EVOLUTIVE'];
    const BRANCH_STATUSES = ['ACTIVE', 'APPROVED', 'REJECTED', 'ARCHIVED'];
    const selectedBranch = branches.find(branch => branch.id === selectedBranchId);
    const crLocked = CR_DECIDED.includes(editingCR?.status);
    const openBranch = id => { setTab('branches'); setSelectedBranchId(id); };

    // =========== RENDER ===========

    if (!projectId) {
        return <div className="container-fluid p-4 text-center text-muted">
            <i className="bi bi-folder2-open fs-1 d-block mb-3" aria-hidden="true"></i>
            <p>{t("Select a project")}</p>
        </div>;
    }

    return (
        <div className="container-fluid p-4">
            {error && <div className="alert alert-danger" role="alert">{error}<button type="button" className="btn btn-outline-danger btn-sm ms-3" onClick={() => { setError(''); loadRequests(); loadBranches(); loadDecisions(); }}>{t('Retry')}</button></div>}
            <ul className="nav nav-tabs mb-4">
                {[
                    { key: 'requests', icon: 'bi-pencil-square', label: t("Change Requests") },
                    { key: 'branches', icon: 'bi-signpost-split', label: t("Branches") },
                    { key: 'decisions', icon: 'bi-journal-check', label: t("Decision Log") },
                ].map(({ key, icon, label }) => (
                    <li className="nav-item" key={key}>
                        <button className={`nav-link ${tab === key ? 'active' : ''}`} disabled={branchPending} onClick={() => setTab(key)}>
                            <i className={`bi ${icon} me-1`} aria-hidden="true"></i>{label}
                        </button>
                    </li>
                ))}
            </ul>

            {/* CHANGE REQUESTS TAB */}
            {tab === 'requests' && (
                <div className="row">
                    <div className="col-md-4">
                        <div className="d-flex flex-wrap gap-2 justify-content-between align-items-center mb-3">
                            <h2 className="h6 mb-0">{t("Change Requests")}</h2>
                            <button className="btn btn-sm btn-primary" onClick={handleCreateCR}>
                                <i className="bi bi-plus me-1" aria-hidden="true"></i>{t("New")}
                            </button>
                        </div>
                        <div className="list-group">
                            {requests.map(cr => (
                                <button key={cr.id}
                                    className={`list-group-item list-group-item-action ${editingCR?.id === cr.id ? 'active' : ''}`}
                                    onClick={() => setEditingCR(cr)}>
                                    <div className="d-flex justify-content-between align-items-start">
                                        <div className="fw-semibold">{cr.title}</div>
                                        <StatusChip tone={crStatusColor(cr.status)}>{t(`changeControl.crStatus.${cr.status}`)}</StatusChip>
                                    </div>
                                    <div className="d-flex gap-2 mt-1">
                                        {cr.priority && <small className={editingCR?.id === cr.id ? undefined : `text-${priorityColor(cr.priority)}`}>{t(`changeControl.priority.${cr.priority}`)}</small>}
                                        {cr.scope && <small className={editingCR?.id === cr.id ? undefined : 'text-body-secondary'}>{t(`changeControl.crScope.${cr.scope}`)}</small>}
                                    </div>
                                </button>
                            ))}
                            {requests.length === 0 && <p className="text-muted small p-3">{t("No change requests")}</p>}
                        </div>
                    </div>
                    <div className="col-md-8">
                        {editingCR ? (
                            <div className="card">
                                <div className="card-header d-flex justify-content-between align-items-center">
                                    <h6 className="mb-0">{editingCR.title}</h6>
                                    <button className="btn btn-sm btn-outline-danger" disabled={!['DRAFT', 'REJECTED'].includes(editingCR.status) || !!editingCR.branches?.length || !!editingCR.decisions?.length} onClick={() => handleDeleteCR(editingCR)}>
                                        <i className="bi bi-trash me-1" aria-hidden="true"></i>{t("Delete")}
                                    </button>
                                </div>
                                <div className="card-body">
                                    {crLocked && <p className="small text-body-secondary" role="status">{t('changeControl.decided', { status: t(`changeControl.crStatus.${editingCR.status}`) })}</p>}
                                    <div className="row g-3">
                                        <div className="col-md-8">
                                            <label className="form-label">{t("Title")}</label>
                                            <input aria-label={t("Title")} className="form-control" readOnly={crLocked} value={editingCR.title || ''}
                                                onChange={e => setEditingCR({ ...editingCR, title: e.target.value })}
                                                onBlur={() => !crLocked && handleUpdateCR(editingCR.id, { title: editingCR.title })} />
                                        </div>
                                        <div className="col-md-4">
                                            <label className="form-label">{t("Status")}</label>
                                            <select aria-label={t("Status")} className="form-select" value={editingCR.status || 'DRAFT'}
                                                disabled={!editingCR.nextStatuses?.length}
                                                onChange={e => handleUpdateCR(editingCR.id, { status: e.target.value })}>
                                                {[editingCR.status, ...(editingCR.nextStatuses || [])].map(s => <option key={s} value={s}>{t(`changeControl.crStatus.${s}`)}</option>)}
                                            </select>
                                        </div>
                                        <div className="col-md-4">
                                            <label className="form-label">{t("Priority")}</label>
                                            <select aria-label={t("Priority")} className="form-select" disabled={crLocked} value={editingCR.priority || 'MEDIUM'}
                                                onChange={e => handleUpdateCR(editingCR.id, { priority: e.target.value })}>
                                                {CR_PRIORITIES.map(p => <option key={p} value={p}>{t(`changeControl.priority.${p}`)}</option>)}
                                            </select>
                                        </div>
                                        <div className="col-md-4">
                                            <label className="form-label">{t("Scope")}</label>
                                            <select aria-label={t("Scope")} className="form-select" disabled={crLocked} value={editingCR.scope || ''}
                                                onChange={e => handleUpdateCR(editingCR.id, { scope: e.target.value })}>
                                                <option value="">-</option>
                                                {CR_SCOPES.map(s => <option key={s} value={s}>{t(`changeControl.crScope.${s}`)}</option>)}
                                            </select>
                                        </div>
                                        <div className="col-12">
                                            <label className="form-label">{t("Description")}</label>
                                            <textarea aria-label={t("Description")} className="form-control" rows={3} readOnly={crLocked} value={editingCR.description || ''}
                                                onChange={e => setEditingCR({ ...editingCR, description: e.target.value })}
                                                onBlur={() => !crLocked && handleUpdateCR(editingCR.id, { description: editingCR.description })} />
                                        </div>
                                        <div className="col-12">
                                            <label className="form-label">{t("Motivation")}</label>
                                            <textarea aria-label={t("Motivation")} className="form-control" rows={2} readOnly={crLocked} value={editingCR.motivation || ''}
                                                onChange={e => setEditingCR({ ...editingCR, motivation: e.target.value })}
                                                onBlur={() => !crLocked && handleUpdateCR(editingCR.id, { motivation: editingCR.motivation })} />
                                        </div>
                                        <div className="col-12">
                                            <label className="form-label">{t("Expected Impact")}</label>
                                            <textarea aria-label={t("Expected Impact")} className="form-control" rows={3} readOnly={crLocked} value={editingCR.expectedImpact || ''}
                                                onChange={e => setEditingCR({ ...editingCR, expectedImpact: e.target.value })}
                                                onBlur={() => !crLocked && handleUpdateCR(editingCR.id, { expectedImpact: editingCR.expectedImpact })} />
                                        </div>
                                        {editingCR.approvedBy && editingCR.resolvedAt && <p className="col-12 small text-body-secondary mb-0">{t('changeControl.approvedOn', { date: new Date(editingCR.resolvedAt).toLocaleDateString(localeTag()) })}</p>}
                                        <div className="col-md-6">
                                            <h3 className="h6">{t('changeControl.linkedBranches')}</h3>
                                            {editingCR.branches?.length ? <ul className="list-unstyled mb-0">{editingCR.branches.map(item => <li key={item.id}>
                                                <button type="button" className="btn btn-link btn-sm p-0" onClick={() => openBranch(item.id)}>{item.name}</button>
                                                <span className="small text-body-secondary ms-2">{t(`changeControl.branchStatus.${item.status}`)}</span>
                                            </li>)}</ul> : <p className="small text-body-secondary mb-0">{t('changeControl.noLinkedBranches')}</p>}
                                        </div>
                                        <div className="col-md-6">
                                            <h3 className="h6">{t('changeControl.linkedDecisions')}</h3>
                                            {editingCR.decisions?.length ? <ul className="mb-0 small">{editingCR.decisions.map(item => <li key={item.id}>{item.title}</li>)}</ul>
                                                : <p className="small text-body-secondary mb-0">{t('changeControl.noLinkedDecisions')}</p>}
                                        </div>
                                    </div>
                                </div>
                            </div>
                        ) : (
                            <div className="text-center text-muted p-5">
                                <i className="bi bi-pencil-square fs-1 d-block mb-3" aria-hidden="true"></i>
                                <p>{t("Select a change request to edit")}</p>
                            </div>
                        )}
                    </div>
                </div>
            )}

            {/* BRANCHES TAB */}
            {tab === 'branches' && (
                <div>
                    <div className="d-flex justify-content-between align-items-center mb-3">
                        <h6 className="mb-0">{t("Project Branches")}</h6>
                        <button className="btn btn-sm btn-primary" disabled={branchPending} onClick={handleCreateBranch}>
                            <i className="bi bi-plus me-1" aria-hidden="true"></i>{t("New Branch")}
                        </button>
                    </div>
                    {branches.length > 0 ? (
                        <div className="row g-3">
                            {branches.map(b => (
                                <div className="col-md-4" key={b.id}>
                                    <div className="card h-100" data-testid={`branch-card-${b.id}`}>
                                        <div className="card-body">
                                            <div className="d-flex justify-content-between align-items-start mb-2">
                                                <div>
                                                    <h6 className="mb-0">{b.name}</h6>
                                                    <small className="badge bg-light text-dark">{t(`changeControl.branchType.${b.branchType}`)}</small>
                                                </div>
                                                {b.status === 'MERGED' ? <span className={`badge ${b.mergeVerified ? 'bg-success' : 'bg-warning text-dark'}`}>{t(b.mergeVerified ? 'merge.verified' : 'merge.unverified')}</span> : <select className={`form-select form-select-sm text-${branchStatusColor(b.status)}`} style={{ width: 'auto' }}
                                                    aria-label={t('merge.branchStatus', { name: b.name })} disabled={!b.canEdit || branchPending}
                                                    value={b.status || ''} onChange={event => handleBranchStatus(b, event.target.value)}>
                                                    {!BRANCH_STATUSES.includes(b.status) && <option value={b.status || ''} disabled>{b.status || '—'}</option>}
                                                    {BRANCH_STATUSES.map(status => <option key={status} value={status}>{t(`changeControl.branchStatus.${status}`)}</option>)}
                                                </select>}
                                            </div>
                                            {b.description && <p className="small text-muted mb-2">{b.description}</p>}
                                            <div className="small text-muted">
                                                <i className="bi bi-calendar me-1" aria-hidden="true"></i>{b.createdAt ? new Date(b.createdAt).toLocaleDateString(localeTag()) : '-'}
                                            </div>
                                            {b.changeRequestId && (
                                                <div className="small mt-1">
                                                    <i className="bi bi-link-45deg me-1" aria-hidden="true"></i>{t('changeControl.requestLink', { title: b.changeRequestTitle, status: t(`changeControl.crStatus.${b.changeRequestStatus}`) })}
                                                </div>
                                            )}
                                        </div>
                                        <div className="card-footer bg-transparent d-flex justify-content-between gap-2">
                                            <button type="button" className="btn btn-outline-primary btn-sm" disabled={branchPending} onClick={() => setSelectedBranchId(b.id)}>{t('merge.previewButton')}</button>
                                            <button type="button" className="btn btn-outline-danger btn-sm" disabled={!b.canEdit || branchPending} onClick={() => handleDeleteBranch(b)}>{t('Delete')}</button>
                                        </div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    ) : (
                        <p className="text-muted">{t("No branches")}</p>
                    )}
                    {selectedBranch && <BranchMergePanel key={`${projectId}:${selectedBranch.id}`} projectId={projectId} branch={selectedBranch}
                        onUpdated={branchUpdated} onRefreshBranch={loadBranches} onRequestsChanged={loadRequests} onBusyChange={setPanelBusy} />}
                </div>
            )}

            {/* DECISION LOG TAB */}
            {tab === 'decisions' && (
                <div>
                    <div className="d-flex justify-content-between align-items-center mb-3">
                        <h6 className="mb-0">{t("Decision Log")}</h6>
                        <button className="btn btn-sm btn-primary" onClick={handleCreateDecision}>
                            <i className="bi bi-plus me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </div>
                    {decisions.length > 0 ? (
                        <div className="list-group">
                            {decisions.map(d => (
                                <div key={d.id} className="list-group-item" data-testid={`decision-${d.id}`}>
                                    <div className="d-flex justify-content-between align-items-start">
                                        <div className="flex-grow-1">
                                            {d.immutable ? <>
                                                <h6>{d.title}</h6><span className="badge bg-secondary mb-2">{t('merge.auditReadOnly')}</span>
                                                <p className="mb-1" style={{ whiteSpace: 'pre-wrap' }}>{d.decision}</p>
                                                {d.rationale && <p>{d.rationale}</p>}
                                                {d.impactSummary && <details><summary>{t('merge.auditDetails')}</summary><pre style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>{d.impactSummary}</pre></details>}
                                            </> : <><input aria-label={t("Title")} className="form-control form-control-sm fw-semibold border-0 p-0 mb-1"
                                                value={d.title}
                                                onChange={e => setDecisions(prev => prev.map(x => x.id === d.id ? { ...x, title: e.target.value } : x))}
                                                onBlur={() => handleUpdateDecision(d.id, { title: d.title })} />
                                            <textarea aria-label={t("Decision")} className="form-control form-control-sm border-0 p-0" rows={2} placeholder={t("Decision")}
                                                value={d.decision || ''}
                                                onChange={e => setDecisions(prev => prev.map(x => x.id === d.id ? { ...x, decision: e.target.value } : x))}
                                                onBlur={() => handleUpdateDecision(d.id, { decision: d.decision })} />
                                            <textarea aria-label={t("Rationale")} className="form-control form-control-sm border-0 p-0 text-muted mt-1" rows={1} placeholder={t("Rationale")}
                                                value={d.rationale || ''}
                                                onChange={e => setDecisions(prev => prev.map(x => x.id === d.id ? { ...x, rationale: e.target.value } : x))}
                                                onBlur={() => handleUpdateDecision(d.id, { rationale: d.rationale })} /></>}
                                        </div>
                                        <div className="ms-3 text-end">
                                            {d.changeRequestTitle && <small className="d-block">{t('changeControl.decisionRequest', { title: d.changeRequestTitle })}</small>}
                                            {d.branchName && <small className="d-block">{t('changeControl.decisionBranch', { name: d.branchName })}</small>}
                                            <small className="text-muted d-block">{d.decidedAt ? new Date(d.decidedAt).toLocaleDateString(localeTag()) : ''}</small>
                                            {!d.immutable && <button type="button" className="btn btn-sm btn-outline-danger mt-1" onClick={() => handleDeleteDecision(d)} aria-label={t("Delete {{name}}", { name: d.title })} title={t("Delete {{name}}", { name: d.title })}><i className="bi bi-trash" aria-hidden="true"></i></button>}
                                        </div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    ) : (
                        <p className="text-muted">{t("No decisions recorded")}</p>
                    )}
                </div>
            )}
        </div>
    );
}

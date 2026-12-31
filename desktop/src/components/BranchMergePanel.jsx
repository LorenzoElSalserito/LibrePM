import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { librepm } from '../api/librepm.js';
import { useModal } from '../hooks/useModal.js';
import { dayLabel, localeTag } from '../utils/format.js';
import { money } from '../utils/finance.js';
import { orEmpty } from "../utils/load-failed.js";

const FIELD_LABELS = {
    title: 'Title', description: 'Description', plannedStart: 'merge.fieldPlannedStart', plannedFinish: 'merge.fieldPlannedFinish',
    deadline: 'merge.fieldDeadline', estimatedEffort: 'merge.fieldEstimate', plannedAmount: 'merge.fieldPlannedAmount'
};
const EMPTY_DRAFT = { title: '', description: '', plannedStart: '', plannedFinish: '', deadline: '', estimate: '' };

/** A task's values as the proposal form edits them: dates to the minute, effort in hours. */
function draftOf(task) {
    return {
        title: task.title || '', description: task.description || '',
        plannedStart: task.plannedStart ? task.plannedStart.slice(0, 16) : '', plannedFinish: task.plannedFinish ? task.plannedFinish.slice(0, 16) : '',
        deadline: task.deadline || '', estimate: task.estimatedEffort == null ? '' : String(task.estimatedEffort / 60)
    };
}

function minutes(hours) {
    if (hours === '') return null;
    const value = Number(hours);
    return Number.isFinite(value) && value >= 0 ? Math.round(value * 60) : undefined;
}

/** Only the fields the person changed, with the values they started from. */
function taskProposal(base, draft) {
    const before = {}, proposed = {};
    if (!base) return { before, proposed, valid: false };
    if (draft.title !== base.draft.title) { before.title = base.task.title; proposed.title = draft.title; }
    const description = draft.description === '' ? null : draft.description;
    if (description !== (base.task.description ?? null)) { before.description = base.task.description ?? null; proposed.description = description; }
    for (const field of ['plannedStart', 'plannedFinish', 'deadline']) {
        if (draft[field] !== base.draft[field]) { before[field] = base.task[field] ?? null; proposed[field] = draft[field] || null; }
    }
    const effort = minutes(draft.estimate);
    if (effort !== undefined && effort !== (base.task.estimatedEffort ?? null)) { before.estimatedEffort = base.task.estimatedEffort ?? null; proposed.estimatedEffort = effort; }
    return { before, proposed, valid: effort !== undefined && draft.title.trim() !== '' };
}

export default function BranchMergePanel({ projectId, branch, onUpdated, onRefreshBranch, onRequestsChanged, onBusyChange }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [modifications, setModifications] = useState([]);
    const [tasks, setTasks] = useState([]);
    const [comparison, setComparison] = useState(null);
    const [baselines, setBaselines] = useState([]);
    const [baselineId, setBaselineId] = useState('');
    const [budgetLines, setBudgetLines] = useState([]);
    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState('');
    const [error, setError] = useState('');
    const [draftBase, setDraftBase] = useState(null);
    const [draft, setDraft] = useState(EMPTY_DRAFT);
    const [lineId, setLineId] = useState('');
    const [amount, setAmount] = useState('');
    const alive = useRef(true);
    const sequence = useRef(0);
    const operation = useRef(false);
    const merged = branch.status === 'MERGED';
    const canEdit = branch.canEdit === true && !merged;
    const readsBudget = Boolean(comparison?.impact && 'budget' in comparison.impact);
    const rows = new Map((comparison?.rows || []).map(row => [row.modificationId, row]));
    const changes = modifications.map(modification => {
        const row = rows.get(modification.id);
        const name = row?.label || tasks.find(task => task.id === modification.entityId)?.title || modification.entityId;
        return { modification, row, name, conflict: !merged && row?.state !== 'READY' };
    });
    const requestOpen = !branch.changeRequestStatus || branch.changeRequestStatus === 'DRAFT';
    const blockers = comparison?.mergeBlockers || [];

    useEffect(() => {
        alive.current = true;
        return () => { alive.current = false; onBusyChange(false); };
    }, [onBusyChange]);

    const load = useCallback(async (preserveError = false) => {
        const request = ++sequence.current;
        setLoading(true);
        if (!preserveError) setError('');
        try {
            const [nextModifications, nextTasks, nextComparison] = await Promise.all([
                librepm.branchModificationsList(projectId, branch.id),
                librepm.tasksList(projectId, { includeArchived: true }),
                librepm.branchCompare(projectId, branch.id, baselineId)
            ]);
            if (!alive.current || request !== sequence.current) return null;
            setModifications(nextModifications || []);
            setTasks(nextTasks || []);
            setComparison(nextComparison);
            return { modifications: nextModifications || [], comparison: nextComparison };
        } catch (failure) {
            if (alive.current && request === sequence.current && !preserveError) setError(failure.message);
            return null;
        } finally {
            if (alive.current && request === sequence.current) setLoading(false);
        }
    }, [projectId, branch.id, baselineId]);

    useEffect(() => { load(); }, [load]);

    useEffect(() => {
        librepm.baselinesList(projectId).then(list => { if (alive.current) setBaselines(list || []); }).catch(orEmpty());
    }, [projectId]);

    // Budget lines a proposal can change: in a draft or in force, and not computed from quantity and unit cost.
    useEffect(() => {
        if (!readsBudget || !canEdit) return;
        (async () => {
            const budgets = (await librepm.financeBudgetsList(projectId) || []).filter(budget => ['DRAFT', 'APPROVED'].includes(budget.status));
            const lines = await Promise.all(budgets.map(async budget => ((await librepm.financeLinesList(projectId, budget.id)) || [])
                .filter(line => line.quantity == null || line.unitCost == null)
                .map(line => ({ ...line, budgetName: budget.name, budgetVersion: budget.version, currency: line.currency || budget.currency }))));
            if (alive.current) setBudgetLines(lines.flat());
        })().catch(orEmpty());
    }, [projectId, readsBudget, canEdit]);

    async function perform(kind, action) {
        if (operation.current) return;
        operation.current = true;
        ++sequence.current;
        setBusy(kind);
        setError('');
        onBusyChange(true);
        try { await action(); }
        catch (failure) {
            if (alive.current) {
                setError(failure.message);
                await Promise.all([load(true), onRefreshBranch()]);
            }
        } finally {
            if (alive.current) {
                operation.current = false;
                setBusy('');
                onBusyChange(false);
            }
        }
    }

    function chooseTask(id) {
        const task = tasks.find(candidate => candidate.id === id);
        setDraftBase(task ? { task, draft: draftOf(task) } : null);
        setDraft(task ? draftOf(task) : EMPTY_DRAFT);
    }

    const edit = field => event => setDraft(previous => ({ ...previous, [field]: event.target.value }));
    const { before, proposed, valid } = taskProposal(draftBase, draft);
    const hasDraft = Object.keys(proposed).length > 0;
    const line = budgetLines.find(candidate => candidate.id === lineId);
    const amountValue = amount === '' ? NaN : Number(amount);
    const budgetDraft = Boolean(line) && Number.isFinite(amountValue) && amountValue >= 0 && amountValue !== line.plannedAmount;

    async function save(payload, reset) {
        await perform('proposal', async () => {
            const saved = await librepm.branchModificationCreate(projectId, branch.id, payload);
            if (!alive.current) return;
            setModifications(previous => [saved, ...previous]);
            reset();
            await load();
        });
    }

    async function addProposal(event) {
        event.preventDefault();
        if (!canEdit || !draftBase || !hasDraft || !valid) return;
        await save({ entityType: 'TASK', entityId: draftBase.task.id, modificationType: 'MODIFY', oldValueJson: JSON.stringify(before), newValueJson: JSON.stringify(proposed) },
            () => { setDraftBase(null); setDraft(EMPTY_DRAFT); });
    }

    async function addBudgetProposal(event) {
        event.preventDefault();
        if (!canEdit || !budgetDraft) return;
        await save({ entityType: 'BUDGET_LINE', entityId: line.id, modificationType: 'MODIFY',
            oldValueJson: JSON.stringify({ plannedAmount: line.plannedAmount }), newValueJson: JSON.stringify({ plannedAmount: amountValue }) },
            () => { setLineId(''); setAmount(''); });
    }

    async function removeProposal(modification, name) {
        if (!canEdit) return;
        await perform('remove', async () => {
            const confirmed = await modal.confirm({ title: t('merge.removeTitle'), name, message: t('merge.removeMessage'), danger: true, confirmLabel: t('merge.removeProposal') });
            if (!confirmed || !alive.current) return;
            await librepm.branchModificationDelete(projectId, branch.id, modification.id);
            if (!alive.current) return;
            setModifications(previous => previous.filter(candidate => candidate.id !== modification.id));
            await load();
        });
    }

    async function merge() {
        if (!branch.canMerge || merged || hasDraft) return;
        await perform('merge', async () => {
            const current = await load();
            if (!current || !alive.current) return;
            const ready = new Set(current.comparison.rows.filter(row => row.state === 'READY').map(row => row.modificationId));
            if (!current.modifications.length || current.modifications.some(modification => !ready.has(modification.id))) {
                setError(t('merge.resolveConflicts'));
                return;
            }
            const confirmed = await modal.confirm({ title: t('merge.confirmTitle'), message: t('merge.confirmMessage', { name: branch.name, count: current.modifications.length }), confirmLabel: t('merge.apply') });
            if (!confirmed || !alive.current) return;
            const applied = await librepm.branchMerge(projectId, branch.id);
            if (!alive.current) return;
            onUpdated(applied);
            await load();
        });
    }

    async function propose() {
        await perform('propose', async () => {
            await librepm.branchPropose(projectId, branch.id, { expectedImpact: impactLines(false).join('\n') });
            if (!alive.current) return;
            await Promise.all([onRefreshBranch(), onRequestsChanged(), load()]);
        });
    }

    const days = count => `${count > 0 ? '+' : ''}${t('merge.days', { count })}`;
    const show = (field, value, currency) => {
        if (value === null || value === undefined) return field === 'description' ? t('merge.emptyDescription') : '—';
        if (field === 'plannedStart' || field === 'plannedFinish') return new Date(value).toLocaleString(localeTag(), { dateStyle: 'medium', timeStyle: 'short' });
        if (field === 'deadline') return dayLabel(value);
        if (field === 'estimatedEffort') return t('merge.hours', { value: (value / 60).toLocaleString(localeTag(), { maximumFractionDigits: 2 }) });
        if (field === 'plannedAmount') return money(value, currency);
        return value;
    };

    /**
     * The impact as plain sentences, shown in the panel. The merge proposal carries only the schedule sentences:
     * the request is read by every project member, budget figures only by those allowed to read the budget.
     */
    function impactLines(withBudget = true) {
        const impact = comparison?.impact;
        if (!impact) return [];
        const schedule = impact.schedule;
        const out = [];
        if (schedule.endNow || schedule.endAfter) {
            out.push(t('merge.impactEnd', { now: dayLabel(schedule.endNow) || '—', after: dayLabel(schedule.endAfter) || '—', shift: days(schedule.endShiftDays ?? 0) }));
        }
        if (schedule.effortHoursNow !== schedule.effortHoursAfter) {
            out.push(t('merge.impactEffort', { now: schedule.effortHoursNow.toLocaleString(localeTag()), after: schedule.effortHoursAfter.toLocaleString(localeTag()) }));
        }
        for (const budget of withBudget ? impact.budget || [] : []) {
            out.push(t('merge.impactBudget', { name: budget.name, version: budget.version, now: money(budget.plannedNow, budget.currency), after: money(budget.plannedAfter, budget.currency) }));
        }
        return out;
    }

    const impact = impactLines();
    const cell = { whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' };
    return <section className="card mt-4" data-testid="branch-merge-panel" data-branch-id={branch.id} aria-labelledby="branch-merge-title">
        <div className="card-header d-flex justify-content-between align-items-center gap-3">
            <h3 id="branch-merge-title" className="h5 mb-0">{t('merge.previewTitle', { name: branch.name })}</h3>
            <button type="button" className="btn btn-outline-secondary btn-sm" disabled={!!busy || loading} onClick={() => load()}>{t('merge.refresh')}</button>
        </div>
        <div className="card-body">
            {merged && <p className={`alert ${branch.mergeVerified ? 'alert-success' : 'alert-warning'}`} role="status">{t(branch.mergeVerified ? 'merge.mergedReadOnly' : 'merge.legacyWarning')}</p>}
            {error && <div className="alert alert-danger" role="alert"><p className="fw-semibold mb-1">{t('merge.operationError')}</p><p className="mb-1">{error}</p><small>{t('merge.resolveConflicts')}</small></div>}
            {loading && <p role="status">{t('merge.loading')}</p>}
            {!loading && !modifications.length && <p role="status">{t('merge.noProposals')}</p>}
            {changes.map(({ modification, row, conflict, name }) => <article className="border rounded p-3 mb-3" key={modification.id} data-testid={`branch-change-${modification.id}`}>
                <div className="d-flex justify-content-between align-items-start gap-3 mb-2">
                    <div>
                        <h4 className="h6 mb-0">{name}</h4>
                        {modification.entityType === 'BUDGET_LINE' && row?.budgetName && <small className="text-body-secondary">{t('merge.lineOf', { name: row.budgetName, version: row.budgetVersion })}</small>}
                    </div>
                    {conflict && <span className="badge bg-warning text-dark">{t('merge.conflict')}</span>}
                </div>
                {row?.state === 'LOCKED' && <p className="text-danger">{t('merge.lineLocked')}</p>}
                {row?.state === 'MISSING' && <p className="text-danger">{t(modification.entityType === 'BUDGET_LINE' ? 'merge.lineMissing' : 'merge.taskMissing')}</p>}
                {row?.fields ? <div className="table-responsive"><table className="table table-sm mb-2">
                    <thead><tr><th scope="col">{t('merge.field')}</th><th scope="col">{t('merge.before')}</th><th scope="col">{t('merge.proposed')}</th><th scope="col">{t('merge.current')}</th></tr></thead>
                    <tbody>{row.fields.map(field => <tr key={field.field}>
                        <th scope="row">{t(FIELD_LABELS[field.field])}</th>
                        <td style={cell}>{show(field.field, field.before, row.currency)}</td>
                        <td style={cell}>{show(field.field, field.proposed, row.currency)}</td>
                        <td style={cell}>{show(field.field, field.current, row.currency)}</td>
                    </tr>)}</tbody>
                </table></div> : row?.state === 'UNSUPPORTED' && <details><summary>{t('merge.unsupported')}</summary><pre style={{ whiteSpace: 'pre-wrap', maxHeight: "15rem", overflow: 'auto' }}>{modification.oldValueJson}{'\n'}{modification.newValueJson}</pre></details>}
                {canEdit && requestOpen && <button type="button" className="btn btn-outline-danger btn-sm" disabled={!!busy || loading} onClick={() => removeProposal(modification, name)}>{t('merge.removeProposal')}</button>}
            </article>)}

            {canEdit && !requestOpen && <p className="small text-body-secondary">{t('merge.proposalsLocked')}</p>}

            {canEdit && requestOpen && <form onSubmit={addProposal} aria-label={t('merge.proposalForm')} className="border-top pt-3 mt-4">
                <h4 className="h6">{t('merge.proposalForm')}</h4>
                <p className="text-body-secondary small">{t('merge.proposalHelp')}</p>
                <div className="mb-3">
                    <label className="form-label" htmlFor="branch-proposal-task">{t('merge.task')}</label>
                    <select id="branch-proposal-task" className="form-select" value={draftBase?.task.id || ''} disabled={!!busy || loading} onChange={event => chooseTask(event.target.value)}>
                        <option value="">{t('merge.selectTask')}</option>
                        {tasks.map(task => <option key={task.id} value={task.id}>{task.title}{task.archived ? ` (${t('merge.archived')})` : ''}</option>)}
                    </select>
                </div>
                <div className="mb-3">
                    <label className="form-label" htmlFor="branch-proposal-title">{t('merge.taskTitle')}</label>
                    <input id="branch-proposal-title" className="form-control" required maxLength={500} value={draft.title} disabled={!draftBase || !!busy} onChange={edit('title')} />
                </div>
                <div className="mb-3">
                    <label className="form-label" htmlFor="branch-proposal-description">{t('merge.taskDescription')}</label>
                    <textarea id="branch-proposal-description" className="form-control" rows={3} maxLength={5000} value={draft.description} disabled={!draftBase || !!busy} onChange={edit('description')} />
                    <small className="text-body-secondary">{t('merge.clearDescriptionHelp')}</small>
                </div>
                <div className="row g-3 mb-3">
                    <div className="col-sm-6">
                        <label className="form-label" htmlFor="branch-proposal-start">{t('merge.taskStart')}</label>
                        <input id="branch-proposal-start" type="datetime-local" className="form-control" value={draft.plannedStart} disabled={!draftBase || !!busy} onChange={edit('plannedStart')} />
                    </div>
                    <div className="col-sm-6">
                        <label className="form-label" htmlFor="branch-proposal-finish">{t('merge.taskFinish')}</label>
                        <input id="branch-proposal-finish" type="datetime-local" className="form-control" value={draft.plannedFinish} disabled={!draftBase || !!busy} onChange={edit('plannedFinish')} />
                    </div>
                    <div className="col-sm-6">
                        <label className="form-label" htmlFor="branch-proposal-deadline">{t('merge.taskDeadline')}</label>
                        <input id="branch-proposal-deadline" type="date" className="form-control" value={draft.deadline} disabled={!draftBase || !!busy} onChange={edit('deadline')} />
                    </div>
                    <div className="col-sm-6">
                        <label className="form-label" htmlFor="branch-proposal-estimate">{t('merge.taskEstimate')}</label>
                        <input id="branch-proposal-estimate" type="number" min="0" step="0.25" inputMode="decimal" className="form-control" value={draft.estimate} disabled={!draftBase || !!busy} onChange={edit('estimate')} />
                    </div>
                </div>
                <button type="submit" className="btn btn-outline-primary" disabled={!!busy || loading || !draftBase || !hasDraft || !valid}>{t(busy === 'proposal' ? 'merge.savingProposal' : 'merge.addProposal')}</button>
                <button type="button" className="btn btn-outline-secondary ms-2" disabled={!!busy || !draftBase} onClick={() => chooseTask('')}>{t('merge.discardDraft')}</button>
            </form>}

            {canEdit && requestOpen && budgetLines.length > 0 && <form onSubmit={addBudgetProposal} aria-label={t('merge.budgetForm')} className="border-top pt-3 mt-4">
                <h4 className="h6">{t('merge.budgetForm')}</h4>
                <p className="text-body-secondary small">{t('merge.budgetHelp')}</p>
                <div className="row g-3 mb-3">
                    <div className="col-sm-7">
                        <label className="form-label" htmlFor="branch-proposal-line">{t('merge.budgetLine')}</label>
                        <select id="branch-proposal-line" className="form-select" value={lineId} disabled={!!busy || loading} onChange={event => { setLineId(event.target.value); setAmount(''); }}>
                            <option value="">{t('merge.selectLine')}</option>
                            {budgetLines.map(item => <option key={item.id} value={item.id}>{t('merge.lineOption', { line: item.name, name: item.budgetName, version: item.budgetVersion, amount: money(item.plannedAmount, item.currency) })}</option>)}
                        </select>
                    </div>
                    <div className="col-sm-5">
                        <label className="form-label" htmlFor="branch-proposal-amount">{t('merge.lineAmount')}</label>
                        <input id="branch-proposal-amount" type="number" min="0" step="0.01" inputMode="decimal" className="form-control" value={amount} disabled={!line || !!busy} onChange={event => setAmount(event.target.value)} />
                    </div>
                </div>
                <button type="submit" className="btn btn-outline-primary" disabled={!!busy || loading || !budgetDraft}>{t(busy === 'proposal' ? 'merge.savingProposal' : 'merge.addProposal')}</button>
            </form>}

            {modifications.length > 0 && comparison && <section className="border-top pt-3 mt-4" aria-labelledby="branch-impact-title">
                <h4 id="branch-impact-title" className="h6">{t('merge.impactTitle')}</h4>
                {impact.length ? <ul className="small mb-3">{impact.map(text => <li key={text}>{text}</li>)}</ul> : <p className="small text-body-secondary">{t('merge.noImpact')}</p>}
                {baselines.length > 0 && <div className="mb-2" style={{ maxWidth: '24rem' }}>
                    <label className="form-label small" htmlFor="branch-baseline">{t('merge.baseline')}</label>
                    <select id="branch-baseline" className="form-select form-select-sm" value={baselineId} disabled={!!busy || loading} onChange={event => setBaselineId(event.target.value)}>
                        <option value="">{t('merge.noBaseline')}</option>
                        {baselines.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
                    </select>
                </div>}
                {comparison.baseline && (comparison.baseline.tasks.length ? <div className="table-responsive"><table className="table table-sm small mb-0">
                    <caption className="visually-hidden">{t('merge.baselineCaption', { name: comparison.baseline.name })}</caption>
                    <thead><tr><th scope="col">{t('merge.task')}</th><th scope="col">{t('merge.baselineFinish')}</th><th scope="col">{t('merge.proposedFinish')}</th><th scope="col">{t('merge.variance')}</th></tr></thead>
                    <tbody>{comparison.baseline.tasks.map(item => <tr key={item.taskId}>
                        <th scope="row">{item.title}</th>
                        <td>{show('plannedFinish', item.baselineFinish)}</td>
                        <td>{show('plannedFinish', item.proposedFinish)}</td>
                        <td>{item.finishVarianceDays == null ? '—' : days(item.finishVarianceDays)}</td>
                    </tr>)}</tbody>
                </table></div> : <p className="small text-body-secondary mb-0">{t('merge.baselineNone')}</p>)}
            </section>}

            {!merged && <div className="border-top mt-4 pt-3">
                {branch.changeRequestId
                    ? <p className="small mb-2">{t('merge.linkedRequest', { title: branch.changeRequestTitle, status: t(`changeControl.crStatus.${branch.changeRequestStatus}`) })}</p>
                    : <p className="small text-body-secondary mb-2">{t('merge.noRequest')}</p>}
                {canEdit && requestOpen && modifications.length > 0 && <button type="button" className="btn btn-outline-primary mb-3" disabled={!!busy || loading || hasDraft || changes.some(change => change.conflict)} onClick={propose}>{t(busy === 'propose' ? 'merge.proposing' : 'merge.propose')}</button>}
                <p className="text-body-secondary small">{t('merge.supportedScope')}</p>
                <button type="button" className="btn btn-primary" disabled={!!busy || loading || hasDraft || !branch.canMerge || !changes.length || changes.some(change => change.conflict) || blockers.includes('REQUEST_NOT_APPROVED') || blockers.includes('BUDGET_ROLE')} onClick={merge}>{t(busy === 'merge' ? 'merge.applying' : 'merge.apply')}</button>
                {hasDraft && <p className="small text-body-secondary mt-2 mb-0">{t('merge.unsavedDraft')}</p>}
                {!branch.canMerge && <p className="small text-body-secondary mt-2 mb-0">{t('merge.permissionHelp')}</p>}
                {branch.canMerge && blockers.includes('REQUEST_NOT_APPROVED') && <p className="small text-body-secondary mt-2 mb-0">{t('merge.blockRequest')}</p>}
                {branch.canMerge && blockers.includes('BUDGET_ROLE') && <p className="small text-body-secondary mt-2 mb-0">{t('merge.blockBudget')}</p>}
            </div>}
        </div>
    </section>;
}

import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { librepm } from '@api/librepm.js';
import { toast } from 'react-toastify';
import { localeTag } from "../utils/format.js";

/**
 * "Complete the data": cases an upgrade could not settle alone, one at a time.
 * Left: the data as it was. Right: the proposed destination, which the user can change.
 * Same flow as AssociaGo (suite data review contract).
 */
export default function DataReviewPage({ shell }) {
    const { t } = useTranslation();
    const [open, setOpen] = useState([]);
    const [resolved, setResolved] = useState([]);
    const [loading, setLoading] = useState(true);
    const [failed, setFailed] = useState(false);
    const [started, setStarted] = useState(false);
    const [index, setIndex] = useState(0);
    const [busy, setBusy] = useState(false);
    const caseHeading = useRef(null);
    const doneMessage = useRef(null);

    useEffect(() => {
        shell?.setTitle?.(t('Complete the data'));
        shell?.setHeaderActions?.(null);
        return () => shell?.setHeaderActions?.(null);
    }, [shell, t]);

    const setDataReviewOpen = shell?.setDataReviewOpen;
    // The first load shows a spinner; later refreshes keep the page in place so focus is not lost.
    const load = useCallback(async ({ silent = false } = {}) => {
        if (!silent) setLoading(true);
        try {
            const [openItems, resolvedItems] = await Promise.all([
                librepm.dataReviewList('OPEN'), librepm.dataReviewList('RESOLVED')]);
            setOpen(openItems || []);
            setResolved((resolvedItems || []).slice().reverse());
            setFailed(false);
            setDataReviewOpen?.((openItems || []).length);
        } catch {
            setFailed(true);
        } finally {
            setLoading(false);
        }
    }, [setDataReviewOpen]);

    useEffect(() => { load(); }, [load]);

    const position = Math.min(index, Math.max(open.length - 1, 0));
    const current = started ? open[position] : undefined;

    // Move focus to the case shown, and to the closing message when the last case is done.
    useEffect(() => {
        if (!started) return;
        if (current) caseHeading.current?.focus();
        else doneMessage.current?.focus();
    }, [started, current?.id]); // eslint-disable-line react-hooks/exhaustive-deps

    const later = () => setIndex((i) => (open.length ? (i + 1) % open.length : 0));
    const typeLabel = (item) => (item.kind === SUITE_PROPOSAL ? t('Reference of AssociaGo')
        : { sponsor: t('Sponsor'), donor: t('Donor') }[item.entityType] || t('Data to check'));
    const resolutionLabel = (item) => ({ CONFIRM: t('Confirmed'), REASSIGN: t('Moved'), LINK: t('Linked'), REFERENCE: t('Kept as a reference') }[item.resolution?.action] || '');
    const fromUpdate = open.some((item) => item.kind !== SUITE_PROPOSAL);
    const fromSuite = open.some((item) => item.kind === SUITE_PROPOSAL);

    if (loading) {
        return (
            <div className="container-fluid p-4 text-center" aria-busy="true">
                <div className="spinner-border text-primary" role="status">
                    <span className="visually-hidden">{t('Loading...')}</span>
                </div>
            </div>
        );
    }

    if (failed) {
        return (
            <div className="container-fluid p-4">
                <div className="alert alert-danger d-flex flex-wrap align-items-center gap-3" role="alert">
                    <span className="flex-grow-1">{t('The cases to review could not be loaded')}</span>
                    <button type="button" className="btn btn-outline-danger btn-sm" onClick={() => load()}>{t('Try again')}</button>
                </div>
            </div>
        );
    }

    const total = open.length + resolved.length;
    return (
        <div className="container-fluid p-4" data-testid="data-review">
            {open.length === 0 ? (
                <div className="text-center py-5" role="status" tabIndex={-1} ref={doneMessage}>
                    <i className="bi bi-check-circle text-success fs-1" aria-hidden="true"></i>
                    <p className="mt-3 mb-0">{t('Nothing to complete: all your data is in place.')}</p>
                </div>
            ) : !started ? (
                <section className="card shadow-sm" aria-labelledby="data-review-banner">
                    <div className="card-body d-flex flex-wrap align-items-center gap-3">
                        <i className="bi bi-clipboard-check text-primary fs-3" aria-hidden="true"></i>
                        <div className="flex-grow-1">
                            <h2 id="data-review-banner" className="h5 mb-1">
                                {t('{{count}} cases need your confirmation', { count: open.length })}
                            </h2>
                            {fromUpdate && (
                                <p className="mb-0 text-body-secondary">
                                    {t('The update kept all your data. For these cases LibrePM had to choose where to put it: check the choice or change it.')}
                                </p>
                            )}
                            {fromSuite && (
                                <p className="mb-0 text-body-secondary">
                                    {t('The adoption with AssociaGo proposes links between its records and yours: link each one, or keep it as a reference.')}
                                </p>
                            )}
                        </div>
                        <button type="button" className="btn btn-primary" onClick={() => { setIndex(0); setStarted(true); }}>
                            {t('Begin review')}
                        </button>
                    </div>
                </section>
            ) : current && (
                <ReviewCase key={current.id} item={current} projects={shell?.projects || []} busy={busy}
                            position={position} count={open.length} total={total} headingRef={caseHeading}
                            typeLabel={typeLabel} canSkip={open.length > 1} onLater={later}
                            onResolve={async (body) => {
                                setBusy(true);
                                try {
                                    await librepm.dataReviewResolve(current.id, body);
                                    toast.success(t('Case resolved'));
                                    await load({ silent: true });
                                } catch (error) {
                                    toast.error({
                                        403: t('You cannot change this project.'),
                                        404: t('This case is no longer available.'),
                                        409: t('This case has already been resolved.')
                                    }[error?.status] || t('The case could not be resolved'));
                                    if (error?.status === 404 || error?.status === 409) await load({ silent: true });
                                } finally {
                                    setBusy(false);
                                }
                            }} />
            )}

            {resolved.length > 0 && (
                <section className="mt-4" aria-labelledby="data-review-history">
                    <h2 id="data-review-history" className="h6">
                        {t('Resolved cases')} <span className="text-body-secondary fw-normal">
                            {t('{{resolved}} of {{total}}', { resolved: resolved.length, total })}</span>
                    </h2>
                    <ul className="list-group">
                        {resolved.map((item) => (
                            <li key={item.id} className="list-group-item d-flex flex-wrap justify-content-between gap-2">
                                <span>{typeLabel(item)} · {item.label || '—'} · {resolutionLabel(item)}
                                    {item.resolution?.projectId ? ` · ${item.projectName || ''}` : ''}
                                    {item.resolution?.targetId && item.targetName ? ` · ${item.targetName}` : ''}</span>
                                <span className="text-body-secondary small">
                                    {item.resolvedAt ? new Date(item.resolvedAt).toLocaleString(localeTag()) : ''}
                                </span>
                            </li>
                        ))}
                    </ul>
                </section>
            )}
        </div>
    );
}

const SUITE_PROPOSAL = 'SUITE_LINK_PROPOSAL';

/** A case shown one at a time: its title, where it stands in the queue and the body of its kind. */
function ReviewCase({ item, projects, busy, position, count, total, headingRef, typeLabel, canSkip, onLater, onResolve }) {
    const { t } = useTranslation();
    const done = total - count;
    const title = item.kind === 'PROJECT_ASSIGNED_BY_DEFAULT' ? t('Project chosen automatically during the update')
        : item.kind === SUITE_PROPOSAL ? t('Link proposed by the adoption with AssociaGo') : t('Data to check');

    return (
        <section className="card shadow-sm" aria-labelledby="data-review-case">
            <div className="card-header">
                <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
                    <h2 id="data-review-case" className="h6 mb-0" tabIndex={-1} ref={headingRef}>{title}</h2>
                    <span className="text-body-secondary small" aria-live="polite">
                        {t('Case {{current}} of {{total}}', { current: position + 1, total: count })}
                    </span>
                </div>
                <div className="progress mt-2" style={{ height: '0.375rem' }} role="progressbar"
                     aria-label={t('Cases resolved')} aria-valuemin={0} aria-valuemax={total} aria-valuenow={done}>
                    <div className="progress-bar" style={{ width: `${total ? (done / total) * 100 : 0}%` }}></div>
                </div>
            </div>
            {item.kind === SUITE_PROPOSAL
                ? <SuiteProposal item={item} busy={busy} canSkip={canSkip} onLater={onLater} onResolve={onResolve} />
                : <MovedData item={item} projects={projects} busy={busy} typeLabel={typeLabel} canSkip={canSkip} onLater={onLater} onResolve={onResolve} />}
        </section>
    );
}

function LaterButton({ busy, canSkip, onLater }) {
    const { t } = useTranslation();
    return (
        <button type="button" className="btn btn-outline-secondary" disabled={busy || !canSkip} onClick={onLater}>
            {t('Later')}
        </button>
    );
}

/** A reference of AssociaGo and the project or person it may be linked to: the match by name is preselected. */
function SuiteProposal({ item, busy, canSkip, onLater, onResolve }) {
    const { t } = useTranslation();
    const [target, setTarget] = useState(item.relatedId || '');
    const ref = item.suiteLink || {};
    const people = item.target === 'PERSON';
    const choices = item.choices || [];

    return (
        <>
            <div className="card-body">
                <div className="row g-4">
                    <div className="col-md-6">
                        <h3 className="h6 text-body-secondary">{t('In AssociaGo')}</h3>
                        <dl className="mb-0">
                            <dt>{t('Kind')}</dt><dd>{ref.type || '—'}</dd>
                            <dt>{t('Name')}</dt><dd data-testid="data-review-name">{item.label || '—'}</dd>
                            {ref.code && <><dt>{t('Code')}</dt><dd className="font-monospace">{ref.code}</dd></>}
                            {ref.state && <><dt>{t('State')}</dt><dd>{ref.state}</dd></>}
                        </dl>
                    </div>
                    <div className="col-md-6">
                        <h3 className="h6 text-body-secondary">{t('In LibrePM')}</h3>
                        <label htmlFor="data-review-link" className="form-label">{people ? t('Person') : t('Project')}</label>
                        <select id="data-review-link" className="form-select" value={target} aria-describedby="data-review-link-hint"
                                disabled={!item.canResolve || busy} onChange={(e) => setTarget(e.target.value)}>
                            <option value="">{t('Choose…')}</option>
                            {choices.map((choice) => <option key={choice.id} value={choice.id}>{choice.name}</option>)}
                        </select>
                        <p className="form-text mb-0" id="data-review-link-hint">
                            {item.relatedId ? t('Proposed by name: {{name}}', { name: item.targetName || '—' }) : t('No single match by name: choose one, or keep it as a reference.')}
                        </p>
                    </div>
                </div>
            </div>
            <div className="card-footer d-flex flex-wrap gap-2 align-items-center">
                <button type="button" className="btn btn-primary" disabled={!item.canResolve || busy || !target}
                        onClick={() => onResolve({ action: 'LINK', targetId: target })}>
                    {t('Link')}
                </button>
                <button type="button" className="btn btn-outline-primary" disabled={!item.canResolve || busy}
                        onClick={() => onResolve({ action: 'REFERENCE' })}>
                    {t('Keep as a reference')}
                </button>
                <LaterButton busy={busy} canSkip={canSkip} onLater={onLater} />
            </div>
        </>
    );
}

/** Data an update placed in a project: confirm it there or move it. */
function MovedData({ item, projects, busy, typeLabel, canSkip, onLater, onResolve }) {
    const { t } = useTranslation();
    const proposed = item.suggestion?.projectId || item.projectId || '';
    const [target, setTarget] = useState(proposed);
    const options = projects.some((p) => p.id === item.projectId)
        ? projects : [{ id: item.projectId, name: item.projectName || item.projectId }, ...projects];
    const moving = Boolean(target && target !== item.projectId);

    return (
        <>
            <div className="card-body">
                <div className="row g-4">
                    <div className="col-md-6">
                        <h3 className="h6 text-body-secondary">{t('Data before the update')}</h3>
                        <dl className="mb-0">
                            <dt>{t('Type')}</dt><dd>{typeLabel(item)}</dd>
                            <dt>{t('Name')}</dt><dd data-testid="data-review-name">{item.label || '—'}</dd>
                            {item.kind === 'PROJECT_ASSIGNED_BY_DEFAULT' && (
                                <><dt>{t('Project')}</dt><dd>{t('None: it was not used in any project')}</dd></>
                            )}
                        </dl>
                    </div>
                    <div className="col-md-6">
                        <h3 className="h6 text-body-secondary">{t('Where it goes')}</h3>
                        <label htmlFor="data-review-target" className="form-label">{t('Project')}</label>
                        <select id="data-review-target" className="form-select" value={target}
                                disabled={!item.canResolve || busy} onChange={(e) => setTarget(e.target.value)}>
                            {options.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
                        </select>
                        <p className="form-text mb-0">{t('Proposed: {{project}}', { project: item.projectName || '—' })}</p>
                        {!item.canResolve && (
                            <p className="text-body-secondary small mt-2 mb-0">
                                {t('Only people who can edit this project can resolve this case.')}
                            </p>
                        )}
                    </div>
                </div>
            </div>
            <div className="card-footer d-flex flex-wrap gap-2 align-items-center">
                <button type="button" className="btn btn-primary" disabled={!item.canResolve || busy}
                        onClick={() => onResolve(moving ? { action: 'REASSIGN', projectId: target } : { action: 'CONFIRM' })}>
                    {moving ? t('Move here') : t('Confirm')}
                </button>
                <LaterButton busy={busy} canSkip={canSkip} onLater={onLater} />
            </div>
        </>
    );
}

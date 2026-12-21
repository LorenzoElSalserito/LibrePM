import { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { librepm } from '@api/librepm.js';
import { toast } from 'react-toastify';
import { dayLabel, localeTag } from '../utils/format.js';
import { labelled } from "../utils/format.js";

function parse(state) {
    try {
        const value = JSON.parse(state);
        return value && typeof value === 'object' && !Array.isArray(value) ? value : null;
    } catch { return null; }
}

const LABELS = {
    title: 'Title', description: 'Description', plannedStart: 'merge.fieldPlannedStart', plannedFinish: 'merge.fieldPlannedFinish',
    deadline: 'merge.fieldDeadline', estimatedEffort: 'merge.fieldEstimate'
};

const text = (field, value) => {
    if (value === null || value === undefined) return '—';
    if ((field === 'plannedStart' || field === 'plannedFinish') && typeof value === 'string') return new Date(value).toLocaleString(localeTag(), { dateStyle: 'medium', timeStyle: 'short' });
    if (field === 'deadline' && typeof value === 'string') return dayLabel(value);
    return typeof value === 'object' ? JSON.stringify(value) : String(value);
};

/**
 * Recorded conflicts between two versions of a record: the two versions side by side, field by field, and the choice
 * of which one stays. The other version is written back only for tasks; for any other record the current one is kept.
 */
export default function ConflictReviewPage({ shell }) {
    const { t } = useTranslation();
    const [conflicts, setConflicts] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [selectedId, setSelectedId] = useState(null);
    const [busy, setBusy] = useState(false);

    useEffect(() => {
        shell?.setTitle?.(t("Conflict Review"));
        shell?.setHeaderActions?.(null);
        return () => shell?.setHeaderActions?.(null);
    }, [shell, t]);

    const loadConflicts = useCallback(async () => {
        setLoading(true);
        setError('');
        try {
            setConflicts(await librepm.syncConflictsList() || []);
        } catch (failure) {
            setError(failure.message);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => { loadConflicts(); }, [loadConflicts]);

    const selected = conflicts.find(conflict => conflict.id === selectedId);

    async function resolve(resolution) {
        setBusy(true);
        try {
            await librepm.syncConflictResolve(selected.id, { resolution });
            toast.success(t("Conflict resolved"));
            setSelectedId(null);
            await loadConflicts();
        } catch (failure) {
            toast.error(labelled(t("Error resolving conflict"), failure.message));
        } finally {
            setBusy(false);
        }
    }

    if (loading) {
        return <div className="container-fluid p-4 text-center" role="status">
            <div className="spinner-border text-primary" aria-hidden="true"></div>
            <span className="visually-hidden">{t('conflicts.loading')}</span>
        </div>;
    }

    const local = parse(selected?.localState);
    const remote = parse(selected?.remoteState);
    const fields = local && remote ? [...new Set([...Object.keys(local), ...Object.keys(remote)])].sort() : [];
    return <div className="container-fluid p-4">
        <h2 className="h4 mb-4">
            <i className="bi bi-arrow-left-right me-2" aria-hidden="true"></i>
            {t("Conflict Review")}
            {conflicts.length > 0 && <span className="badge bg-warning text-dark ms-2">{conflicts.length}</span>}
        </h2>
        {error && <div className="alert alert-danger" role="alert">{error}
            <button type="button" className="btn btn-outline-danger btn-sm ms-3" onClick={loadConflicts}>{t('Retry')}</button></div>}

        {!error && conflicts.length === 0 ? <div className="text-center py-5">
            <i className="bi bi-check-circle text-success" style={{ fontSize: '3rem' }} aria-hidden="true"></i>
            <p className="text-body-secondary mt-3">{t("No pending conflicts")}</p>
        </div> : <div className="row g-3">
            <div className="col-md-4">
                <div className="list-group">
                    {conflicts.map(conflict => <button type="button" key={conflict.id} aria-pressed={selectedId === conflict.id}
                        className={`list-group-item list-group-item-action ${selectedId === conflict.id ? 'active' : ''}`}
                        onClick={() => setSelectedId(conflict.id)}>
                        <span className="d-flex justify-content-between gap-2">
                            <strong>{t(`conflicts.type.${conflict.entityType.toUpperCase()}`, { defaultValue: conflict.entityType })}</strong>
                            <small>{conflict.detectedAt ? new Date(conflict.detectedAt).toLocaleString(localeTag(), { dateStyle: 'short', timeStyle: 'short' }) : ''}</small>
                        </span>
                        <small className="d-block text-truncate">{parse(conflict.localState)?.title || conflict.entityId}</small>
                    </button>)}
                </div>
            </div>

            <div className="col-md-8">
                {selected ? <section className="card" aria-labelledby="conflict-title" data-testid={`conflict-${selected.id}`}>
                    <div className="card-header">
                        <h3 id="conflict-title" className="h6 mb-0">{t(`conflicts.type.${selected.entityType.toUpperCase()}`, { defaultValue: selected.entityType })}</h3>
                    </div>
                    <div className="card-body">
                        {fields.length ? <div className="table-responsive"><table className="table table-sm">
                            <thead><tr><th scope="col">{t('merge.field')}</th><th scope="col">{t("Local Version")}</th><th scope="col">{t("Remote Version")}</th></tr></thead>
                            <tbody>{fields.map(field => <tr key={field} className={JSON.stringify(local[field]) !== JSON.stringify(remote[field]) ? 'table-warning' : undefined}>
                                <th scope="row">{LABELS[field] ? t(LABELS[field]) : field}</th>
                                <td style={{ overflowWrap: 'anywhere' }}>{text(field, local[field])}</td>
                                <td style={{ overflowWrap: 'anywhere' }}>{text(field, remote[field])}</td>
                            </tr>)}</tbody>
                        </table></div> : <div className="row g-3">
                            <div className="col-md-6"><h4 className="h6">{t("Local Version")}</h4><pre className="bg-body-tertiary p-3 rounded small" style={{ maxHeight: "18.75rem", overflow: 'auto' }}>{selected.localState}</pre></div>
                            <div className="col-md-6"><h4 className="h6">{t("Remote Version")}</h4><pre className="bg-body-tertiary p-3 rounded small" style={{ maxHeight: "18.75rem", overflow: 'auto' }}>{selected.remoteState}</pre></div>
                        </div>}
                        <p className="small text-body-secondary mb-0">{t(selected.writable ? 'conflicts.writeBackHelp' : 'conflicts.onlyCurrent')}</p>
                    </div>
                    <div className="card-footer d-flex flex-wrap gap-2">
                        {selected.writable && <button type="button" className="btn btn-primary" disabled={busy} onClick={() => resolve('LOCAL')}>
                            <i className="bi bi-check-lg me-1" aria-hidden="true"></i>{t("Keep Local")}
                        </button>}
                        <button type="button" className={`btn ${selected.writable ? 'btn-outline-secondary' : 'btn-primary'}`} disabled={busy} onClick={() => resolve('REMOTE')}>
                            <i className="bi bi-cloud-check me-1" aria-hidden="true"></i>{t("Accept Remote")}
                        </button>
                    </div>
                </section> : <div className="text-center text-body-secondary py-5">
                    <i className="bi bi-hand-index" style={{ fontSize: '2rem' }} aria-hidden="true"></i>
                    <p className="mt-2">{t("Select a conflict to review")}</p>
                </div>}
            </div>
        </div>}
    </div>;
}

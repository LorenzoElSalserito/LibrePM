import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { toast } from 'react-toastify';
import { librepm } from '@api/librepm.js';
import { useModal } from './useModal.js';
import { labelled } from '../utils/format.js';

/** The code a refused full backup (or a backup that cannot be written) names, as the person reads it. */
const BACKUP_ERRORS = {
    BACKUP_CHECKSUM: 'A file of the backup differs from its fingerprint: the backup is damaged or was changed. Nothing was restored.',
    BACKUP_MISSING_FILE: 'The backup is incomplete: a file it lists is missing. Nothing was restored.',
    BACKUP_EXTRA_FILE: 'The backup contains a file it does not list: it was changed. Nothing was restored.',
    BACKUP_NEWER: 'The backup was created by a newer LibrePM version. Update LibrePM first.',
    BACKUP_DATABASE: 'The database in the backup is not a LibrePM database this version can open. Nothing was restored.',
    BACKUP_NO_SPACE: 'There is not enough free space on the disk to check the backup. Nothing was restored.',
    BACKUP_ASSET_NAME: 'A file in the attachments folder has a name a backup cannot hold. No backup was saved.',
};

/**
 * Shared export/import logic for Settings, Integrations and the profile menu.
 *
 * Every action reports progress (busy key), success and failure. Database restores ask for
 * confirmation, then — on desktop — wait for the backend restart and reload the app.
 */
export function useDataTransfer() {
    const { t } = useTranslation();
    const modal = useModal();
    const [busy, setBusy] = useState(null);
    const [caps, setCaps] = useState({ loading: true, fileTransferSupported: false, engine: null });
    const busyRef = useRef(false);

    useEffect(() => {
        let alive = true;
        librepm.transferCapabilities()
            .then((c) => { if (alive) setCaps({ loading: false, ...c }); })
            .catch(() => { if (alive) setCaps({ loading: false, fileTransferSupported: false, engine: 'unknown' }); });
        return () => { alive = false; };
    }, []);

    const describeError = useCallback((e) => {
        const code = e?.data?.code || e?.data?.error;
        const message = e?.message || String(e);
        const backup = [code, e?.data?.message, message].find((value) => /^BACKUP_[A-Z_]+$/.test(value || ''));
        if (backup) return BACKUP_ERRORS[backup] ? t(BACKUP_ERRORS[backup]) : t('The file is not a LibrePM full backup.');
        if (code === 'FILE_TRANSFER_UNSUPPORTED') return t('Database file backups are not available with the shared database.');
        if (code === 'BUSY') return t('Another export or import is already running.');
        if (/Decryption failed|wrong passphrase/i.test(message)) return t('Wrong passphrase or damaged backup file.');
        if (/not a SQLite|not a LibrePM database|cannot be read as a LibrePM/i.test(message)) return t('The selected file is not a LibrePM database.');
        if (/newer LibrePM version/i.test(message)) return t('The file was created by a newer LibrePM version. Update LibrePM first.');
        if (/encrypted database backup/i.test(message)) return t('This is an encrypted backup: use Import encrypted backup in Settings.');
        return message;
    }, [t]);

    const run = useCallback(async (key, action, onSuccess, errorTitle) => {
        if (busyRef.current) {
            toast.info(t('Another export or import is already running.'));
            return null;
        }
        busyRef.current = true;
        setBusy(key);
        let reloading = false;
        try {
            const result = await action();
            if (result?.canceled) return result;
            onSuccess?.(result);
            reloading = result?.restarted === true;
            return result;
        } catch (e) {
            console.error(`[DataTransfer] ${key} failed`, e);
            toast.error(labelled(errorTitle, describeError(e)));
            return null;
        } finally {
            if (!reloading) {
                busyRef.current = false;
                setBusy(null);
            }
        }
    }, [t, describeError]);

    const savedTo = useCallback((result) => (result?.filePath ? ` ${t('Saved to {{path}}', { path: result.filePath })}` : ''), [t]);

    const afterRestore = useCallback((result) => {
        if (result?.restarted) {
            toast.success(t('Database restored. Reloading LibrePM...'));
            window.location.reload();
        } else {
            toast.success(t('Import accepted: restart the LibrePM backend to apply it. A backup of the current database is kept.'));
        }
    }, [t]);

    const confirmRestore = useCallback(() => modal.confirm({
        title: t('Restore database'),
        message: t('Restoring replaces ALL current data with the content of the file. A backup copy of the current database is saved first and LibrePM restarts the backend. Continue?'),
        confirmLabel: t('Restore'),
    }), [modal, t]);

    const exportJson = useCallback(() => run('exportJson', librepm.transferExportJson, (r) => {
        const s = r?.summary;
        const counts = s ? ` ${t('{{projects}} projects, {{tasks}} tasks.', { projects: s.projects ?? 0, tasks: s.tasks ?? 0 })}` : '';
        toast.success(`${t('JSON export completed.')}${counts}${savedTo(r)}`);
    }, t('Export error')), [run, t, savedTo]);

    const importJson = useCallback(() => run('importJson', librepm.transferImportJson, (r) => {
        const s = r?.summary || {};
        toast.success(t('Import completed: {{projects}} projects and {{tasks}} tasks added.', { projects: s.projects ?? 0, tasks: s.tasks ?? 0 }));
        (s.warnings || []).forEach((w) => toast.warn(w));
        setTimeout(() => window.location.reload(), 1500);
    }, t('Import error')), [run, t]);

    const exportCsv = useCallback((projectId) => run('exportCsv', () => librepm.transferExportCsv(projectId), (r) => {
        toast.success(`${t('CSV export completed: {{tasks}} tasks.', { tasks: r?.summary?.tasks ?? 0 })}${savedTo(r)}`);
    }, t('Export error')), [run, t, savedTo]);

    const importCsv = useCallback((projectId) => run('importCsv', () => librepm.transferImportCsv(projectId), (r) => {
        toast.success(t('{{tasks}} tasks imported from CSV.', { tasks: r?.summary?.tasks ?? 0 }));
        if (r?.summary?.warnings) toast.warn(r.summary.warnings);
        setTimeout(() => window.location.reload(), 1500);
    }, t('Import error')), [run, t]);

    const exportDb = useCallback(() => run('exportDb', librepm.transferExportDb, (r) => {
        toast.success(`${t('Database exported.')}${savedTo(r)}`);
    }, t('Export error')), [run, t, savedTo]);

    const importDb = useCallback(async () => {
        if (!(await confirmRestore())) return null;
        return run('importDb', librepm.transferImportDb, afterRestore, t('Import error'));
    }, [run, t, confirmRestore, afterRestore]);

    const exportBackup = useCallback(() => run('exportBackup', librepm.transferExportBackup, (r) => {
        toast.success(`${t('Full backup saved: database and attachments, with the fingerprint of every file.')}${savedTo(r)}`);
    }, t('Export error')), [run, t, savedTo]);

    const restoreBackup = useCallback(async () => {
        const confirmed = await modal.confirm({
            title: t('Restore a full backup'),
            message: t('Restoring replaces ALL current data and attachments with those of the backup. Every file is checked first; the current database and attachments are set aside and LibrePM restarts the backend. Continue?'),
            confirmLabel: t('Restore'),
        });
        if (!confirmed) return null;
        return run('restoreBackup', librepm.transferRestoreBackup, (r) => {
            toast.info(t('Backup checked: every file matches its fingerprint. Files: {{files}}.', { files: r?.summary?.files ?? 0 }));
            afterRestore(r);
        }, t('Import error'));
    }, [run, t, modal, afterRestore]);

    const exportEncrypted = useCallback((passphrase) => {
        if (!passphrase || passphrase.length < 4) {
            toast.error(t('Passphrase must be at least 4 characters'));
            return null;
        }
        return run('exportEncrypted', () => librepm.transferExportEncrypted(passphrase), (r) => {
            toast.success(`${t('Encrypted export completed')}.${savedTo(r)}`);
        }, t('Export error'));
    }, [run, t, savedTo]);

    const importEncrypted = useCallback(async (passphrase) => {
        if (!passphrase) {
            toast.error(t('Enter the passphrase used for the encrypted export.'));
            return null;
        }
        if (!(await confirmRestore())) return null;
        return run('importEncrypted', () => librepm.transferImportEncrypted(passphrase), afterRestore, t('Import error'));
    }, [run, t, confirmRestore, afterRestore]);

    return {
        busy,
        caps,
        restoring: busy === 'importDb' || busy === 'importEncrypted' || busy === 'restoreBackup',
        exportJson,
        importJson,
        exportCsv,
        importCsv,
        exportDb,
        importDb,
        exportEncrypted,
        importEncrypted,
        exportBackup,
        restoreBackup,
    };
}

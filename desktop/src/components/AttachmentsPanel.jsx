import { useCallback, useEffect, useRef, useState } from "react";
import { useDropzone } from "react-dropzone";
import { toast } from "react-toastify";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import "./AttachmentsPanel.css";
import { localeTag, labelled } from "../utils/format.js";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";

/** Must match librepm.assets.max-file-size on the backend. */
export const MAX_ATTACHMENT_BYTES = 50 * 1024 * 1024;

function formatSize(bytes) {
    if (bytes == null) return "";
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function fileIcon(mimeType = "") {
    if (mimeType.startsWith("image/")) return "bi-file-earmark-image";
    if (mimeType.includes("pdf")) return "bi-file-earmark-pdf";
    if (mimeType.includes("sheet") || mimeType.includes("excel") || mimeType.includes("csv")) return "bi-file-earmark-spreadsheet";
    if (mimeType.includes("word") || mimeType.includes("document")) return "bi-file-earmark-richtext";
    if (mimeType.includes("zip")) return "bi-file-earmark-zip";
    if (mimeType.startsWith("text/")) return "bi-file-earmark-text";
    return "bi-file-earmark";
}

/**
 * Files shared with the members of a project, or of one of its tasks.
 * Files travel through the database, so attachments uploaded on another PC
 * are listed and can be opened here.
 */
export default function AttachmentsPanel({ projectId = null, taskId = null, title = null, onBusyChange, onPendingChange }) {
    const { t } = useTranslation();
    const [items, setItems] = useState([]);
    const [loading, setLoading] = useState(false);
    const [uploading, setUploading] = useState(false);
    const [pendingUploads, setPendingUploads] = useState([]);
    const uploadingRef = useRef(false);
    const loadSequence = useRef(0);
    const scope = `${projectId || ""}:${taskId || ""}`;
    const currentScope = useRef(scope);
    currentScope.current = scope;
    const pending = pendingUploads.filter(entry => entry.scope === scope);
    const failedUploads = pending.filter(entry => entry.error);
    const [busyId, setBusyId] = useState(null);
    const [confirmId, setConfirmId] = useState(null);
    const [loadError, setLoadError] = useState(false);
    const currentUserId = librepm.getCurrentUser();
    const enabled = Boolean(taskId || projectId);
    // Who only reads the project downloads files but adds or deletes none, not even their own (the server refuses).
    const can = useProjectPermissions(projectId, currentUserId);
    const canWrite = can(taskId ? "TASK_WRITE" : "PROJECT_WRITE");

    const load = useCallback(async () => {
        if (scope !== currentScope.current) return;
        const sequence = ++loadSequence.current;
        if (!enabled) {
            setItems([]);
            return;
        }
        try {
            setLoading(true);
            setLoadError(false);
            const list = taskId
                ? await librepm.attachmentsListForTask(taskId)
                : await librepm.attachmentsListForProject(projectId);
            if (sequence === loadSequence.current && scope === currentScope.current) setItems(list || []);
        } catch (e) {
            console.error("[AttachmentsPanel] load failed", e);
            if (sequence === loadSequence.current && scope === currentScope.current) setLoadError(true);
        } finally {
            if (sequence === loadSequence.current && scope === currentScope.current) setLoading(false);
        }
    }, [enabled, projectId, taskId, scope]);

    const invalidateLoad = useCallback(() => { loadSequence.current++; }, []);
    useEffect(() => {
        setItems([]);
        load();
        return invalidateLoad;
    }, [load, invalidateLoad]);

    useEffect(() => { onPendingChange?.(pending.length); }, [onPendingChange, pending.length]);

    const uploadEntries = async (entries) => {
        if (uploadingRef.current || !entries.length) return;
        uploadingRef.current = true;
        setUploading(true);
        onBusyChange?.(true);
        let uploaded = 0;
        let failed = false;
        try {
            for (const entry of entries) {
                setPendingUploads(current => current.map(item => item.id === entry.id ? { ...item, error: null } : item));
                try {
                    await librepm.attachmentsUpload({ projectId: entry.projectId, taskId: entry.taskId, file: entry.file, idempotencyKey: entry.id });
                    uploaded++;
                    setPendingUploads(current => current.filter(item => item.id !== entry.id));
                } catch (e) {
                    failed = true;
                    const reason = e.status === 413 ? t("File too large (max 50 MB)") : e.message;
                    const message = labelled(t("Upload failed"), `${entry.file.name} — ${reason}`);
                    setPendingUploads(current => current.map(item => item.id === entry.id ? { ...item, error: message } : item));
                    toast.error(message);
                }
            }
            if (uploaded > 0) {
                if (!failed) toast.success(t("{{count}} file(s) shared with the project", { count: uploaded }));
                load();
            }
        } finally {
            uploadingRef.current = false;
            setUploading(false);
            onBusyChange?.(false);
        }
    };

    const uploadFiles = files => {
        const entries = files.map(file => ({ id: crypto.randomUUID(), file, projectId, taskId, scope }));
        setPendingUploads(current => [...current, ...entries]);
        uploadEntries(entries);
    };

    const discardUpload = entry => {
        if (uploadingRef.current) return;
        setPendingUploads(current => current.filter(item => item.id !== entry.id));
        load();
    };

    const { getRootProps, getInputProps, isDragActive, open } = useDropzone({
        onDrop: uploadFiles,
        onDropRejected: (rejections) => rejections.forEach(({ file }) =>
            toast.error(labelled(t("Upload failed"), `${file.name} — ${t("File too large (max 50 MB)")}`))),
        maxSize: MAX_ATTACHMENT_BYTES,
        multiple: true,
        noClick: true,
        noKeyboard: true,
        disabled: !enabled || uploading || !canWrite,
    });

    const handleDownload = async (asset) => {
        try {
            setBusyId(asset.id);
            await librepm.attachmentsDownload(asset);
        } catch (e) {
            toast.error(labelled(t("Download failed"), e.message));
        } finally {
            setBusyId(null);
        }
    };

    const handleDelete = async (asset) => {
        try {
            setBusyId(asset.id);
            await librepm.attachmentsDelete(asset.id);
            setItems((prev) => prev.filter((a) => a.id !== asset.id));
            toast.success(t("File deleted"));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        } finally {
            setBusyId(null);
            setConfirmId(null);
        }
    };

    const formatDate = (value) => {
        if (!value) return "";
        const date = new Date(value);
        return Number.isNaN(date.getTime()) ? "" : date.toLocaleString(localeTag(), { dateStyle: "short", timeStyle: "short" });
    };

    return (
        <section className="lp-attachments" aria-label={title || t("Shared files")}>
            <div className="lp-attachments__header">
                <h6 className="lp-attachments__title">
                    <i className="bi bi-paperclip" aria-hidden="true"></i>
                    {title || t("Shared files")}
                    {items.length > 0 && <span className="badge rounded-pill lp-attachments__count">{items.length}</span>}
                </h6>
                <span className="visually-hidden" role="status">{uploading ? t("Uploading...") : ""}</span>
                <div className="d-flex gap-2">
                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={load}
                            disabled={!enabled || loading} title={t("Reload attachments")} aria-label={t("Reload attachments")}>
                        <i className={`bi bi-arrow-clockwise ${loading ? "lp-attachments__spin" : ""}`} aria-hidden="true"></i>
                    </button>
                    {canWrite && (
                        <button type="button" className="btn btn-sm btn-primary" onClick={open} disabled={!enabled || uploading}>
                            <i className="bi bi-upload me-1" aria-hidden="true"></i>
                            {uploading ? t("Uploading...") : t("Upload file")}
                        </button>
                    )}
                </div>
            </div>

            {!enabled ? (
                <p className="lp-attachments__empty">{t("Select a project to view files.")}</p>
            ) : (
                <div {...getRootProps({ className: `lp-attachments__drop ${isDragActive ? "is-active" : ""}` })}>
                    {canWrite && <input {...getInputProps()} aria-label={t("Upload file")} data-testid="attachments-input" />}
                    {loadError ? (
                        <p className="lp-attachments__empty text-danger">{t("Could not load files")}</p>
                    ) : items.length === 0 ? (
                        <p className="lp-attachments__empty">
                            <i className="bi bi-cloud-arrow-up d-block fs-3 mb-1" aria-hidden="true"></i>
                            {loading ? t("Loading...") : (isDragActive ? t("Drop files here...") : (canWrite ? t("No files yet: drag them here") : t("No files yet.")))}
                        </p>
                    ) : (
                        <ul className="lp-attachments__list" data-testid="attachments-list">
                            {items.map((asset) => {
                                const mine = asset.ownerId === currentUserId;
                                const busy = busyId === asset.id;
                                return (
                                    <li key={asset.id} className="lp-attachments__item">
                                        <i className={`bi ${fileIcon(asset.mimeType || "")} lp-attachments__icon`} aria-hidden="true"></i>
                                        <div className="lp-attachments__meta">
                                            <span className="lp-attachments__name" title={asset.fileName}>{asset.fileName}</span>
                                            <small className="lp-attachments__details">
                                                {formatSize(asset.sizeBytes)}
                                                {asset.ownerName ? ` · ${t("Uploaded by {{name}}", { name: asset.ownerName })}` : ""}
                                                {asset.createdAt ? ` · ${formatDate(asset.createdAt)}` : ""}
                                            </small>
                                        </div>
                                        {confirmId === asset.id ? (
                                            <div className="lp-attachments__actions" role="group" aria-label={t("Delete this file for all project members?")}>
                                                <small className="text-danger me-1 d-none d-sm-inline">{t("Delete for everyone?")}</small>
                                                <button type="button" className="btn btn-sm btn-danger" disabled={busy} onClick={() => handleDelete(asset)}>
                                                    {t("Delete")}
                                                </button>
                                                <button type="button" className="btn btn-sm btn-outline-secondary" disabled={busy} onClick={() => setConfirmId(null)}>
                                                    {t("Cancel")}
                                                </button>
                                            </div>
                                        ) : (
                                            <div className="lp-attachments__actions">
                                                <button type="button" className="btn btn-sm btn-outline-primary" disabled={busy}
                                                        onClick={() => handleDownload(asset)}
                                                        title={t("Download")} aria-label={`${t("Download")} ${asset.fileName}`}>
                                                    <i className={`bi ${busy ? "bi-hourglass-split" : "bi-download"}`} aria-hidden="true"></i>
                                                </button>
                                                {mine && canWrite && (
                                                    <button type="button" className="btn btn-sm btn-outline-danger" disabled={busy}
                                                            onClick={() => setConfirmId(asset.id)}
                                                            title={t("Delete")} aria-label={`${t("Delete")} ${asset.fileName}`}>
                                                        <i className="bi bi-trash" aria-hidden="true"></i>
                                                    </button>
                                                )}
                                            </div>
                                        )}
                                    </li>
                                );
                            })}
                        </ul>
                    )}
                </div>
            )}
            {failedUploads.length > 0 && (
                <div className="mt-3" data-testid="pending-attachments">
                    <h6>{t("Files to upload:")}</h6>
                    <p className="small text-muted">{t("Discarding removes only the pending upload. Files already received remain on the server.")}</p>
                    {failedUploads.map(entry => (
                        <div key={entry.id} className="border rounded p-2 mb-2">
                            <div className="d-flex align-items-center justify-content-between gap-2">
                                <span>{entry.file.name} · {formatSize(entry.file.size)}</span>
                                <div className="d-flex gap-2">
                                    <button type="button" className="btn btn-sm btn-outline-primary" disabled={uploading}
                                            aria-label={`${t("Retry")} ${entry.file.name}`} onClick={() => uploadEntries([entry])}>
                                        {t("Retry")}
                                    </button>
                                    <button type="button" className="btn btn-sm btn-outline-secondary" disabled={uploading}
                                            aria-label={`${t("Discard upload")} ${entry.file.name}`} onClick={() => discardUpload(entry)}>
                                        {t("Discard upload")}
                                    </button>
                                </div>
                            </div>
                            {entry.error && <p className="small text-danger mb-0 mt-1" role="alert">{entry.error}</p>}
                        </div>
                    ))}
                </div>
            )}
            {enabled && (
                <small className="lp-attachments__hint">
                    <i className="bi bi-people me-1" aria-hidden="true"></i>
                    {t("Files are shared with all project members, also on other PCs. Max 50 MB per file.")}
                </small>
            )}
        </section>
    );
}

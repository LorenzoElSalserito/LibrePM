import { useCallback, useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { dayLabel, labelOnly, labelled } from "../../utils/format.js";

const INTEGRITY_TONES = { INTACT: "success", CHANGED: "danger", MISSING: "warning", UNVERIFIED: "neutral" };

function sizeLabel(bytes) {
    if (bytes == null) return "—";
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

/**
 * The project's file vault: every attachment of the project and its tasks, with versions, size and a check of the
 * bytes against the SHA-256 recorded at upload. Files stay on this computer and in the project's database.
 */
export default function FilesView({ projectId, can }) {
    const { t } = useTranslation();
    const id = useId();
    const [files, setFiles] = useState(null);
    const [checks, setChecks] = useState({});
    const [open, setOpen] = useState(null);
    const [versions, setVersions] = useState([]);
    const [checking, setChecking] = useState(false);
    const [refused, setRefused] = useState(false);
    const [shownProject, setShownProject] = useState(projectId);
    const upload = useRef(null);
    const target = useRef(null);

    if (shownProject !== projectId) {
        setShownProject(projectId);
        setFiles(null);
        setChecks({});
        setOpen(null);
        setRefused(false);
    }

    const labels = {
        INTACT: t("Intact"),
        CHANGED: t("Changed since upload"),
        MISSING: t("Not on this computer"),
        UNVERIFIED: t("No checksum recorded"),
    };

    const load = useCallback(async () => {
        try {
            setFiles((await librepm.attachmentsListForProject(projectId)) || []);
        } catch (e) {
            if (e.status === 403) setRefused(true);
            else toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, t]);

    useEffect(() => { load(); }, [load]);

    const loadVersions = async (assetId) => {
        try {
            setVersions((await librepm.assetVersionsList(projectId, assetId)) || []);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    };

    const toggle = (asset) => {
        if (open === asset.id) { setOpen(null); return; }
        setOpen(asset.id);
        setVersions([]);
        loadVersions(asset.id);
    };

    const check = async (list) => {
        setChecking(true);
        try {
            const results = await Promise.all(list.map((a) => librepm.assetIntegrity(projectId, a.id).catch(() => null)));
            setChecks((current) => ({ ...current, ...Object.fromEntries(list.map((a, i) => [a.id, results[i]]).filter(([, r]) => r)) }));
            const changed = results.filter((r) => r?.status === "CHANGED").length;
            if (changed) toast.error(t("Files changed since upload: {{number}}", { number: changed }));
            else toast.success(t("Check completed"));
        } finally {
            setChecking(false);
        }
    };

    const chooseVersion = (asset) => {
        target.current = asset;
        upload.current?.click();
    };

    const addVersion = async (event) => {
        const file = event.target.files?.[0];
        event.target.value = "";
        const asset = target.current;
        if (!file || !asset) return;
        try {
            const version = await librepm.assetVersionUpload(projectId, asset.id, file);
            toast.success(t("Version {{number}} saved", { number: version.versionNumber }));
            setChecks((current) => ({ ...current, [asset.id]: undefined }));
            await load();
            if (open === asset.id) await loadVersions(asset.id);
        } catch (e) {
            toast.error(t("The new version was not saved: {{reason}}", { reason: e.message }));
        }
    };

    const download = async (asset, version) => {
        try {
            if (version.current) await librepm.attachmentsDownload(asset);
            else await librepm.assetVersionDownload(projectId, asset.id, version.versionNumber, asset.fileName);
        } catch (e) {
            toast.error(e.message);
        }
    };

    if (refused) {
        return (
            <div className="text-center py-5 text-muted">
                <i className="bi bi-lock fs-1 d-block mb-3" aria-hidden="true"></i>
                <p className="mb-0">{t("Your role in this project does not include its files.")}</p>
            </div>
        );
    }

    return (
        <section className="grant-detail" aria-labelledby={`${id}-title`}>
            <div className="mtg-list-head">
                <h2 className="fin-section-title" id={`${id}-title`}><i className="bi bi-archive" aria-hidden="true"></i>{t("File vault")}</h2>
                {files?.length > 0 && (
                    <button type="button" className="btn btn-sm btn-outline-secondary" disabled={checking} onClick={() => check(files)}>
                        <i className="bi bi-shield-check me-1" aria-hidden="true"></i>{checking ? t("Checking…") : t("Check all files")}
                    </button>
                )}
            </div>
            <p className="text-muted small mb-0">{t("Every file of the project and its tasks. The check reads each file again and compares it with the fingerprint taken at upload.")}</p>
            <input ref={upload} type="file" className="visually-hidden" tabIndex={-1} aria-hidden="true" onChange={addVersion} />

            {files === null ? null : files.length === 0 ? (
                <div className="grant-empty text-muted">
                    <i className="bi bi-archive fs-1 d-block mb-3" aria-hidden="true"></i>
                    <p className="mb-0">{t("No files in this project yet")}</p>
                </div>
            ) : (
                <div className="table-responsive" tabIndex={0} role="region" aria-labelledby={`${id}-title`}>
                    <table className="table table-sm align-middle doc-table vault-table">
                        <thead>
                            <tr>
                                <th scope="col">{t("File")}</th>
                                <th scope="col">{t("Size")}</th>
                                <th scope="col">{t("Uploaded by")}</th>
                                <th scope="col">{t("Uploaded on")}</th>
                                <th scope="col">{t("Integrity")}</th>
                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                            </tr>
                        </thead>
                        <tbody>
                            {files.map((asset) => {
                                const result = checks[asset.id];
                                return [
                                    <tr key={asset.id}>
                                        <th scope="row">
                                            {asset.fileName}
                                            {asset.taskId && <span className="vault-origin">{t("Task attachment")}</span>}
                                        </th>
                                        <td className="text-nowrap">{sizeLabel(asset.sizeBytes)}</td>
                                        <td>{asset.ownerName || "—"}</td>
                                        <td className="text-nowrap">{asset.createdAt ? dayLabel(asset.createdAt) : "—"}</td>
                                        <td>
                                            {result ? (
                                                <StatusChip tone={INTEGRITY_TONES[result.status]}>{labels[result.status] || result.status}</StatusChip>
                                            ) : <span className="text-muted">{t("Not checked")}</span>}
                                        </td>
                                        <td className="text-end text-nowrap">
                                            <button type="button" className="btn btn-sm btn-outline-secondary me-1" aria-expanded={open === asset.id}
                                                aria-controls={`${id}-versions-${asset.id}`} onClick={() => toggle(asset)}>
                                                <i className="bi bi-clock-history me-1" aria-hidden="true"></i>{t("Versions")}
                                            </button>
                                            <button type="button" className="btn btn-sm btn-outline-secondary me-1" disabled={checking}
                                                aria-label={t("Check {{name}}", { name: asset.fileName })} title={t("Check integrity")} onClick={() => check([asset])}>
                                                <i className="bi bi-shield-check" aria-hidden="true"></i>
                                            </button>
                                            {can(asset.taskId ? "TASK_WRITE" : "PROJECT_WRITE") && (
                                                <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => chooseVersion(asset)}
                                                    aria-label={t("New version of {{name}}", { name: asset.fileName })} title={t("New version")}>
                                                    <i className="bi bi-upload" aria-hidden="true"></i>
                                                </button>
                                            )}
                                        </td>
                                    </tr>,
                                    open === asset.id && (
                                        <tr key={`${asset.id}-versions`} className="vault-versions-row">
                                            <td colSpan={6}>
                                                <ul className="wiki-versions" id={`${id}-versions-${asset.id}`} aria-label={t("Versions of {{name}}", { name: asset.fileName })}>
                                                    {versions.map((v) => (
                                                        <li key={v.versionNumber}>
                                                            <span className="wiki-version-name">{t("Version {{number}}", { number: v.versionNumber })}</span>
                                                            {v.current && <StatusChip tone="primary">{t("Current")}</StatusChip>}
                                                            <span className="grant-meta">
                                                                {[sizeLabel(v.fileSize), v.uploadedBy, v.uploadedAt ? dayLabel(v.uploadedAt) : "", v.comment].filter(Boolean).join(" · ")}
                                                            </span>
                                                            {v.availableHere ? (
                                                                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => download(asset, v)}
                                                                    aria-label={t("Download version {{number}}", { number: v.versionNumber })}>
                                                                    <i className="bi bi-download" aria-hidden="true"></i>
                                                                </button>
                                                            ) : <span className="grant-meta">{t("Kept on the computer that received it")}</span>}
                                                        </li>
                                                    ))}
                                                </ul>
                                                {result?.status === "CHANGED" && (
                                                    <p className="vault-fingerprint">{labelOnly(t("Recorded fingerprint"))} <code>{result.expected}</code><br />
                                                        {labelOnly(t("Fingerprint found"))} <code>{result.actual}</code></p>
                                                )}
                                            </td>
                                        </tr>
                                    ),
                                ];
                            })}
                        </tbody>
                    </table>
                </div>
            )}
        </section>
    );
}

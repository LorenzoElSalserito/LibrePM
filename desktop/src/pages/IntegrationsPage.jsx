import React, { useState, useEffect, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import { librepm } from '@api/librepm.js';
import { toast } from 'react-toastify';
import { useModal } from '../hooks/useModal.js';
import { useDataTransfer } from '../hooks/useDataTransfer.js';
import { TransferStatus, TransferLabel } from '../components/DataTransferStatus.jsx';
import { localeTag } from "../utils/format.js";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import CalendarFeedCard from "../components/CalendarFeedCard.jsx";
import WebhooksCard from "../components/WebhooksCard.jsx";
import CodeRepositoriesCard from "../components/code/CodeRepositoriesCard.jsx";
import UserImportCard from "../components/imports/UserImportCard.jsx";
import ExternalImportCard from "../components/imports/ExternalImportCard.jsx";
import WikiImportCard from "../components/imports/WikiImportCard.jsx";
import WorkspacePackageCard from "../components/imports/WorkspacePackageCard.jsx";
import { loadFailed } from "../utils/load-failed.js";

/**
 * IntegrationsPage - Manage Import/Export and external connections like ICS.
 */
export default function IntegrationsPage({ shell }) {
    const { t } = useTranslation();
    const modal = useModal();
    const transfer = useDataTransfer();
    const currentProject = shell?.currentProject || null;
    // Importing adds tasks: someone who only views the project is not offered it (the server refuses it anyway).
    const can = useProjectPermissions(currentProject?.id, shell?.currentUser?.id);
    const [mappingProfiles, setMappingProfiles] = useState([]);

    const loadMappingProfiles = useCallback(async () => {
        try {
            const profiles = await librepm.importMappingProfilesList();
            setMappingProfiles(profiles || []);
        } catch (e) {
            console.error("Error loading mapping profiles", e);
            loadFailed();
        }
    }, []);

    useEffect(() => {
        shell?.setTitle?.(t("Integrations"));
        shell?.setHeaderActions?.(
            <div className="d-flex gap-2 align-items-center">
                <button
                    type="button"
                    className="btn btn-sm btn-outline-secondary"
                    onClick={loadMappingProfiles}
                    title={t("Refresh")}
                    aria-label={t("Refresh")}
                >
                    <i className="bi bi-arrow-clockwise" aria-hidden="true"></i>
                </button>
            </div>
        );
        loadMappingProfiles();

        return () => {
            shell?.setHeaderActions?.(null);
        };
    }, [shell, t, loadMappingProfiles]);

    return (
        <div className="container-fluid p-4">
            <CalendarFeedCard />

            <WebhooksCard />

            <CodeRepositoriesCard project={currentProject} canWrite={can("PROJECT_WRITE")} />

            {/* Import / Export */}
            <div className="card shadow-sm mb-4">
                <div className="card-header">
                    <h2 className="h5 mb-0">{t("Import / Export Data")}</h2>
                </div>
                <div className="card-body">
                    <TransferStatus busy={transfer.busy} />
                    <div className="row g-4">
                        <div className="col-md-6">
                            <h3 className="h6">{t("Workspace (JSON)")}</h3>
                            <p className="small text-muted">
                                {t("All projects of the current profile with tasks, sub-tasks, tags and checklists. Works with both the local and the shared database.")}
                            </p>
                            <div className="d-flex gap-2 flex-wrap">
                                <button type="button" className="btn btn-outline-primary" onClick={transfer.exportJson}
                                        disabled={!!transfer.busy} data-testid="integrations-export-json">
                                    <TransferLabel active={transfer.busy === 'exportJson'} icon="bi-box-arrow-down">{t("Export JSON")}</TransferLabel>
                                </button>
                                <button type="button" className="btn btn-outline-primary" onClick={transfer.importJson}
                                        disabled={!!transfer.busy} data-testid="integrations-import-json">
                                    <TransferLabel active={transfer.busy === 'importJson'} icon="bi-box-arrow-in-up">{t("Import JSON")}</TransferLabel>
                                </button>
                            </div>
                            <p className="small text-muted mt-2 mb-0">
                                <i className="bi bi-info-circle me-1" aria-hidden="true"></i>
                                {t("Import adds the projects in the file as new projects: existing data is not changed.")}
                            </p>
                        </div>
                        <div className="col-md-6">
                            <h3 className="h6">{t("Project tasks (CSV)")}</h3>
                            <p className="small text-muted">
                                {currentProject
                                    ? t("Tasks of the selected project: {{name}}", { name: currentProject.name })
                                    : t("Select a project to export or import its tasks as CSV.")}
                            </p>
                            <div className="d-flex gap-2 flex-wrap">
                                <button type="button" className="btn btn-secondary" onClick={() => transfer.exportCsv(currentProject.id)}
                                        disabled={!!transfer.busy || !currentProject} data-testid="integrations-export-csv">
                                    <TransferLabel active={transfer.busy === 'exportCsv'} icon="bi-file-earmark-spreadsheet">{t("Export CSV (Project)")}</TransferLabel>
                                </button>
                                {can("TASK_WRITE") && (
                                    <button type="button" className="btn btn-outline-secondary" onClick={() => transfer.importCsv(currentProject.id)}
                                            disabled={!!transfer.busy || !currentProject} data-testid="integrations-import-csv">
                                        <TransferLabel active={transfer.busy === 'importCsv'} icon="bi-file-earmark-arrow-up">{t("Import CSV (Project)")}</TransferLabel>
                                    </button>
                                )}
                            </div>
                            <p className="small text-muted mt-2 mb-0">
                                <i className="bi bi-info-circle me-1" aria-hidden="true"></i>
                                {t("CSV columns: title (required), description, status, priority, deadline (YYYY-MM-DD), estimatedEffort.")}
                            </p>
                        </div>
                    </div>
                    <p className="small text-muted mt-3 mb-0">
                        <i className="bi bi-database me-1" aria-hidden="true"></i>
                        {t("Full database backups (.db and encrypted) are in Settings, Backup and Synchronization.")}
                    </p>
                </div>
            </div>

            <WorkspacePackageCard />

            <ExternalImportCard project={currentProject} canWrite={can("TASK_WRITE")} />

            <WikiImportCard project={currentProject} canWrite={can("KNOWLEDGE_WRITE")} />

            <UserImportCard />

            {/* Mapping Profiles */}
            <div className="card shadow-sm">
                <div className="card-header d-flex justify-content-between align-items-center">
                    <h2 className="h5 mb-0">{t("Import Mapping Profiles")}</h2>
                </div>
                <div className="card-body">
                    <p className="small text-muted">{t("Saved column mapping profiles for CSV imports.")}</p>
                    {mappingProfiles.length === 0 ? (
                        <p className="text-muted fst-italic">{t("No mapping profiles saved yet.")}</p>
                    ) : (
                        <table className="table table-sm table-hover">
                            <thead>
                                <tr>
                                    <th>{t("Name")}</th>
                                    <th>{t("Entity Type")}</th>
                                    <th>{t("Created")}</th>
                                    <th></th>
                                </tr>
                            </thead>
                            <tbody>
                                {mappingProfiles.map(p => (
                                    <tr key={p.id}>
                                        <td>{p.name}</td>
                                        <td><span className="badge bg-secondary">{p.entityType}</span></td>
                                        <td className="small text-muted">{p.createdAt ? new Date(p.createdAt).toLocaleDateString(localeTag()) : '-'}</td>
                                        <td>
                                            <button aria-label={t("Delete")} title={t("Delete")} className="btn btn-sm btn-outline-danger" onClick={async () => {
                                                const confirmed = await modal.confirm({ title: t("Delete this mapping profile?"), name: p.name, danger: true, confirmLabel: t("Delete") });
                                                if (!confirmed) return;
                                                try {
                                                    await librepm.importMappingProfilesDelete(p.id);
                                                    toast.success(t("Profile deleted"));
                                                    loadMappingProfiles();
                                                } catch (e) {
                                                    toast.error(t("Error deleting profile"));
                                                }
                                            }}>
                                                <i className="bi bi-trash"></i>
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </div>
            </div>
        </div>
    );
}

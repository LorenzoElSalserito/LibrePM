import { useState, useEffect, useCallback } from "react";
import { librepm } from "@api/librepm.js";
import { SWITCHABLE_MODULES } from "../utils/permissions.js";
import { toast } from "react-toastify";
import { useTranslation } from 'react-i18next';
import { useModal } from "../hooks/useModal.js";
import NotificationPreferencesPanel from "../components/NotificationPreferencesPanel.jsx";
import { useDataTransfer } from "../hooks/useDataTransfer.js";
import { TransferStatus, TransferLabel } from "../components/DataTransferStatus.jsx";
import DatabaseSettings from "../components/DatabaseSettings.jsx";
import RemoteStorageSettings from "../components/RemoteStorageSettings.jsx";
import SuiteSettings from "../components/SuiteSettings.jsx";
import LocalApiSettings from "../components/LocalApiSettings.jsx";
import PluginsSettings from "../components/PluginsSettings.jsx";
import { DONATION_URL } from "../utils/support.js";
import { ZOOM_LEVELS, applyZoom, savedZoom } from "../utils/zoom.js";
import { DENSITIES, applyDensity, savedDensity } from "../utils/density.js";
import { AVAILABLE_LANGUAGES, languageCode } from "../languages.js";
import CalendarFeedCard from "../components/CalendarFeedCard.jsx";
import WorkflowSettings from "../components/agile/WorkflowSettings.jsx";
import { labelled } from "../utils/format.js";
import { orEmpty } from "../utils/load-failed.js";

function PasswordInput({ id, label, placeholder, width, autoComplete }) {
    const { t } = useTranslation();
    const [visible, setVisible] = useState(false);
    return (<>
        {label && <label className="form-label" htmlFor={id}>{label}</label>}
        <div className="input-group input-group-sm" style={width ? { width } : undefined}>
            <input
                type={visible ? "text" : "password"}
                className="form-control"
                placeholder={placeholder}
                autoComplete={autoComplete}
                id={id}
            />
            <button
                type="button"
                className="btn btn-outline-secondary"
                onClick={() => setVisible(value => !value)}
                title={visible ? t("Hide password") : t("Show password")}
                aria-label={visible ? t("Hide password") : t("Show password")}
            >
                <i className={`bi ${visible ? "bi-eye-slash" : "bi-eye"}`} aria-hidden="true"></i>
            </button>
        </div>
    </>);
}

/** Modules a user can switch off; the pages they hide are listed in the hint. */
const MODULE_HINTS = {
    planning: "Gantt chart and resource planning.",
    finance: "Budgets, costs and funding.",
    grants: "Calls, eligibility and submissions.",
    portfolio: "Programmes and projects at a glance.",
};

export default function SettingsPage({ shell }) {
    const { t, i18n } = useTranslation();
    const modal = useModal();
    const transfer = useDataTransfer();
    const currentUser = shell?.currentUser;

    // ========================================
    // State
    // ========================================

    const [zoom, setZoom] = useState(savedZoom);
    const [density, setDensity] = useState(savedDensity);
    useEffect(() => {
        const follow = (event) => setZoom(event.detail);
        window.addEventListener("librepm:zoom", follow);
        return () => window.removeEventListener("librepm:zoom", follow);
    }, []);
    // What the app already shows until the saved settings arrive: the page appears at once, without a wrong value.
    const [settings, setSettings] = useState(() => ({
        theme: document.documentElement.getAttribute("data-theme") || "dark",
        language: languageCode(i18n.resolvedLanguage || i18n.language),
        notificationsEnabled: true,
        focusTimerDefaultMinutes: 25,
        autoBackupEnabled: true,
        backupIntervalDays: 7,
    }));

    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [hasChanges, setHasChanges] = useState(false);
    const [readFailed, setReadFailed] = useState(false);

    // Workspace Profiles
    const [wsProfiles, setWsProfiles] = useState([]);
    const [currentWsProfileId, setCurrentWsProfileId] = useState(
        shell?.currentUser?.workspaceProfileId ?? null
    );

    // ========================================
    // Effects
    // ========================================

    useEffect(() => {
        shell?.setTitle?.(t("Settings"));
        shell?.setHeaderActions?.(null);
        shell?.setRightPanel?.(null);

        return () => {
            shell?.setHeaderActions?.(null);
        };
    }, [shell, t]);

    const loadSettings = useCallback(async () => {
        try {
            setLoading(true);
            setReadFailed(false);
            const data = await librepm.settingsGet();
            if (data) {
                setSettings(prev => ({
                    ...prev,
                    ...data,
                    // The language on screen: the one chosen on this computer, which the server may not know.
                    language: prev.language,
                    backupIntervalDays: data.backupIntervalDays || 7,
                }));
            }
            // Load workspace profiles
            try {
                const profiles = await librepm.workspaceProfilesList();
                setWsProfiles(profiles || []);
            } catch (wpErr) {
                console.warn("[SettingsPage] Could not load workspace profiles:", wpErr.message);
                orEmpty()(wpErr);
            }
        } catch (e) {
            console.error("[SettingsPage] Could not load the settings:", e);
            setReadFailed(true);
        } finally {
            setLoading(false);
        }
    }, []);
    useEffect(() => { loadSettings(); }, [loadSettings]);

    // ========================================
    // Handlers
    // ========================================

    const handleChange = (key, value) => {
        setSettings((prev) => ({ ...prev, [key]: value }));
        setHasChanges(true);

        if (key === "theme") {
            applyThemePreview(value);
        }
        
        if (key === "language") {
            i18n.changeLanguage(value);
        }
    };

    const applyThemePreview = (theme) => {
        document.documentElement.setAttribute('data-theme', theme);
        document.documentElement.setAttribute('data-color-mode', theme === 'dark' ? 'dark' : 'light');
        document.body.setAttribute('data-theme', theme);

        if (theme === 'dark') {
            document.documentElement.setAttribute('data-bs-theme', 'dark');
        } else {
            document.documentElement.removeAttribute('data-bs-theme');
        }

        if (shell?.setTheme) {
            shell.setTheme(theme);
        }
    };

    const handleSave = async () => {
        try {
            setSaving(true);
            await librepm.settingsUpdate(settings);
            librepm.setLocalPreferences({ language: settings.language });
            setHasChanges(false);

            if (shell?.setTheme) {
                shell.setTheme(settings.theme);
            }

            toast.success(t("Saved"));
        } catch (e) {
            console.error("[SettingsPage] Could not save the settings:", e);
            toast.error(labelled(t("Error saving settings"), e.message));
        } finally {
            setSaving(false);
        }
    };

    const handleReset = async () => {
        const confirmed = await modal.confirm({ title: t("Are you sure you want to restore default settings?"), confirmLabel: t("Restore") });
        if (!confirmed) {
            return;
        }

        try {
            const defaults = await librepm.settingsReset();
            setSettings(prev => ({
                ...prev,
                ...defaults,
                backupIntervalDays: 7,
            }));
            setHasChanges(false);
            applyThemePreview(defaults.theme || "dark");
            if (defaults.language) {
                i18n.changeLanguage(defaults.language);
                librepm.setLocalPreferences({ language: defaults.language });
            }
            toast.success(t("Settings restored"));
        } catch (e) {
            console.error("[SettingsPage] Could not restore the defaults:", e);
            toast.error(labelled(t("Error resetting settings"), e.message));
        }
    };

    const handleChangeWorkspaceProfile = async (profileId) => {
        try {
            const userId = librepm.getCurrentUser();
            const assigned = await librepm.workspaceProfileAssign(userId, profileId);
            setCurrentWsProfileId(profileId);
            // The profile switches its modules on or off; the navigation follows.
            if (assigned?.modules) shell?.setWorkspaceModules?.(assigned.modules);
            toast.success(t("Workspace profile updated"));
        } catch (e) {
            console.error("[SettingsPage] Error changing workspace profile:", e);
            toast.error(labelled(t("Error"), e.message));
        }
    };

    // The switch moves at once; if the server refuses, it goes back and says why.
    const handleToggleModule = async (module, on) => {
        const before = shell?.workspaceModules ?? {};
        shell?.setWorkspaceModules?.({ ...before, [module]: on });
        try {
            shell?.setWorkspaceModules?.(await librepm.userModulesSet(librepm.getCurrentUser(), { [module]: on }));
        } catch (e) {
            shell?.setWorkspaceModules?.(before);
            toast.error(labelled(t("Error"), e.message));
        }
    };

    const handleBugReport = () => {
        window.librepm?.reportBug?.("settings");
    };

    // While the saved settings load, the form is shown and locked: no spinner in its place, no jump when they arrive.
    return (
        <div className="settings-page container-fluid py-3" style={{ maxWidth: "50rem" }} aria-busy={loading}>
            {loading && <div className="visually-hidden" role="status">{t("Loading...")}</div>}
            {readFailed && <div className="alert alert-danger" role="alert">{t("Error loading data")}<button type="button" className="btn btn-sm btn-outline-danger ms-3" onClick={loadSettings}>{t("Retry")}</button></div>}
            <fieldset disabled={loading}>
                {/* The page title is the header's h1: here only the page's own actions. */}
                <div className="d-flex justify-content-end align-items-center mb-4">
                    <div className="d-flex gap-2">
                        <button
                            className="btn btn-outline-secondary btn-sm"
                            onClick={handleReset}
                        >
                            <i className="bi bi-arrow-counterclockwise me-1"></i>
                            {t("Restore Defaults")}
                        </button>

                        <button
                            className={`btn btn-sm ${hasChanges ? "btn-primary" : "btn-outline-secondary"}`}
                            onClick={handleSave}
                            // The page shows the defaults when the settings are not read: saving would put them in place of the real ones.
                            disabled={!hasChanges || saving || readFailed}
                        >
                            {saving ? (
                                <span className="spinner-border spinner-border-sm me-1"></span>
                            ) : (
                                <i className="bi bi-check-lg me-1"></i>
                            )}
                            {saving ? t("Saving...") : t("Save Changes")}
                        </button>
                    </div>
                </div>

                {/* Appearance */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-palette me-2" aria-hidden="true"></i>{t("Appearance")}</h2>
                    </div>
                    <div className="card-body">
                        <div className="row mb-3">
                            <label className="col-sm-4 col-form-label" htmlFor="appearance-theme">{t("Theme")}</label>
                            <div className="col-sm-8">
                                <select
                                    className="form-select"
                                    id="appearance-theme"
                                    value={settings.theme}
                                    onChange={(e) => handleChange("theme", e.target.value)}
                                >
                                    <option value="light">{t("Light")}</option>
                                    <option value="dark">{t("Dark")}</option>
                                </select>
                            </div>
                        </div>

                        <div className="row mb-3">
                            <label className="col-sm-4 col-form-label" htmlFor="appearance-zoom">{t("Interface zoom")}</label>
                            <div className="col-sm-8">
                                <select className="form-select" id="appearance-zoom" value={zoom}
                                    onChange={(e) => setZoom(applyZoom(Number(e.target.value)))}>
                                    {ZOOM_LEVELS.map((level) => <option key={level} value={level}>{level}%</option>)}
                                </select>
                            </div>
                        </div>

                        <div className="row mb-3">
                            <label className="col-sm-4 col-form-label" htmlFor="appearance-density">{t("density.label")}</label>
                            <div className="col-sm-8">
                                <select className="form-select" id="appearance-density" value={density} aria-describedby="appearance-density-hint"
                                    onChange={(e) => setDensity(applyDensity(e.target.value))}>
                                    {DENSITIES.map((value) => <option key={value} value={value}>{t(`density.${value}`)}</option>)}
                                </select>
                                <div className="form-text" id="appearance-density-hint">{t("density.hint")}</div>
                            </div>
                        </div>

                        <div className="row">
                            <label className="col-sm-4 col-form-label" htmlFor="appearance-language">{t("Language")}</label>
                            <div className="col-sm-8">
                                <select
                                    className="form-select"
                                    id="appearance-language"
                                    value={settings.language}
                                    onChange={(e) => handleChange("language", e.target.value)}
                                >
                                    {AVAILABLE_LANGUAGES.map((language) => (
                                        <option key={language.code} value={language.code} lang={language.code}>{language.name}</option>
                                    ))}
                                </select>
                            </div>
                        </div>
                    </div>
                </div>

                {/* Workspace Profile */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-layout-sidebar me-2" aria-hidden="true"></i>{t("Workspace Profile")}</h2>
                    </div>
                    <div className="card-body">
                        <p className="small text-muted mb-3">
                            {t("Choose a workspace profile to customize which modules and navigation items are visible.")}
                        </p>
                        <div className="row g-2">
                            {wsProfiles.map(profile => {
                                let modules = {};
                                try {
                                    modules = typeof profile.modulesJson === 'string'
                                        ? JSON.parse(profile.modulesJson)
                                        : (profile.modulesJson || {});
                                } catch { /* ignore */ }
                                // Chosen and still as the profile left it: after a module is switched by hand, or before
                                // any choice, no profile is shown as the current one.
                                const isActive = profile.id === currentWsProfileId && SWITCHABLE_MODULES.every(
                                    (module) => (modules[module] !== false) === (shell?.workspaceModules?.[module] !== false));
                                const enabledModules = SWITCHABLE_MODULES.filter((module) => modules[module] !== false);
                                return (
                                    <div key={profile.id} className="col-md-6 col-lg-4">
                                        <button
                                            type="button"
                                            className={`card h-100 w-100 text-start jl-profile-option ${isActive ? 'border-primary' : ''}`}
                                            aria-pressed={isActive}
                                            onClick={() => handleChangeWorkspaceProfile(profile.id)}
                                        >
                                            <span className="card-body p-3 d-block">
                                                <span className="d-flex align-items-center mb-2">
                                                    <strong className="flex-grow-1">{t(`workspace.${profile.name}`, profile.name)}</strong>
                                                    {isActive && (
                                                        <span className="badge bg-primary">
                                                            <i className="bi bi-check-lg" aria-hidden="true"></i>
                                                        </span>
                                                    )}
                                                </span>
                                                {profile.description && (
                                                    <span className="small text-muted mb-2 d-block">{t(`workspace.${profile.name}.desc`, profile.description)}</span>
                                                )}
                                                <span className="d-flex flex-wrap gap-1">
                                                    {enabledModules.map(mod => (
                                                        <span key={mod} className="badge bg-secondary-subtle text-secondary">
                                                            {t(`module.${mod}`, mod)}
                                                        </span>
                                                    ))}
                                                </span>
                                            </span>
                                        </button>
                                    </div>
                                );
                            })}
                        </div>

                        <fieldset className="jl-modules mt-4">
                            <legend className="jl-modules-title">{t("Modules")}</legend>
                            <p className="small text-muted mb-3">
                                {t("A module switched off leaves the menu. Finance and grants also close their data to you until you switch them on again; nothing is deleted.")}
                            </p>
                            {SWITCHABLE_MODULES.map((module) => (
                                <div key={module} className="form-check form-switch jl-module-switch">
                                    <input className="form-check-input" type="checkbox" role="switch" id={`module-${module}`}
                                        aria-describedby={`module-${module}-hint`}
                                        checked={shell?.workspaceModules?.[module] !== false}
                                        onChange={(event) => handleToggleModule(module, event.target.checked)} />
                                    <label className="form-check-label" htmlFor={`module-${module}`}>{t(`module.${module}`)}</label>
                                    <div id={`module-${module}-hint`} className="small text-muted">{t(MODULE_HINTS[module])}</div>
                                </div>
                            ))}
                        </fieldset>
                    </div>
                </div>

                {/* Security */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-shield-lock me-2" aria-hidden="true"></i>{t("Security")}</h2>
                    </div>
                    <div className="card-body">
                        <h3 className="h6 mb-3">{t("Change Password")}</h3>
                        <div className="row g-2 mb-3">
                            <div className="col-md-4">
                                <PasswordInput
                                    id="sec-old-pw"
                                    label={t("Current Password")} autoComplete="current-password"
                                />
                            </div>
                            <div className="col-md-4">
                                <PasswordInput
                                    id="sec-new-pw"
                                    label={t("New Password")} autoComplete="new-password"
                                />
                            </div>
                            <div className="col-md-4">
                                <PasswordInput
                                    id="sec-confirm-pw"
                                    label={t("Confirm Password")} autoComplete="new-password"
                                />
                            </div>
                        </div>
                        <div className="d-flex gap-2">
                            <button
                                type="button" className="btn btn-outline-primary btn-sm"
                                onClick={async () => {
                                    const oldPw = document.getElementById('sec-old-pw').value;
                                    const newPw = document.getElementById('sec-new-pw').value;
                                    const confirmPw = document.getElementById('sec-confirm-pw').value;
                                    if (newPw !== confirmPw) { toast.error(t("Passwords do not match")); return; }
                                    if (newPw.length < 4) { toast.error(t("Password must be at least 4 characters")); return; }
                                    try {
                                        await librepm.usersChangePassword(librepm.getCurrentUser(), oldPw, newPw);
                                        toast.success(t("Password changed"));
                                        document.getElementById('sec-old-pw').value = '';
                                        document.getElementById('sec-new-pw').value = '';
                                        document.getElementById('sec-confirm-pw').value = '';
                                    } catch (e) {
                                        toast.error(labelled(t("Error"), e.message));
                                    }
                                }}
                            >
                                {t("Change Password")}
                            </button>
                            <button
                                className="btn btn-outline-warning btn-sm"
                                onClick={async () => {
                                    const oldPw = document.getElementById('sec-old-pw').value;
                                    try {
                                        await librepm.usersRemovePassword(librepm.getCurrentUser(), oldPw);
                                        toast.success(t("Password removed"));
                                        document.getElementById('sec-old-pw').value = '';
                                    } catch (e) {
                                        toast.error(labelled(t("Error"), e.message));
                                    }
                                }}
                            >
                                {t("Remove Password")}
                            </button>
                        </div>
                    </div>
                </div>

                {/* Workflow: status changes allowed per task type */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-diagram-3 me-2" aria-hidden="true"></i>{t("Workflow")}</h2>
                    </div>
                    <div className="card-body">
                        <WorkflowSettings />
                    </div>
                </div>

                <CalendarFeedCard />

                <DatabaseSettings activeEngine={transfer.caps.engine} />

                <RemoteStorageSettings />

                <SuiteSettings />

                <LocalApiSettings />
                <PluginsSettings />

                {/* Backup */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-cloud-download me-2" aria-hidden="true"></i>{t("Backup and Synchronization")}</h2>
                    </div>
                    <div className="card-body">
                        <div className="form-check form-switch mb-3">
                            <input
                                className="form-check-input"
                                type="checkbox"
                                id="autoBackupEnabled"
                                checked={settings.autoBackupEnabled}
                                onChange={(e) => handleChange("autoBackupEnabled", e.target.checked)}
                            />
                            <label className="form-check-label" htmlFor="autoBackupEnabled">
                                {t("Automatic Backup")}
                            </label>
                        </div>

                        <TransferStatus busy={transfer.busy} />

                        <section aria-labelledby="full-backup-title" data-testid="full-backup">
                            <h3 className="h6 mb-1" id="full-backup-title"><i className="bi bi-archive me-2" aria-hidden="true"></i>{t("Full backup (database and attachments)")}</h3>
                            <p className="small text-muted mb-2">
                                {t("One .zip with the database, every attachment and the fingerprint of each file. Restoring checks every file before touching anything; the current data and attachments are kept aside.")}
                            </p>
                            <div className="d-flex gap-2 flex-wrap mb-3">
                                <button
                                    type="button"
                                    className="btn btn-outline-primary"
                                    onClick={transfer.exportBackup}
                                    disabled={!!transfer.busy || !transfer.caps.fileTransferSupported}
                                    data-testid="settings-export-backup"
                                >
                                    <TransferLabel active={transfer.busy === "exportBackup"} icon="bi-archive">{t("Save a full backup (.zip)")}</TransferLabel>
                                </button>
                                <button
                                    type="button"
                                    className="btn btn-outline-danger"
                                    onClick={transfer.restoreBackup}
                                    disabled={!!transfer.busy || !transfer.caps.fileTransferSupported}
                                    data-testid="settings-restore-backup"
                                >
                                    <TransferLabel active={transfer.busy === "restoreBackup"} icon="bi-arrow-counterclockwise">{t("Restore a full backup")}</TransferLabel>
                                </button>
                            </div>
                        </section>

                        <hr />
                        <h3 className="h6 mb-1"><i className="bi bi-database me-2" aria-hidden="true"></i>{t("Database file (.db)")}</h3>
                        <p className="small text-muted mb-2">
                            {t("Full copy of the local database, including every profile. Restoring replaces all current data; a backup of the current database is kept.")}
                        </p>
                        {!transfer.caps.loading && !transfer.caps.fileTransferSupported && (
                            <div className="alert alert-warning small py-2" role="note" data-testid="db-transfer-unavailable">
                                <i className="bi bi-info-circle me-2" aria-hidden="true"></i>
                                {t("Database file backups are not available with the shared database. Use the JSON export/import in Integrations instead.")}
                            </div>
                        )}
                        <div className="d-flex gap-2 flex-wrap">
                            <button
                                type="button"
                                className="btn btn-outline-primary"
                                onClick={transfer.exportDb}
                                disabled={!!transfer.busy || !transfer.caps.fileTransferSupported}
                                data-testid="settings-export-db"
                            >
                                <TransferLabel active={transfer.busy === "exportDb"} icon="bi-box-arrow-up">{t("Export Database (.db)")}</TransferLabel>
                            </button>
                            <button
                                type="button"
                                className="btn btn-outline-danger"
                                onClick={transfer.importDb}
                                disabled={!!transfer.busy || !transfer.caps.fileTransferSupported}
                                data-testid="settings-import-db"
                            >
                                <TransferLabel active={transfer.busy === "importDb"} icon="bi-box-arrow-in-down">{t("Import Database (.db)")}</TransferLabel>
                            </button>
                        </div>

                        <hr />
                        <h3 className="h6 mb-1"><i className="bi bi-shield-lock me-2" aria-hidden="true"></i>{t("Encrypted backup")}</h3>
                        <p className="small text-muted mb-2">
                            {t("The export will be encrypted with AES-256-GCM. Keep the passphrase safe.")}{" "}
                            {t("To restore it, enter the same passphrase and choose Import encrypted backup.")}
                        </p>
                        <div className="row g-2 align-items-end">
                            <div className="col-12 col-sm-auto">
                                <label htmlFor="encryptPassphrase" className="form-label small mb-1">{t("Passphrase")}</label>
                                <PasswordInput
                                    id="encryptPassphrase"
                                    placeholder={t("Passphrase")}
                                    width={240}
                                />
                            </div>
                            <div className="col-auto d-flex gap-2 flex-wrap">
                                <button
                                    type="button"
                                    className="btn btn-outline-warning btn-sm"
                                    disabled={!!transfer.busy || !transfer.caps.fileTransferSupported}
                                    data-testid="settings-export-encrypted"
                                    onClick={() => transfer.exportEncrypted(document.getElementById("encryptPassphrase")?.value || "")}
                                >
                                    <TransferLabel active={transfer.busy === "exportEncrypted"} icon="bi-lock">{t("Export Encrypted")}</TransferLabel>
                                </button>
                                <button
                                    type="button"
                                    className="btn btn-outline-danger btn-sm"
                                    disabled={!!transfer.busy || !transfer.caps.fileTransferSupported}
                                    data-testid="settings-import-encrypted"
                                    onClick={() => transfer.importEncrypted(document.getElementById("encryptPassphrase")?.value || "")}
                                >
                                    <TransferLabel active={transfer.busy === "importEncrypted"} icon="bi-unlock">{t("Import encrypted backup")}</TransferLabel>
                                </button>
                            </div>
                        </div>
                    </div>
                </div>

                {/* Notification Preferences */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-bell me-2" aria-hidden="true"></i>{t("Notification Preferences")}</h2>
                    </div>
                    <div className="card-body">
                        <NotificationPreferencesPanel />
                    </div>
                </div>

                {/* Diagnostics */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-clipboard2-pulse me-2" aria-hidden="true"></i>{t("Diagnostics")}</h2>
                    </div>
                    <div className="card-body">
                        <p className="card-text small text-muted">
                            {t("Generate a diagnostic bundle for troubleshooting. This package does NOT contain personal data or project contents.")}
                        </p>
                        <button className="btn btn-outline-info" onClick={async () => {
                            try {
                                const blob = await librepm.diagnosticsGenerate();
                                const a = document.createElement("a");
                                a.href = URL.createObjectURL(blob);
                                a.download = `librepm-diagnostics-${new Date().toISOString().split("T")[0]}.zip`;
                                a.click();
                                URL.revokeObjectURL(a.href);
                                toast.success(t("Diagnostics bundle generated"));
                            } catch (e) {
                                toast.error(labelled(t("Error"), e.message));
                            }
                        }}>
                            <i className="bi bi-download me-2"></i>
                            {t("Generate Diagnostics Bundle")}
                        </button>
                    </div>
                </div>

                {/* Bug Report */}
                <div className="card mb-4">
                    <div className="card-header">
                        <h2><i className="bi bi-bug me-2" aria-hidden="true"></i>{t("Bug Report")}</h2>
                    </div>
                    <div className="card-body">
                        <p className="card-text small text-muted">
                            {t("Found a bug? Help us improve LibrePM by reporting it!")}
                        </p>
                        <button type="button" className="btn btn-outline-secondary" onClick={handleBugReport}>
                            <i className="bi bi-envelope me-2" aria-hidden="true"></i>
                            {t("Report a Bug")}
                        </button>
                    </div>
                </div>

                {/* Info */}
                <div className="card mb-4">
                    <div className="card-header d-flex align-items-center justify-content-between gap-2">
                        <h2><i className="bi bi-info-circle me-2" aria-hidden="true"></i>{t("Information")}</h2>
                        <span className="badge bg-primary-subtle text-primary border border-primary-subtle">
                            v{__APP_VERSION__}
                        </span>
                    </div>
                    <div className="card-body">
                        <div className="d-grid gap-2">
                            <div className="d-flex justify-content-between gap-3">
                                <span className="text-muted">{t("Version")}</span>
                                <span className="fw-semibold text-end">LibrePM v{__APP_VERSION__}</span>
                            </div>
                            <div className="d-flex justify-content-between gap-3">
                                <span className="text-muted">{t("Copyright")}</span>
                                <span className="text-end">© Lorenzo DM 2026</span>
                            </div>
                            <div className="d-flex justify-content-between gap-3">
                                <span className="text-muted">{t("License")}</span>
                                <span className="text-end">AGPLv3</span>
                            </div>
                            <div className="d-flex justify-content-between gap-3">
                                <span className="text-muted">{t("Website")}</span>
                                <a className="text-end" href="https://www.lorenzodm.it" target="_blank" rel="noopener noreferrer">
                                    https://www.lorenzodm.it
                                </a>
                            </div>
                            <div className="d-flex justify-content-between gap-3">
                                <span className="text-muted">{t("Support")}</span>
                                <span className="text-end">{t("If you like LibrePM, please consider supporting its development!")}</span>
                            </div>
                            <div className="d-flex justify-content-between gap-3">
                                <span className="text-muted">{t("Platform")}</span>
                                <span className="text-end">{librepm.isElectron() ? t("Desktop (Electron)") : t("Web")}</span>
                            </div>
                            <a
                                className="btn btn-outline-primary btn-sm align-self-start mt-2"
                                href={DONATION_URL}
                                target="_blank"
                                rel="noopener noreferrer"
                            >
                                <i className="bi bi-heart me-1"></i>
                                {t("Donations")}
                            </a>
                        </div>
                    </div>
                </div>

                {/* Your Data / Privacy */}
                <div className="card">
                    <div className="card-header">
                        <h2><i className="bi bi-shield-lock me-2" aria-hidden="true"></i>{t("Your Data")}</h2>
                    </div>
                    <div className="card-body">
                        <p className="text-muted small mb-3">{t("Manage your personal data and privacy preferences.")}</p>
                        <div className="d-flex gap-2 flex-wrap">
                            <button className="btn btn-outline-primary btn-sm"
                                onClick={async () => {
                                    try {
                                        await librepm.complianceDsrCreate({ userId: currentUser?.id, requestType: 'EXPORT', description: 'User data export request' });
                                        toast.success(t("Data export requested"));
                                    } catch (e) { toast.error(labelled(t("Error"), e.message)); }
                                }}>
                                <i className="bi bi-download me-1"></i>{t("Export My Data")}
                            </button>
                            <button className="btn btn-outline-warning btn-sm"
                                onClick={async () => {
                                    const confirmed = await modal.confirm({
                                        title: t("Request Data Deletion"),
                                        message: t("Are you sure you want to request data deletion? This action cannot be undone."),
                                        danger: true, confirmLabel: t("Request Data Deletion"),
                                    });
                                    if (!confirmed) return;
                                    try {
                                        await librepm.complianceDsrCreate({ userId: currentUser?.id, requestType: 'DELETE', description: 'User data deletion request' });
                                        toast.success(t("Deletion request submitted"));
                                    } catch (e) { toast.error(labelled(t("Error"), e.message)); }
                                }}>
                                <i className="bi bi-trash me-1"></i>{t("Request Data Deletion")}
                            </button>
                        </div>
                    </div>
                </div>
            </fieldset>
        </div>
    );
}

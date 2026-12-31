import { useCallback, useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import { languageCode } from "../languages.js";
import { localDay } from "../utils/time-tracking.js";
import { orEmpty } from "../utils/load-failed.js";

/**
 * The Reports page of Analytics: choose a report, its project and period, a format, and download it; a choice can be
 * saved (a saved view of type REPORT) and marked as a favourite. The server checks every value again.
 */
const KINDS = [
    { id: "budget", permission: "BUDGET_READ", module: "finance" },
    { id: "time-cost", permission: "BUDGET_READ", module: "finance" },
    { id: "grants", permission: "GRANT_READ", module: "grants" },
    { id: "portfolio", module: "portfolio" },
];
const FORMATS = ["ods", "xlsx", "pdf", "csv", "markdown"];

const startOfYear = () => `${new Date().getFullYear()}-01-01`;
const todayIso = () => localDay(new Date());
const parse = (view) => {
    try { return JSON.parse(view.filtersJson || "{}"); } catch { return {}; }
};

export default function ReportsPanel({ shell, projects }) {
    const { t, i18n } = useTranslation();
    const ids = useId();
    const modal = useModal();
    const savedHeading = useRef(null);
    const [kind, setKind] = useState("budget");
    const [projectId, setProjectId] = useState(shell?.currentProject?.id || projects[0]?.id || "");
    const [from, setFrom] = useState(startOfYear());
    const [to, setTo] = useState(todayIso());
    const [format, setFormat] = useState("ods");
    const [busy, setBusy] = useState(false);
    const [name, setName] = useState("");
    const [saved, setSaved] = useState([]);
    const [message, setMessage] = useState("");
    const can = useProjectPermissions(projectId, shell?.currentUser?.id);
    const modules = shell?.workspaceModules || {};

    const available = KINDS.filter((k) => !k.module || modules[k.module] !== false);
    const allowed = (k) => !k.permission || (projectId && can(k.permission));
    const current = available.find((k) => k.id === kind) || available[0];
    const needsProject = current?.id !== "portfolio";
    const periodInvalid = current?.id === "time-cost" && (!from || !to || to < from);
    const ready = Boolean(current) && !busy && allowed(current) && !periodInvalid && (!needsProject || projectId);

    const loadSaved = useCallback(() => {
        librepm.savedViewsList()
            .then((views) => setSaved(views.filter((v) => v.viewType === "REPORT")
                .sort((a, b) => Number(Boolean(parse(b).favorite)) - Number(Boolean(parse(a).favorite)) || a.name.localeCompare(b.name))))
            .catch((error) => setSaved(orEmpty([])(error)));
    }, []);
    useEffect(loadSaved, [loadSaved]);

    // With finance, grants and portfolio all switched off (as in the personal profile) there is no report to offer.
    if (!current) {
        return (
            <section className="time-panel" aria-labelledby={`${ids}-title`}>
                <h2 className="time-panel-title" id={`${ids}-title`}><i className="bi bi-file-earmark-spreadsheet" aria-hidden="true"></i>{t("reports.title")}</h2>
                <p className="dash-empty">{t("reports.noneAvailable")}</p>
            </section>
        );
    }

    const filters = () => ({ kind: current.id, format, ...(current.id === "time-cost" ? { from, to } : {}) });

    const download = async (choice = { ...filters(), projectId }) => {
        setBusy(true);
        setMessage("");
        try {
            await librepm.reportDownload(choice.kind, { ...choice, lang: languageCode(i18n.language) });
            setMessage(t("reports.downloaded"));
        } catch (e) {
            toast.error(e.status === 403 ? t("reports.forbidden") : `${t("reports.failed")} ${e.message || ""}`.trim());
        } finally {
            setBusy(false);
        }
    };

    const saveFailed = (e) => toast.error(`${t("reports.saveFailed")} ${e.message || ""}`.trim());

    const save = async (event) => {
        event.preventDefault();
        if (!name.trim()) return;
        try {
            await librepm.savedViewsCreate({ name: name.trim(), viewType: "REPORT", projectId: needsProject ? projectId : null,
                filtersJson: JSON.stringify(filters()) });
            setName("");
            setMessage(t("reports.saved"));
            loadSaved();
        } catch (e) {
            toast.error(`${t("reports.createFailed")} ${e.message || ""}`.trim());
        }
    };

    const toggleFavorite = async (view) => {
        const next = { ...parse(view), favorite: !parse(view).favorite };
        try {
            await librepm.savedViewsUpdate(view.id, { filtersJson: JSON.stringify(next) });
            loadSaved();
        } catch (e) {
            saveFailed(e);
        }
    };

    const remove = async (view) => {
        const ok = await modal.confirm({ title: t("reports.deleteTitle"), name: view.name, message: t("reports.deleteHelp"),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.savedViewsDelete(view.id);
            setMessage(t("reports.removed", { name: view.name }));
            loadSaved();
        } catch (e) {
            saveFailed(e);
        }
        // Its button is gone: the keyboard goes on from the list.
        savedHeading.current?.focus();
    };

    const use = (view) => {
        const f = parse(view);
        if (f.kind) setKind(f.kind);
        if (view.projectId) setProjectId(view.projectId);
        if (f.format) setFormat(f.format);
        if (f.from) setFrom(f.from);
        if (f.to) setTo(f.to);
        setMessage(t("reports.loaded", { name: view.name }));
    };

    const projectName = (id) => projects.find((p) => p.id === id)?.name;

    return (
        <div className="rep-layout">
            <section className="time-panel" aria-labelledby={`${ids}-title`}>
                <h2 className="time-panel-title" id={`${ids}-title`}><i className="bi bi-file-earmark-spreadsheet" aria-hidden="true"></i>{t("reports.title")}</h2>
                <form className="rep-form" onSubmit={(e) => { e.preventDefault(); if (ready) download(); }}>
                    <fieldset className="rep-kinds">
                        <legend className="rep-label">{t("reports.kind")}</legend>
                        {available.map((k) => {
                            const blocked = Boolean(k.permission) && Boolean(projectId) && !can(k.permission);
                            return (
                                <label key={k.id} className={`rep-kind${current.id === k.id ? " is-selected" : ""}`}>
                                    <input type="radio" name={`${ids}-kind`} value={k.id} checked={current.id === k.id}
                                        onChange={() => setKind(k.id)} aria-labelledby={`${ids}-${k.id}-name`} aria-describedby={`${ids}-${k.id}-help`} />
                                    <span className="rep-kind-name" id={`${ids}-${k.id}-name`}>{t(`reports.kind.${k.id}`)}</span>
                                    <span className="rep-kind-help" id={`${ids}-${k.id}-help`}>
                                        {blocked ? t("reports.notAllowed") : t(`reports.kind.${k.id}.help`)}
                                    </span>
                                </label>
                            );
                        })}
                    </fieldset>

                    <div className="rep-fields">
                        {needsProject && (
                            <div>
                                <label className="rep-label" htmlFor={`${ids}-project`}>{t("Project")}</label>
                                <select id={`${ids}-project`} className="form-select form-select-sm" value={projectId} onChange={(e) => setProjectId(e.target.value)}>
                                    <option value="">{t("Select a project")}…</option>
                                    {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
                                </select>
                            </div>
                        )}
                        {current.id === "time-cost" && (
                            <>
                                <div>
                                    <label className="rep-label" htmlFor={`${ids}-from`}>{t("reports.from")}</label>
                                    <input id={`${ids}-from`} type="date" className="form-control form-control-sm" value={from} onChange={(e) => setFrom(e.target.value)}
                                        aria-invalid={periodInvalid || undefined} aria-describedby={periodInvalid ? `${ids}-period-error` : undefined} />
                                </div>
                                <div>
                                    <label className="rep-label" htmlFor={`${ids}-to`}>{t("reports.to")}</label>
                                    <input id={`${ids}-to`} type="date" className="form-control form-control-sm" value={to} onChange={(e) => setTo(e.target.value)}
                                        aria-invalid={periodInvalid || undefined} aria-describedby={periodInvalid ? `${ids}-period-error` : undefined} />
                                </div>
                                {periodInvalid && <p className="rep-error" id={`${ids}-period-error`}>{t("reports.periodInvalid")}</p>}
                            </>
                        )}
                    </div>

                    <fieldset className="rep-formats">
                        <legend className="rep-label">{t("reports.format")}</legend>
                        {FORMATS.map((f) => (
                            <label key={f} className={`rep-format${format === f ? " is-selected" : ""}`}>
                                <input type="radio" name={`${ids}-format`} value={f} checked={format === f} onChange={() => setFormat(f)} />
                                {t(`reports.format.${f}`)}
                            </label>
                        ))}
                    </fieldset>

                    <div className="rep-actions">
                        <button type="submit" className="btn btn-primary btn-sm" disabled={!ready}>
                            <i className="bi bi-download me-1" aria-hidden="true"></i>{busy ? t("reports.preparing") : t("reports.download")}
                        </button>
                    </div>
                </form>

                <form className="rep-save" onSubmit={save}>
                    <label className="rep-label" htmlFor={`${ids}-name`}>{t("reports.saveAs")}</label>
                    <div className="rep-save-row">
                        <input id={`${ids}-name`} className="form-control form-control-sm" maxLength={128} value={name} onChange={(e) => setName(e.target.value)} />
                        <button type="submit" className="btn btn-outline-primary btn-sm" disabled={!name.trim() || (needsProject && !projectId) || periodInvalid}>{t("reports.save")}</button>
                    </div>
                </form>
                <p className="visually-hidden" role="status" aria-live="polite">{message}</p>
            </section>

            <section className="time-panel" aria-labelledby={`${ids}-saved`} data-testid="saved-reports">
                <h2 className="time-panel-title" id={`${ids}-saved`} ref={savedHeading} tabIndex={-1}><i className="bi bi-star" aria-hidden="true"></i>{t("reports.savedTitle")}</h2>
                {saved.length === 0 ? <p className="dash-empty">{t("reports.noneSaved")}</p> : (
                    <ul className="dash-list">
                        {saved.map((view) => {
                            const f = parse(view);
                            const favorite = Boolean(f.favorite);
                            return (
                                <li key={view.id} className="dash-row" data-testid="saved-report">
                                    <div>
                                        <span className="dash-row-title">{view.name}</span>
                                        <span className="dash-row-meta">
                                            {[t(`reports.kind.${f.kind}`), projectName(view.projectId), f.from && f.to ? `${f.from} – ${f.to}` : null,
                                                f.format ? t(`reports.format.${f.format}`) : null].filter(Boolean).join(" · ")}
                                        </span>
                                    </div>
                                    <div className="rep-saved-actions">
                                        <button type="button" className="btn btn-sm jl-cmd-btn" aria-pressed={favorite} onClick={() => toggleFavorite(view)}
                                            aria-label={t("reports.favorite", { name: view.name })} title={t("reports.favorite", { name: view.name })}>
                                            <i className={`bi ${favorite ? "bi-star-fill" : "bi-star"}`} aria-hidden="true"></i>
                                        </button>
                                        <button type="button" className="btn btn-sm jl-cmd-btn" onClick={() => use(view)}
                                            aria-label={t("reports.use", { name: view.name })} title={t("reports.use", { name: view.name })}>
                                            <i className="bi bi-sliders" aria-hidden="true"></i>
                                        </button>
                                        <button type="button" className="btn btn-sm jl-cmd-btn" disabled={busy} onClick={() => download({ ...f, projectId: view.projectId })}
                                            aria-label={t("reports.downloadNamed", { name: view.name })} title={t("reports.downloadNamed", { name: view.name })}>
                                            <i className="bi bi-download" aria-hidden="true"></i>
                                        </button>
                                        <button type="button" className="btn btn-sm jl-cmd-btn" onClick={() => remove(view)}
                                            aria-label={t("reports.delete", { name: view.name })} title={t("reports.delete", { name: view.name })}>
                                            <i className="bi bi-trash" aria-hidden="true"></i>
                                        </button>
                                    </div>
                                </li>
                            );
                        })}
                    </ul>
                )}
            </section>
        </div>
    );
}

import { useState, useEffect, useCallback, useRef } from "react";
import DossierHeader from "../components/DossierHeader.jsx";
import { librepm } from "@api/librepm.js";
import { toast } from "react-toastify";
import EstimatesWidget from "../components/EstimatesWidget.jsx";
import FocusHeatmapWidget from "../components/FocusHeatmapWidget.jsx";
import ProjectNotesWidget from "../components/ProjectNotesWidget.jsx";
import EffortVarianceWidget from "../components/EffortVarianceWidget.jsx";
import PendingApprovalsWidget from "../components/PendingApprovalsWidget.jsx";
import FundingCoverageWidget from "../components/FundingCoverageWidget.jsx";
import AttachmentsPanel from "../components/AttachmentsPanel.jsx";
import StatusChip from "../components/StatusChip.jsx";
import { useTranslation } from "react-i18next";
import { useModal } from "../hooks/useModal.js";
import { localeTag, labelled } from "../utils/format.js";
import { money } from "../utils/finance.js";
import { orEmpty } from "../utils/load-failed.js";

/**
 * The dashboard: widgets the person chooses and orders (saved for them in the backend), fed by the metric registry.
 * Indicator tiles and the budget and grant panels describe the project in focus; project health and the late lists
 * cover every project the person reads. Archived projects and the project files stay below the widgets.
 */

// What a new dashboard shows, in order. Restoring the default layout comes back here.
const DEFAULT_WIDGETS = [
    "kpi:completion", "kpi:overdue_tasks", "kpi:late_milestones", "kpi:high_risks",
    "project_health", "overdue_list", "late_milestones", "budget", "funding", "obligations",
    "focus", "estimates", "effort_variance", "approvals", "notes",
];
const KPI = "kpi:";
const LEVEL_TONE = { OK: "success", WARNING: "warning", CRITICAL: "danger" };
const SEVERITY = { NONE: 0, OK: 1, WARNING: 2, CRITICAL: 3 };
const SIZE = { focus: "wide", estimates: "narrow", effort_variance: "full", approvals: "full", notes: "full" };

const byId = (metrics) => Object.fromEntries((metrics || []).map((m) => [m.id, m]));
const sizeOf = (id) => (id.startsWith(KPI) ? "tile" : SIZE[id] || "half");

export default function Dashboard({ shell }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [activeProjects, setActiveProjects] = useState([]);
    const [completedProjects, setCompletedProjects] = useState([]);
    const [portfolio, setPortfolio] = useState([]);
    const [late, setLate] = useState(null);
    const [projectMetrics, setProjectMetrics] = useState(null);
    const [layout, setLayout] = useState(null);
    const [available, setAvailable] = useState([]);
    const [layoutLoaded, setLayoutLoaded] = useState(false);
    const [editing, setEditing] = useState(false);
    const [announcement, setAnnouncement] = useState("");
    const [loading, setLoading] = useState(true);
    const [selectedProjectId, setSelectedProjectId] = useState(shell?.currentProject?.id || "");
    const welcomeShown = useRef(false);
    const addRef = useRef(null);

    const widgets = layout ?? DEFAULT_WIDGETS.filter((id) => available.length === 0 || available.includes(id));
    const name = useCallback((id) => (id.startsWith(KPI) ? t(`metric.${id.slice(KPI.length)}`) : t(`dashboard.widget.${id}`)), [t]);

    // A notification (e.g. a new project file) can ask to show a given project.
    const navContext = shell?.navContext;
    const loadData = useCallback(async () => {
        try {
            setLoading(true);
            const [active, archived, metrics, overdue] = await Promise.all([
                librepm.projectsList({ archived: false }),
                librepm.projectsList({ archived: true }),
                librepm.metricsPortfolio(),
                librepm.portfolioLate(),
            ]);
            setActiveProjects(active);
            setCompletedProjects(archived);
            setPortfolio(metrics);
            setLate(overdue);
            return active.length;
        } catch (e) {
            console.error("[Dashboard] Could not load the dashboard:", e);
            toast.error(t("Error loading dashboard"));
        } finally {
            setLoading(false);
        }
    }, [t]);

    useEffect(() => {
        librepm.dashboardLayoutGet()
            .then((saved) => { setAvailable(saved.available || []); setLayout(saved.widgets ?? null); })
            .catch((error) => setAvailable(orEmpty([])(error)))
            // The saved layout shows straight away, without the default one first.
            .finally(() => setLayoutLoaded(true));
    }, []);

    useEffect(() => {
        if (shell?.currentProject?.id) setSelectedProjectId(shell.currentProject.id);
    }, [shell?.currentProject, navContext]);

    useEffect(() => {
        setProjectMetrics(null);
        if (!selectedProjectId) return undefined;
        let current = true;
        librepm.metricsProject(selectedProjectId)
            .then((metrics) => { if (current) setProjectMetrics(byId(metrics)); })
            .catch((error) => { orEmpty()(error); if (current) setProjectMetrics({}); });
        return () => { current = false; };
    }, [selectedProjectId]);

    useEffect(() => {
        shell?.setTitle?.(t("Dashboard"));
        shell?.setHeaderActions?.(
            <div className="d-flex gap-2 align-items-center">
                <button type="button" className="btn jl-cmd-btn" onClick={() => setEditing((on) => !on)} aria-pressed={editing}>
                    <i className="bi bi-grid-1x2" aria-hidden="true"></i>
                    <span className="ms-2">{t("dashboard.customize")}</span>
                </button>
                <button type="button" className="btn jl-cmd-btn" onClick={loadData} title={t("Refresh")} aria-label={t("Refresh")}>
                    <i className="bi bi-arrow-clockwise" aria-hidden="true"></i>
                </button>
            </div>
        );
        shell?.setRightPanel?.(null);
        return () => { shell?.setHeaderActions?.(null); };
    }, [shell, t, loadData, editing]);

    useEffect(() => {
        loadData().then((projectCount) => {
            // Welcome toast on the first visit without projects (one-shot): it asks to create the first one.
            if (!welcomeShown.current) {
                welcomeShown.current = true;
                const key = "librepm_welcome_shown";
                if (projectCount === 0 && !localStorage.getItem(key)) {
                    localStorage.setItem(key, "1");
                    toast.info(t("welcome_first_login"), { autoClose: 6000 });
                }
            }
        });
    }, [loadData, t]);

    const save = (next, message) => {
        const before = layout;
        setLayout(next);
        setAnnouncement(message);
        librepm.dashboardLayoutSave(next).catch(() => {
            setLayout(before);
            toast.error(t("dashboard.saveFailed"));
        });
    };

    const move = (id, step) => {
        const from = widgets.indexOf(id);
        const to = from + step;
        if (to < 0 || to >= widgets.length) return;
        const next = [...widgets];
        next.splice(from, 1);
        next.splice(to, 0, id);
        save(next, t("dashboard.moved", { name: name(id), position: to + 1, count: next.length }));
        // The focus follows the widget; at either end it moves to the button that still works.
        requestAnimationFrame(() => {
            const cell = document.querySelector(`[data-widget="${id}"]`);
            const wanted = cell?.querySelector(`[data-move="${step}"]`);
            (wanted && !wanted.disabled ? wanted : cell?.querySelector(`[data-move="${-step}"]`))?.focus();
        });
    };

    const remove = (id) => {
        save(widgets.filter((w) => w !== id), t("dashboard.removed", { name: name(id) }));
        requestAnimationFrame(() => addRef.current?.focus());
    };

    const add = (id) => {
        if (!id || widgets.includes(id)) return;
        save([...widgets, id], t("dashboard.added", { name: name(id) }));
    };

    const restore = async () => {
        try {
            await librepm.dashboardLayoutReset();
            setLayout(null);
            setAnnouncement(t("dashboard.restored"));
        } catch {
            toast.error(t("dashboard.saveFailed"));
        }
    };

    const handleRestoreProject = async (project) => {
        const confirmed = await modal.confirm({ title: t("Reopen project") + ` "${project.name}"?`, confirmLabel: t("Reopen") });
        if (!confirmed) return;
        try {
            await librepm.projectsSetArchived(project.id, false);
            toast.success(t("Project reopened"));
            loadData();
        } catch (e) {
            toast.error(labelled(t("Error reopening project"), e.message));
        }
    };

    const focusProject = (projectId) => {
        setSelectedProjectId(projectId);
        const project = activeProjects.find((p) => p.id === projectId);
        if (project) shell?.setCurrentProject?.(project);
    };

    if (loading || !layoutLoaded) {
        return (
            <div className="d-flex justify-content-center align-items-center py-5">
                <div className="spinner-border text-primary" role="status">
                    <span className="visually-hidden">{t("Loading")}</span>
                </div>
            </div>
        );
    }

    const addable = available.filter((id) => !widgets.includes(id));
    const render = (id) => {
        if (id.startsWith(KPI)) return <KpiTile id={id.slice(KPI.length)} name={name(id)} metrics={projectMetrics} projectId={selectedProjectId} />;
        switch (id) {
            case "project_health": return <ProjectHealth portfolio={portfolio} onFocus={focusProject} />;
            case "overdue_list": return <LateList id={id} title={name(id)} icon="bi-alarm" items={late?.overdue} total={late?.overdueTotal}
                empty={t("No overdue tasks. Great job!")} onSeeAll={() => shell?.navigate?.("planner")} />;
            case "late_milestones": return <LateList id={id} title={name(id)} icon="bi-flag" items={late?.lateMilestones} total={late?.lateMilestonesTotal}
                empty={t("dashboard.noLateMilestones")} onSeeAll={() => shell?.navigate?.("gantt")} />;
            case "budget": return <BudgetPanel metrics={projectMetrics} projectId={selectedProjectId} onOpen={() => shell?.navigate?.("finance", { tab: "budget" })} />;
            case "funding": return shell?.workspaceModules?.finance === false ? null : <FundingCoverageWidget shell={shell} projectId={selectedProjectId} />;
            case "obligations": return <ObligationsPanel metrics={projectMetrics} projectId={selectedProjectId} onOpen={() => shell?.navigate?.("grants", { tab: "obligations" })} />;
            case "focus": return <FocusHeatmapWidget />;
            case "estimates": return <EstimatesWidget />;
            case "effort_variance": return <EffortVarianceWidget projectId={selectedProjectId} />;
            case "approvals": return (
                <section className="time-panel" aria-labelledby="dash-approvals-title">
                    <h2 className="time-panel-title" id="dash-approvals-title"><i className="bi bi-clipboard-check" aria-hidden="true"></i>{name(id)}</h2>
                    <PendingApprovalsWidget />
                </section>
            );
            case "notes": return (
                <section className="time-panel p-0" aria-labelledby="dash-notes-title">
                    <h2 className="time-panel-title dash-panel-pad" id="dash-notes-title"><i className="bi bi-journal-text" aria-hidden="true"></i>{name(id)}</h2>
                    <ProjectNotesWidget projectId={selectedProjectId}
                        onNavigateToNotes={(note) => shell.navigate("notes", { projectId: selectedProjectId, noteId: note?.id })} />
                </section>
            );
            default: return null;
        }
    };

    return (
        <div className="dashboard-page container-fluid py-4">
            <DossierHeader project={shell?.currentProject} />

            {/* The project in focus, in its own panel: it chooses the project of the tiles, panels and files below. */}
            <div className="card dash-toolbar">
                <label className="dash-focus" htmlFor="dash-project">
                    <span>{t("dashboard.projectInFocus")}</span>
                    <select id="dash-project" className="form-select form-select-sm" value={selectedProjectId} onChange={(e) => focusProject(e.target.value)}>
                        <option value="">{t("Select a project")}…</option>
                        {activeProjects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
                    </select>
                </label>
            </div>

            {editing && (
                <section className="dash-edit" aria-labelledby="dash-edit-title" data-testid="dashboard-editor">
                    <div>
                        <h2 className="dash-edit-title" id="dash-edit-title">{t("dashboard.customize")}</h2>
                        <p className="dash-edit-help">{t("dashboard.customizeHelp")}</p>
                    </div>
                    <form className="dash-edit-actions" onSubmit={(e) => { e.preventDefault(); add(addRef.current?.value); }}>
                        <label className="visually-hidden" htmlFor="dash-add">{t("dashboard.addWidget")}</label>
                        <select id="dash-add" ref={addRef} className="form-select form-select-sm" disabled={addable.length === 0} defaultValue="">
                            <option value="" disabled>{addable.length === 0 ? t("dashboard.allPlaced") : t("dashboard.addWidget")}</option>
                            {addable.some((id) => id.startsWith(KPI)) && (
                                <optgroup label={t("dashboard.group.kpi")}>
                                    {addable.filter((id) => id.startsWith(KPI)).map((id) => <option key={id} value={id}>{name(id)}</option>)}
                                </optgroup>
                            )}
                            {addable.some((id) => !id.startsWith(KPI)) && (
                                <optgroup label={t("dashboard.group.panels")}>
                                    {addable.filter((id) => !id.startsWith(KPI)).map((id) => <option key={id} value={id}>{name(id)}</option>)}
                                </optgroup>
                            )}
                        </select>
                        <button type="submit" className="btn btn-sm btn-primary" disabled={addable.length === 0}>{t("dashboard.add")}</button>
                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={restore} disabled={layout === null}>{t("dashboard.restoreDefault")}</button>
                        <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => setEditing(false)}>{t("dashboard.done")}</button>
                    </form>
                </section>
            )}
            <p className="visually-hidden" role="status" aria-live="polite">{announcement}</p>

            {widgets.length === 0 ? (
                <p className="dash-empty">{t("dashboard.empty")}</p>
            ) : (
                <div className="dash-grid" data-testid="dashboard-grid">
                    {widgets.map((id, index) => (
                        <div key={id} className={`dash-cell dash-${sizeOf(id)}${editing ? " is-editing" : ""}`} data-widget={id}>
                            {editing && (
                                <div className="dash-cell-tools" role="group" aria-label={name(id)}>
                                    <span className="dash-cell-name">{name(id)}</span>
                                    <button type="button" className="btn btn-sm jl-cmd-btn" data-move="-1" disabled={index === 0}
                                        onClick={() => move(id, -1)} aria-label={t("dashboard.moveEarlier", { name: name(id) })} title={t("dashboard.moveEarlier", { name: name(id) })}>
                                        <i className="bi bi-arrow-up" aria-hidden="true"></i>
                                    </button>
                                    <button type="button" className="btn btn-sm jl-cmd-btn" data-move="1" disabled={index === widgets.length - 1}
                                        onClick={() => move(id, 1)} aria-label={t("dashboard.moveLater", { name: name(id) })} title={t("dashboard.moveLater", { name: name(id) })}>
                                        <i className="bi bi-arrow-down" aria-hidden="true"></i>
                                    </button>
                                    <button type="button" className="btn btn-sm jl-cmd-btn" onClick={() => remove(id)}
                                        aria-label={t("dashboard.remove", { name: name(id) })} title={t("dashboard.remove", { name: name(id) })}>
                                        <i className="bi bi-x-lg" aria-hidden="true"></i>
                                    </button>
                                </div>
                            )}
                            {render(id)}
                        </div>
                    ))}
                </div>
            )}

            {/* Project files: shared with members through the database */}
            <div className="card shadow-sm mt-4" data-testid="project-files-card">
                <div className="card-body">
                    <AttachmentsPanel projectId={selectedProjectId || null} title={t("Project files")} />
                </div>
            </div>

            {completedProjects.length > 0 && (
                <section className="time-panel mt-4" aria-labelledby="dash-archived-title">
                    <h2 className="time-panel-title" id="dash-archived-title"><i className="bi bi-archive" aria-hidden="true"></i>{t("Completed / Archived Projects")}</h2>
                    <ul className="dash-list">
                        {completedProjects.map((p) => (
                            <li key={p.id} className="dash-row">
                                <div>
                                    <span className="dash-row-title">{p.name}</span>
                                    <span className="dash-row-meta">{t("Archived on")} {new Date(p.updatedAt).toLocaleDateString(localeTag())}</span>
                                </div>
                                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => handleRestoreProject(p)}
                                    title={t("Reopen")} aria-label={`${t("Reopen")} ${p.name}`}>
                                    <i className="bi bi-arrow-counterclockwise" aria-hidden="true"></i>
                                </button>
                            </li>
                        ))}
                    </ul>
                </section>
            )}
        </div>
    );
}

/** A metric value in the reader's language: percentages, days and hours with their unit, money in its currency. */
function formatMetric(t, metric) {
    if (!metric || metric.value === null || metric.value === undefined) return null;
    const locale = localeTag();
    switch (metric.unit) {
        case "PERCENT": return (metric.value / 100).toLocaleString(locale, { style: "percent", maximumFractionDigits: 0 });
        case "DAYS": return t("metric.days", { count: Math.round(metric.value) });
        case "HOURS": return t("metric.hours", { value: metric.value.toLocaleString(locale, { maximumFractionDigits: 1 }) });
        case "MONEY": return money(metric.value, metric.currency);
        default: return metric.value.toLocaleString(locale, { maximumFractionDigits: 0 });
    }
}

function LevelChip({ level }) {
    const { t } = useTranslation();
    const tone = LEVEL_TONE[level];
    return tone ? <StatusChip tone={tone}>{t(`metric.level.${level}`)}</StatusChip> : null;
}

function KpiTile({ id, name, metrics, projectId }) {
    const { t } = useTranslation();
    const metric = metrics?.[id];
    const value = formatMetric(t, metric);
    let note = null;
    if (!projectId) note = t("dashboard.selectProject");
    else if (metrics && !metric) note = t("dashboard.notAvailable");
    else if (metric && value === null) note = t("metric.noData");
    return (
        <section className="dash-kpi" aria-labelledby={`kpi-${id}`} data-metric={id}>
            <h2 className="jl-kpi-label" id={`kpi-${id}`}>{name}</h2>
            <p className="jl-kpi-value">{value ?? "—"}</p>
            {note ? <p className="dash-kpi-note">{note}</p> : <LevelChip level={metric?.level} />}
        </section>
    );
}

/** Every active project the person reads, by name: its worst level and what makes it. No ranking. */
function ProjectHealth({ portfolio, onFocus }) {
    const { t } = useTranslation();
    return (
        <section className="time-panel" aria-labelledby="dash-health-title">
            <h2 className="time-panel-title" id="dash-health-title"><i className="bi bi-heart-pulse" aria-hidden="true"></i>{t("dashboard.widget.project_health")}</h2>
            {portfolio.length === 0 ? <p className="dash-empty">{t("No active projects.")}</p> : (
                <ul className="dash-list">
                    {portfolio.map((p) => {
                        const m = byId(p.metrics);
                        const shown = ["overdue_tasks", "late_milestones", "high_risks"].map((id) => m[id]).filter(Boolean);
                        const worst = shown.reduce((acc, x) => (SEVERITY[x.level] > SEVERITY[acc] ? x.level : acc), "NONE");
                        return (
                            <li key={p.projectId} className="dash-row" data-testid="project-health-row">
                                <div>
                                    <button type="button" className="btn btn-link dash-row-title p-0" onClick={() => onFocus(p.projectId)}>{p.name}</button>
                                    <span className="dash-row-meta">
                                        {[t("dashboard.health.overdue", { count: m.overdue_tasks?.value ?? 0 }),
                                            t("dashboard.health.milestones", { count: m.late_milestones?.value ?? 0 }),
                                            t("dashboard.health.risks", { count: m.high_risks?.value ?? 0 })].join(" · ")}
                                    </span>
                                </div>
                                <LevelChip level={worst} />
                            </li>
                        );
                    })}
                </ul>
            )}
        </section>
    );
}

function LateList({ id, title, icon, items, total, empty, onSeeAll }) {
    const { t } = useTranslation();
    const list = items || [];
    return (
        <section className="time-panel" aria-labelledby={`dash-${id}-title`} data-testid={`dash-${id}`}>
            <h2 className="time-panel-title" id={`dash-${id}-title`}>
                <i className={`bi ${icon}`} aria-hidden="true"></i>{title}
                <button type="button" className="btn btn-sm btn-link ms-auto" onClick={onSeeAll}>{t("See all")}</button>
            </h2>
            {list.length === 0 ? <p className="dash-empty">{empty}</p> : (
                <>
                    <ul className="dash-list">
                        {list.map((item) => (
                            <li key={item.id} className="dash-row">
                                <div>
                                    <span className="dash-row-title">{item.title}</span>
                                    <span className="dash-row-meta"><i className="bi bi-folder2 me-1" aria-hidden="true"></i>{item.projectName}</span>
                                </div>
                                <span className="dash-row-date">{new Date(`${item.due}T00:00:00`).toLocaleDateString(localeTag())}</span>
                            </li>
                        ))}
                    </ul>
                    {total > list.length && <p className="dash-row-meta mt-2 mb-0">{t("dashboard.showing", { shown: list.length, total })}</p>}
                </>
            )}
        </section>
    );
}

function BudgetPanel({ metrics, projectId, onOpen }) {
    const { t } = useTranslation();
    const planned = metrics?.budget_planned;
    const burn = metrics?.budget_burn;
    let body;
    if (!projectId) body = <p className="dash-empty">{t("dashboard.selectProject")}</p>;
    else if (!metrics) body = null;
    else if (!planned) body = <p className="dash-empty">{t("dashboard.budget.unavailable")}</p>;
    else if (planned.value === null) body = <p className="dash-empty">{t("dashboard.budget.none")}</p>;
    else {
        const used = Math.round(burn?.value ?? 0);
        const tone = { OK: "is-ok", WARNING: "is-warning", CRITICAL: "is-danger" }[burn?.level] || "";
        body = (
            <>
                <dl className="fin-summary">
                    {["budget_planned", "budget_actual", "budget_variance", "labour_hours", "labour_cost"].map((id) => metrics[id] && (
                        <div key={id}><dt>{t(`metric.${id}`)}</dt><dd>{formatMetric(t, metrics[id]) ?? "—"}</dd></div>
                    ))}
                </dl>
                <div className="fin-burn">
                    <div className="d-flex justify-content-between align-items-center">
                        <span className="dash-row-meta">{labelled(t("metric.budget_burn"), formatMetric(t, burn))}</span>
                        <LevelChip level={burn?.level} />
                    </div>
                    <div className="progress" role="progressbar" aria-label={t("metric.budget_burn")} aria-valuenow={Math.min(used, 100)} aria-valuemin={0} aria-valuemax={100} aria-valuetext={formatMetric(t, burn) ?? undefined}>
                        <div className={`progress-bar ${tone}`} style={{ width: `${Math.min(used, 100)}%` }}></div>
                    </div>
                </div>
            </>
        );
    }
    return (
        <section className="time-panel" aria-labelledby="dash-budget-title" data-testid="dash-budget">
            <h2 className="time-panel-title" id="dash-budget-title">
                <i className="bi bi-calculator" aria-hidden="true"></i>{t("dashboard.widget.budget")}
                {planned && <button type="button" className="btn btn-sm btn-link ms-auto" onClick={onOpen}>{t("dashboard.openBudget")}</button>}
            </h2>
            {body}
        </section>
    );
}

function ObligationsPanel({ metrics, projectId, onOpen }) {
    const { t } = useTranslation();
    const ids = ["obligations_due_soon", "obligations_overdue", "reports_overdue"];
    const shown = metrics ? ids.filter((id) => metrics[id]) : [];
    let body;
    if (!projectId) body = <p className="dash-empty">{t("dashboard.selectProject")}</p>;
    else if (!metrics) body = null;
    else if (shown.length === 0) body = <p className="dash-empty">{t("dashboard.grants.unavailable")}</p>;
    else body = (
        <ul className="dash-list">
            {shown.map((id) => (
                <li key={id} className="dash-row" data-metric={id}>
                    <span>{t(`metric.${id}`)}</span>
                    <span className="dash-row-figure">{formatMetric(t, metrics[id])}<LevelChip level={metrics[id].level} /></span>
                </li>
            ))}
        </ul>
    );
    return (
        <section className="time-panel" aria-labelledby="dash-obligations-title" data-testid="dash-obligations">
            <h2 className="time-panel-title" id="dash-obligations-title">
                <i className="bi bi-clipboard-check" aria-hidden="true"></i>{t("dashboard.widget.obligations")}
                {shown.length > 0 && <button type="button" className="btn btn-sm btn-link ms-auto" onClick={onOpen}>{t("dashboard.openGrants")}</button>}
            </h2>
            {body}
        </section>
    );
}

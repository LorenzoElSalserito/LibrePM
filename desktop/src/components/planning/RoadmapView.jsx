import { useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { localeTag, labelled, shortDay } from "../../utils/format.js";
import { roadmapMonths } from "../../utils/roadmap.js";

const KIND_ICON = { VERSION: "bi-box-seam", MILESTONE: "bi-diamond-fill", ITERATION: "bi-arrow-repeat" };
const KIND_LABEL = { VERSION: "Version", MILESTONE: "Milestone", ITERATION: "Iteration" };
const STATE_TONE = { PLANNED: "neutral", RELEASED: "success", ARCHIVED: "neutral", OPEN: "primary", DONE: "success",
    ACTIVE: "primary", CLOSED: "success" };
const EMPTY_VERSION = { name: "", targetDate: "", description: "" };

/**
 * Creates a version, or changes one when {@code version} is given. The form carries the whole version: an empty date
 * or description clears it.
 */
function VersionForm({ projectId, version = null, onSaved, onCancel }) {
    const { t } = useTranslation();
    const [form, setForm] = useState(version
        ? { name: version.name, targetDate: version.targetDate || "", description: version.description || "" }
        : EMPTY_VERSION);
    const [saving, setSaving] = useState(false);
    const set = (key) => (event) => setForm((current) => ({ ...current, [key]: event.target.value }));
    const id = (field) => `version-${field}${version ? `-${version.id}` : ""}`;
    const title = version ? t("Edit {{name}}", { name: version.name }) : t("New version");

    const submit = async (event) => {
        event.preventDefault();
        if (!form.name.trim()) return;
        setSaving(true);
        const data = { name: form.name.trim(), targetDate: form.targetDate || null, description: form.description.trim() || null };
        try {
            if (version) await librepm.versionsUpdate(projectId, version.id, data);
            else await librepm.versionsCreate(projectId, data);
            onSaved();
        } catch (error) {
            toast.error(labelled(version ? t("The version could not be changed") : t("Could not create the version"), error.message));
            setSaving(false);
        }
    };

    return (
        <form className="agile-sprint-form" onSubmit={submit} aria-label={title}>
            <div className="agile-form-grid">
                <label className="form-label" htmlFor={id("name")}>{t("Name")}</label>
                <input id={id("name")} className="form-control form-control-sm" value={form.name} onChange={set("name")} required maxLength={200} />
                <label className="form-label" htmlFor={id("target")}>{t("Planned release")}</label>
                <input id={id("target")} type="date" className="form-control form-control-sm" value={form.targetDate} onChange={set("targetDate")} />
                <label className="form-label" htmlFor={id("description")}>{t("Description")}</label>
                <input id={id("description")} className="form-control form-control-sm" value={form.description} onChange={set("description")} maxLength={2000} />
            </div>
            <div className="agile-actions">
                <button type="submit" className="btn btn-sm btn-primary" disabled={saving || !form.name.trim()}>
                    {version ? t("Save Changes") : t("Create version")}
                </button>
                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={onCancel}>{t("Cancel")}</button>
            </div>
        </form>
    );
}

function NewVersion({ projectId, onCreated }) {
    const { t } = useTranslation();
    const [open, setOpen] = useState(false);
    if (!open) {
        return (
            <button type="button" className="btn btn-sm btn-primary" onClick={() => setOpen(true)}>
                <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("New version")}
            </button>
        );
    }
    return <VersionForm projectId={projectId} onSaved={() => { setOpen(false); onCreated(); }} onCancel={() => setOpen(false)} />;
}

/** The versions of one project, with their figures and, for who may change them, edit, release, archive and delete. */
function VersionList({ projectId, versions, canWrite, onChanged }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [editing, setEditing] = useState(null);
    const act = async (call) => {
        try {
            await call();
            onChanged();
        } catch (error) {
            toast.error(labelled(t("The version could not be changed"), error.message));
        }
    };
    const remove = async (version) => {
        const ok = await modal.confirm({ title: t("Delete {{name}}?", { name: version.name }),
            message: t("Its tasks stay, without a version."), danger: true, confirmLabel: t("Delete") });
        if (ok) act(() => librepm.versionsDelete(projectId, version.id));
    };
    return (
        <section className="roadmap-versions" aria-labelledby="roadmap-versions-title">
            <div className="roadmap-section-head">
                <h2 id="roadmap-versions-title" className="h6 mb-0">{t("Versions")}</h2>
                {canWrite && <NewVersion projectId={projectId} onCreated={onChanged} />}
            </div>
            {versions.length === 0 ? (
                <p className="jl-muted small mb-0">{t("No versions yet. A version groups the tasks of a release.")}</p>
            ) : (
                <ul className="roadmap-version-list">
                    {versions.map((version) => (
                        <li key={version.id} data-testid="version-card">
                            {editing === version.id ? (
                                <VersionForm projectId={projectId} version={version} onCancel={() => setEditing(null)}
                                    onSaved={() => { setEditing(null); onChanged(); }} />
                            ) : (<>
                            <div className="roadmap-version-head">
                                <strong>{version.name}</strong>
                                <StatusChip tone={STATE_TONE[version.status]}>{t(`versionState.${version.status}`)}</StatusChip>
                            </div>
                            <div className="jl-muted small">
                                {version.status === "PLANNED"
                                    ? (version.targetDate ? t("Planned for {{date}}", { date: shortDay(version.targetDate) }) : t("No planned date"))
                                    : version.releasedOn ? t("Released on {{date}}", { date: shortDay(version.releasedOn) }) : t(`versionState.${version.status}`)}
                                {" · "}{t("{{done}} of {{total}} done", { done: version.doneCount, total: version.taskCount })}
                            </div>
                            {version.description && <p className="small mb-0">{version.description}</p>}
                            {canWrite && (
                                <div className="agile-actions">
                                    {version.status !== "ARCHIVED" && (
                                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setEditing(version.id)}
                                            aria-label={t("Edit {{name}}", { name: version.name })}>{t("Edit")}</button>
                                    )}
                                    {version.status === "PLANNED" && (
                                        <>
                                            <button type="button" className="btn btn-sm btn-outline-primary"
                                                onClick={() => act(() => librepm.versionsRelease(projectId, version.id))}>{t("Release")}</button>
                                            <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => remove(version)}
                                                aria-label={t("Delete {{name}}", { name: version.name })}>{t("Delete")}</button>
                                        </>
                                    )}
                                    {version.status === "RELEASED" && (
                                        <button type="button" className="btn btn-sm btn-outline-secondary"
                                            onClick={() => act(() => librepm.versionsArchive(projectId, version.id))}>{t("Archive")}</button>
                                    )}
                                </div>
                            )}
                            </>)}
                        </li>
                    ))}
                </ul>
            )}
        </section>
    );
}

/**
 * The roadmap: versions, milestones and iterations by month, for the current project or every project the person
 * reads. It shows the records where they live and copies nothing.
 */
export default function RoadmapView({ items, allProjects, projectId, versions, canWrite, onChanged }) {
    const { t } = useTranslation();
    const months = roadmapMonths(items, localeTag(), t("No date"));
    return (
        <div className="roadmap">
            <section className="roadmap-timeline" aria-labelledby="roadmap-title">
                <h2 id="roadmap-title" className="h6">{allProjects ? t("Roadmap of all projects") : t("Roadmap")}</h2>
                {months.length === 0 ? (
                    <p className="jl-muted small mb-0">{t("Nothing planned yet: versions, milestones and iterations appear here.")}</p>
                ) : months.map((month) => (
                    <section key={month.key} className="roadmap-month" aria-label={month.label}>
                        <h3 className="roadmap-month-title">{month.label}</h3>
                        <ul className="roadmap-items">
                            {month.items.map((item) => (
                                <li key={`${item.kind}-${item.id}`} className={`roadmap-item roadmap-${item.kind.toLowerCase()}`} data-testid="roadmap-item">
                                    <i className={`bi ${KIND_ICON[item.kind]}`} aria-hidden="true"></i>
                                    <div className="roadmap-item-body">
                                        <div>
                                            <span className="roadmap-kind">{t(KIND_LABEL[item.kind])}</span>{" "}
                                            <strong>{item.name}</strong>
                                            {allProjects && <span className="jl-muted"> · {item.projectName}</span>}
                                        </div>
                                        <div className="jl-muted small">
                                            {item.start
                                                ? (item.end && item.end !== item.start ? `${shortDay(item.start)} – ${shortDay(item.end)}` : shortDay(item.start))
                                                : t("No date")}
                                            {item.kind === "VERSION" && <> · {t("{{done}} of {{total}} done", { done: item.doneCount, total: item.taskCount })}</>}
                                        </div>
                                    </div>
                                    <StatusChip tone={STATE_TONE[item.status]}>{t(`roadmapState.${item.status}`)}</StatusChip>
                                </li>
                            ))}
                        </ul>
                    </section>
                ))}
            </section>
            {!allProjects && projectId && (
                <VersionList projectId={projectId} versions={versions} canWrite={canWrite} onChanged={onChanged} />
            )}
        </div>
    );
}

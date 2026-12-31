import { useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../../hooks/useModal.js";
import { agendaLength } from "../../utils/meetings.js";
import { labelled } from "../../utils/format.js";

const itemForm = (item) => ({ title: item.title, durationMinutes: item.durationMinutes ?? "", presenter: item.presenter || "",
    taskId: item.taskId || "", notes: item.notes || "", minutes: item.minutes || "" });

/** An agenda item: what it is about at a glance, and when opened its fields, notes and what was noted on it. */
function AgendaItem({ item, number, section, sections, count, projectId, meetingId, canWrite, busy, apply, tasks }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [open, setOpen] = useState(false);
    const [form, setForm] = useState(() => itemForm(item));
    const set = (field) => (event) => setForm({ ...form, [field]: event.target.value });
    const update = (data) => apply(() => librepm.meetingPartUpdate(projectId, meetingId, "items", item.id, data));
    const formId = `agenda-item-${item.id}`;

    const remove = async () => {
        const ok = await modal.confirm({ title: t("Delete this agenda item?"), name: item.title, danger: true, confirmLabel: t("Delete"),
            message: t("What was said on it is deleted. Its decisions and actions stay, without the item.") });
        if (ok) apply(() => librepm.meetingPartDelete(projectId, meetingId, "items", item.id));
    };

    const save = async (event) => {
        event.preventDefault();
        const before = itemForm(item);
        const data = Object.fromEntries(Object.entries(form).filter(([name, value]) => value !== before[name])
            .map(([name, value]) => [name, name === "durationMinutes" ? (value === "" ? null : Number(value)) : value]));
        if (Object.keys(data).length === 0) { setOpen(false); return; }
        if (await update(data)) setOpen(false);
    };

    return (
        <li className="mtg-item">
            <div className="mtg-item-head">
                <span className="mtg-number" aria-hidden="true">{number}.</span>
                <div className="mtg-item-main">
                    <span className="mtg-item-title">{item.title}</span>
                    <span className="grant-meta">
                        {[item.durationMinutes != null && t("{{minutes}} min", { minutes: item.durationMinutes }),
                            item.presenter && t("Presented by {{name}}", { name: item.presenter }),
                            item.taskTitle && t("Task: {{title}}", { title: item.taskTitle })].filter(Boolean).join(" · ")}
                    </span>
                    {!open && item.minutes && <p className="mtg-minutes">{item.minutes}</p>}
                </div>
                <div className="mtg-tools">
                    <button type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={open} aria-controls={formId}
                        aria-label={labelled(canWrite ? t("Edit") : t("Details"), item.title)} onClick={() => { setForm(itemForm(item)); setOpen(!open); }}>
                        <i className={`bi ${canWrite ? "bi-pencil" : "bi-eye"} me-1`} aria-hidden="true"></i>{canWrite ? t("Edit") : t("Details")}
                    </button>
                    {canWrite && <>
                        <button type="button" className="btn btn-sm btn-outline-secondary" disabled={busy || item.position === 0}
                            aria-label={t("Move {{name}} up", { name: item.title })} onClick={() => update({ position: item.position - 1 })}>
                            <i className="bi bi-arrow-up" aria-hidden="true"></i>
                        </button>
                        <button type="button" className="btn btn-sm btn-outline-secondary" disabled={busy || item.position === count - 1}
                            aria-label={t("Move {{name}} down", { name: item.title })} onClick={() => update({ position: item.position + 1 })}>
                            <i className="bi bi-arrow-down" aria-hidden="true"></i>
                        </button>
                        <button type="button" className="btn btn-sm btn-outline-danger" disabled={busy}
                            aria-label={t("Remove {{name}}", { name: item.title })} onClick={remove}>
                            <i className="bi bi-x-lg" aria-hidden="true"></i>
                        </button>
                    </>}
                </div>
            </div>
            {open && (
                <form id={formId} className="mtg-item-form" onSubmit={save}>
                    <fieldset disabled={!canWrite || busy} className="grant-form">
                        <legend className="visually-hidden">{item.title}</legend>
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${formId}-title`}>{t("Title")}</label>
                            <input id={`${formId}-title`} className="form-control" value={form.title} onChange={set("title")} required maxLength={255} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${formId}-duration`}>{t("Minutes planned")}</label>
                            <input id={`${formId}-duration`} type="number" min={0} max={1440} className="form-control" value={form.durationMinutes} onChange={set("durationMinutes")} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${formId}-presenter`}>{t("Presented by")}</label>
                            <input id={`${formId}-presenter`} className="form-control" value={form.presenter} onChange={set("presenter")} maxLength={255} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${formId}-section`}>{t("Section")}</label>
                            <select id={`${formId}-section`} className="form-select" value={section.id}
                                onChange={(e) => update({ sectionId: e.target.value })}>
                                {sections.map((s) => <option key={s.id} value={s.id}>{s.title}</option>)}
                            </select>
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${formId}-task`}>{t("Related task")}</label>
                            <select id={`${formId}-task`} className="form-select" value={form.taskId} onChange={set("taskId")}>
                                <option value="">{t("None")}</option>
                                {item.taskId && !tasks.some((x) => x.id === item.taskId) && <option value={item.taskId}>{item.taskTitle}</option>}
                                {tasks.map((x) => <option key={x.id} value={x.id}>{x.title}</option>)}
                            </select>
                        </div>
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${formId}-notes`}>{t("Preparation notes")}</label>
                            <textarea id={`${formId}-notes`} className="form-control" rows={2} value={form.notes} onChange={set("notes")} />
                        </div>
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${formId}-minutes`}>{t("What was said")}</label>
                            <textarea id={`${formId}-minutes`} className="form-control" rows={3} value={form.minutes} onChange={set("minutes")} />
                        </div>
                        {canWrite && (
                            <div className="grant-field-wide fin-actions">
                                <button type="submit" className="btn btn-sm btn-primary"><i className="bi bi-check-lg me-1" aria-hidden="true"></i>{t("Save")}</button>
                                <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setOpen(false)}>{t("Cancel")}</button>
                            </div>
                        )}
                    </fieldset>
                </form>
            )}
        </li>
    );
}

/** The agenda in sections, each with its items in order; the planned minutes are compared with the meeting's length. */
export default function MeetingAgenda({ meeting, projectId, canWrite, busy, apply, tasks }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [sectionTitle, setSectionTitle] = useState("");
    const [itemTitles, setItemTitles] = useState({});
    const sections = meeting.sections || [];
    const { planned, available } = agendaLength(meeting);
    let number = 0;

    const removeSection = async (section) => {
        const ok = await modal.confirm({ title: t("Delete this section?"), name: section.title, danger: true, confirmLabel: t("Delete"),
            message: t("Its agenda items and what was said on them are deleted. Their decisions and actions stay, without the item.") });
        if (ok) apply(() => librepm.meetingPartDelete(projectId, meeting.id, "sections", section.id));
    };

    const addSection = async (event) => {
        event.preventDefault();
        const title = sectionTitle;
        if (await apply(() => librepm.meetingPartAdd(projectId, meeting.id, "sections", { title }))) setSectionTitle((current) => (current === title ? "" : current));
    };
    const addItem = async (event, section) => {
        event.preventDefault();
        const title = itemTitles[section.id] || "";
        // A title typed while the previous one was being saved stays in the field.
        if (await apply(() => librepm.meetingPartAdd(projectId, meeting.id, "items", { sectionId: section.id, title }))) {
            setItemTitles((current) => (current[section.id] === title ? { ...current, [section.id]: "" } : current));
        }
    };
    const renameSection = (section, title) => {
        if (title.trim() && title !== section.title) apply(() => librepm.meetingPartUpdate(projectId, meeting.id, "sections", section.id, { title }));
    };

    return (
        <section className="time-panel" aria-labelledby="meeting-agenda-title">
            <div className="mtg-panel-head">
                <h3 className="time-panel-title" id="meeting-agenda-title"><i className="bi bi-list-ol" aria-hidden="true"></i>{t("Agenda")}</h3>
                {planned > 0 && (
                    <span className={`mtg-length ${planned > available ? "is-over" : ""}`}>
                        {planned > available && <i className="bi bi-exclamation-triangle me-1" aria-hidden="true"></i>}
                        {t("{{planned}} of {{available}} min planned", { planned, available })}
                    </span>
                )}
            </div>
            {sections.length === 0 && <p className="text-muted small">{canWrite ? t("Start the agenda with a section, such as Opening or Updates.") : t("No agenda yet")}</p>}
            {sections.map((section) => (
                <div className="mtg-section" key={section.id}>
                    <div className="mtg-section-head">
                        {canWrite ? (
                            <input className="form-control form-control-sm mtg-section-title" defaultValue={section.title} key={section.title}
                                aria-label={t("Section title")} maxLength={255} disabled={busy}
                                onBlur={(e) => renameSection(section, e.target.value)}
                                onKeyDown={(e) => { if (e.key === "Enter") e.currentTarget.blur(); }} />
                        ) : <h4 className="mtg-section-name">{section.title}</h4>}
                        {canWrite && (
                            <div className="mtg-tools">
                                <button type="button" className="btn btn-sm btn-outline-secondary" disabled={busy || section.position === 0}
                                    aria-label={t("Move {{name}} up", { name: section.title })}
                                    onClick={() => apply(() => librepm.meetingPartUpdate(projectId, meeting.id, "sections", section.id, { position: section.position - 1 }))}>
                                    <i className="bi bi-arrow-up" aria-hidden="true"></i>
                                </button>
                                <button type="button" className="btn btn-sm btn-outline-secondary" disabled={busy || section.position === sections.length - 1}
                                    aria-label={t("Move {{name}} down", { name: section.title })}
                                    onClick={() => apply(() => librepm.meetingPartUpdate(projectId, meeting.id, "sections", section.id, { position: section.position + 1 }))}>
                                    <i className="bi bi-arrow-down" aria-hidden="true"></i>
                                </button>
                                <button type="button" className="btn btn-sm btn-outline-danger" disabled={busy}
                                    aria-label={t("Remove {{name}}", { name: section.title })} onClick={() => removeSection(section)}>
                                    <i className="bi bi-x-lg" aria-hidden="true"></i>
                                </button>
                            </div>
                        )}
                    </div>
                    {section.items.length > 0 && (
                        <ol className="mtg-items">
                            {section.items.map((item) => (
                                <AgendaItem key={`${item.id}-${item.position}-${section.id}`} item={item} number={++number} section={section} sections={sections}
                                    count={section.items.length} projectId={projectId} meetingId={meeting.id} canWrite={canWrite} busy={busy} apply={apply} tasks={tasks} />
                            ))}
                        </ol>
                    )}
                    {canWrite && (
                        <form className="grant-new mtg-add-item" onSubmit={(e) => addItem(e, section)}>
                            <label className="visually-hidden" htmlFor={`new-item-${section.id}`}>{t("New item in {{name}}", { name: section.title })}</label>
                            <input id={`new-item-${section.id}`} className="form-control form-control-sm" placeholder={t("New agenda item")} maxLength={255}
                                value={itemTitles[section.id] || ""} onChange={(e) => setItemTitles({ ...itemTitles, [section.id]: e.target.value })} />
                            <button type="submit" className="btn btn-sm btn-outline-primary" disabled={busy || !(itemTitles[section.id] || "").trim()}>
                                <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add item")}
                            </button>
                        </form>
                    )}
                </div>
            ))}
            {canWrite && (
                <form className="grant-new mt-3" onSubmit={addSection}>
                    <label className="visually-hidden" htmlFor="new-section">{t("New section")}</label>
                    <input id="new-section" className="form-control form-control-sm" placeholder={t("New section")} maxLength={255}
                        value={sectionTitle} onChange={(e) => setSectionTitle(e.target.value)} />
                    <button type="submit" className="btn btn-sm btn-primary" disabled={busy || !sectionTitle.trim()}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add section")}
                    </button>
                </form>
            )}
        </section>
    );
}

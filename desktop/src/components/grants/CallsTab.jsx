import { useCallback, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import StatusChip from "../StatusChip.jsx";
import Eligibility from "./Eligibility.jsx";
import Submissions from "./Submissions.jsx";
import StartProject from "./StartProject.jsx";
import { useModal } from "../../hooks/useModal.js";
import { dayLabel, labelled } from "../../utils/format.js";
import { money } from "../../utils/finance.js";
import WatchButton from "../collab/WatchButton.jsx";

const STATUSES = ["IDENTIFIED", "EVALUATING", "PREPARING", "SUBMITTED", "AWARDED", "REJECTED", "CLOSED"];
const TONES = { IDENTIFIED: "neutral", EVALUATING: "info", PREPARING: "warning", SUBMITTED: "primary", AWARDED: "success", REJECTED: "danger", CLOSED: "neutral" };
const TEXT_FIELDS = ["title", "issuer", "referenceCode", "url", "description", "notes"];
const DATE_FIELDS = ["deadline", "startDate", "endDate"];
const AMOUNT_FIELDS = ["budgetAvailable", "awardedAmount", "cofinancingAmount"];

/** The call as the form edits it: every field as text, empty for none. */
const toForm = (call) => Object.fromEntries([...TEXT_FIELDS, ...DATE_FIELDS, ...AMOUNT_FIELDS, "status", "currency"]
    .map((field) => [field, call[field] == null ? "" : String(call[field])]));

/** Only the fields that changed, with empty dates and amounts sent as none. */
function changes(form, call) {
    const out = {};
    for (const [field, value] of Object.entries(form)) {
        if (value === (call[field] == null ? "" : String(call[field]))) continue;
        if (AMOUNT_FIELDS.includes(field)) out[field] = value === "" ? null : Number(value);
        else if (DATE_FIELDS.includes(field)) out[field] = value || null;
        else out[field] = value;
    }
    return out;
}

/** The fields of a call, saved together. */
function CallForm({ call, canWrite, onSaved }) {
    const { t } = useTranslation();
    const [form, setForm] = useState(() => toForm(call));
    const [saving, setSaving] = useState(false);
    const saved = useRef({ id: call.id, values: toForm(call) });
    // A newer copy of the call (after a submission or a save) updates the fields still as saved; edits in progress stay.
    useEffect(() => {
        const next = toForm(call);
        const before = saved.current;
        saved.current = { id: call.id, values: next };
        if (before.id !== call.id) { setForm(next); return; }
        setForm((current) => Object.fromEntries(Object.entries(next).map(([name, value]) =>
            [name, current[name] === before.values[name] ? value : current[name]])));
    }, [call]);

    const pending = changes(form, call);
    const dirty = Object.keys(pending).length > 0;
    const set = (field) => (event) => setForm({ ...form, [field]: event.target.value });
    const field = (name, label, props = {}) => (
        <div className={props.wide ? "grant-field-wide" : undefined}>
            <label className="form-label" htmlFor={`call-${name}`}>{label}</label>
            {props.multiline
                ? <textarea id={`call-${name}`} className="form-control" rows={3} value={form[name]} onChange={set(name)} />
                : <input id={`call-${name}`} className="form-control" value={form[name]} onChange={set(name)} required={props.required}
                    type={props.type || "text"} min={props.type === "number" ? 0 : undefined} step={props.type === "number" ? "0.01" : undefined}
                    inputMode={props.type === "number" ? "decimal" : undefined} maxLength={props.maxLength} />}
        </div>
    );

    const save = async (event) => {
        event.preventDefault();
        setSaving(true);
        try {
            const updated = await librepm.grantCallUpdate(call.projectId, call.id, pending);
            // The saved fields take the server's form of the value ("eur" → "EUR", "100.50" → "100.5").
            const stored = toForm(updated);
            setForm((current) => ({ ...current, ...Object.fromEntries(Object.keys(pending).map((name) => [name, stored[name]])) }));
            onSaved(updated);
            toast.success(t("Changes saved"));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        } finally {
            setSaving(false);
        }
    };

    return (
        <form onSubmit={save}>
            <fieldset disabled={!canWrite} className="grant-form">
                <legend className="visually-hidden">{t("Call details")}</legend>
                {field("title", t("Title"), { required: true, wide: true })}
                <div>
                    <label className="form-label" htmlFor="call-status">{t("Status")}</label>
                    <select id="call-status" className="form-select" value={form.status} onChange={set("status")}>
                        {STATUSES.map((s) => <option key={s} value={s}>{t(`grants.callStatus.${s}`)}</option>)}
                    </select>
                </div>
                {field("issuer", t("Funder"))}
                {field("referenceCode", t("Funder's call code"))}
                {field("deadline", t("Deadline"), { type: "date" })}
                {field("budgetAvailable", t("Budget available"), { type: "number" })}
                {field("awardedAmount", t("Awarded amount"), { type: "number" })}
                {field("cofinancingAmount", t("Co-financing"), { type: "number" })}
                {field("currency", t("Currency"), { maxLength: 3, required: true })}
                {field("startDate", t("Start Date"), { type: "date" })}
                {field("endDate", t("End Date"), { type: "date" })}
                {field("url", t("Call page"), { type: "url", wide: true })}
                {field("description", t("Description"), { multiline: true, wide: true })}
                {field("notes", t("Notes"), { multiline: true, wide: true })}
                {canWrite && (
                    <div className="grant-field-wide fin-actions">
                        <button type="submit" className="btn btn-primary" disabled={!dirty || saving}>
                            <i className="bi bi-check-lg me-1" aria-hidden="true"></i>{t("Save Changes")}
                        </button>
                        <button type="button" className="btn btn-outline-secondary" disabled={!dirty || saving} onClick={() => setForm(toForm(call))}>
                            {t("Undo changes")}
                        </button>
                    </div>
                )}
            </fieldset>
        </form>
    );
}

/** Grant calls of the project: the list, and the selected call with its eligibility, submissions and project. */
export default function CallsTab({ shell, projectId, canWrite }) {
    const { t } = useTranslation();
    const modal = useModal();
    const [calls, setCalls] = useState([]);
    // A call asked for by the navigation (a notification, the search) is selected on arrival.
    const [selectedId, setSelectedId] = useState(shell?.navContext?.callId ?? null);
    useEffect(() => { if (shell?.navContext?.callId) setSelectedId(shell.navContext.callId); }, [shell?.navContext]);
    const [eligibility, setEligibility] = useState(null);
    const [newTitle, setNewTitle] = useState("");

    const load = useCallback(async () => {
        try {
            setCalls((await librepm.grantCallsList(projectId)) || []);
        } catch (e) {
            toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, t]);

    useEffect(() => { load(); }, [load]);

    const selected = calls.find((c) => c.id === selectedId) || null;
    useEffect(() => { setEligibility(null); }, [selectedId]);

    const put = (updated) => setCalls((prev) => prev.map((c) => (c.id === updated.id ? { ...c, ...updated } : c)));

    const create = async (event) => {
        event.preventDefault();
        try {
            const call = await librepm.grantCallCreate(projectId, { title: newTitle });
            setCalls((prev) => [...prev, call]);
            setSelectedId(call.id);
            setNewTitle("");
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    const remove = async (call) => {
        const ok = await modal.confirm({ title: t("Delete this call?"), message: t("{{name}} is deleted with its requirements and submissions.", { name: call.title }),
            danger: true, confirmLabel: t("Delete") });
        if (!ok) return;
        try {
            await librepm.grantCallDelete(projectId, call.id);
            setCalls((prev) => prev.filter((c) => c.id !== call.id));
            setSelectedId(null);
        } catch (e) { toast.error(labelled(t("Error"), e.message)); }
    };

    return (
        <div className="grant-layout">
            <section className="grant-list" aria-labelledby="calls-title">
                <h2 className="fin-section-title" id="calls-title"><i className="bi bi-megaphone" aria-hidden="true"></i>{t("Grant Calls")}</h2>
                {canWrite && (
                    <form className="grant-new" onSubmit={create}>
                        <label className="visually-hidden" htmlFor="call-new">{t("New call")}</label>
                        <input id="call-new" className="form-control form-control-sm" placeholder={t("Title of the new call")} value={newTitle}
                            onChange={(e) => setNewTitle(e.target.value)} required />
                        <button type="submit" className="btn btn-sm btn-primary" disabled={!newTitle.trim()}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("Add")}
                        </button>
                    </form>
                )}
                {calls.length === 0 ? (
                    <p className="text-muted small mb-0">{t("No grant calls yet")}</p>
                ) : (
                    <ul className="grant-calls">
                        {calls.map((c) => (
                            <li key={c.id}>
                                <button type="button" className={`grant-call ${c.id === selectedId ? "is-selected" : ""}`}
                                    aria-current={c.id === selectedId ? "true" : undefined} onClick={() => setSelectedId(c.id)}>
                                    <span className="grant-call-title">{c.title}</span>
                                    <StatusChip tone={TONES[c.status]}>{t(`grants.callStatus.${c.status}`, { defaultValue: c.status })}</StatusChip>
                                    {(c.issuer || c.deadline) && (
                                        <span className="grant-meta">
                                            {c.issuer}{c.issuer && c.deadline ? " · " : ""}
                                            {c.deadline && t("Deadline {{date}}", { date: dayLabel(c.deadline) })}
                                        </span>
                                    )}
                                </button>
                            </li>
                        ))}
                    </ul>
                )}
            </section>

            {selected ? (
                <div className="grant-detail" key={selected.id}>
                    <div className="fin-head">
                        <h2 className="fin-title">{selected.title}</h2>
                        <StatusChip tone={TONES[selected.status]}>{t(`grants.callStatus.${selected.status}`, { defaultValue: selected.status })}</StatusChip>
                        {selected.awardedAmount != null && <span className="grant-meta">{t("Awarded {{amount}}", { amount: money(selected.awardedAmount, selected.currency) })}</span>}
                        <WatchButton projectId={projectId} kind="GRANT_CALL" entityId={selected.id} className="ms-auto" />
                        {canWrite && (
                            <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => remove(selected)}>
                                <i className="bi bi-trash me-1" aria-hidden="true"></i>{t("Delete")}
                            </button>
                        )}
                    </div>
                    {selected.origin && selected.origin.app !== "librepm" && (
                        <p className="fin-note"><i className="bi bi-link-45deg" aria-hidden="true"></i>
                            {t("From {{app}}: {{label}}", { app: selected.origin.app === "associago" ? "AssociaGo" : selected.origin.app, label: selected.origin.label || selected.origin.code || selected.origin.id })}</p>
                    )}
                    <section className="time-panel" aria-labelledby="call-details-title">
                        <h3 className="time-panel-title" id="call-details-title"><i className="bi bi-card-text" aria-hidden="true"></i>{t("Call details")}</h3>
                        <CallForm call={selected} canWrite={canWrite} onSaved={put} />
                    </section>
                    <Eligibility projectId={projectId} callId={selected.id} canWrite={canWrite} onVerdict={setEligibility} />
                    <Submissions projectId={projectId} callId={selected.id} canWrite={canWrite} eligible={!!eligibility?.eligible} onSent={load} />
                    {selected.status === "AWARDED" && (canWrite || selected.startedProjectId) && (
                        <StartProject shell={shell} projectId={projectId} call={selected} onStarted={(id) => put({ ...selected, startedProjectId: id })} />
                    )}
                </div>
            ) : (
                <div className="grant-empty text-muted">
                    <i className="bi bi-megaphone fs-1 d-block mb-3" aria-hidden="true"></i>
                    <p className="mb-0">{t("Select a call to view details")}</p>
                </div>
            )}
        </div>
    );
}

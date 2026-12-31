import { useCallback, useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import NoAccess from "../NoAccess.jsx";
import StatusChip from "../StatusChip.jsx";
import { useModal } from "../../hooks/useModal.js";
import { dayLabel, labelled } from "../../utils/format.js";
import { copyDocumentToStorage, DOCUMENT_STATUS_TONES, DOCUMENT_STATUSES, DOCUMENT_TYPES, remoteStorageBridge } from "../../utils/documents.js";
import WatchButton from "../collab/WatchButton.jsx";
import { orEmpty } from "../../utils/load-failed.js";

const EMPTY = { title: "", docType: "OTHER", status: "DRAFT", versionLabel: "", ownerId: "", dueDate: "", assetId: "", requirementId: "", description: "" };

/**
 * The register of the project's documents: type, state, version, owner, due day, file and the grant requirement an
 * approved document satisfies. Files stay on this computer; a copy goes to the remote storage of the installation when
 * one is set up, and that copy never holds up the register.
 */
/** A row reached from a notification or the search comes into view. */
function scrollIntoView(node) {
    node?.scrollIntoView?.({ block: "center" });
}

export default function DocumentsView({ projectId, projectName, can, focusId = null }) {
    const { t } = useTranslation();
    const modal = useModal();
    const id = useId();
    const [documents, setDocuments] = useState([]);
    const [members, setMembers] = useState([]);
    const [files, setFiles] = useState([]);
    const [requirements, setRequirements] = useState([]);
    const [form, setForm] = useState(null);
    const [refused, setRefused] = useState(false);
    const [storage, setStorage] = useState(null);
    const [shownProject, setShownProject] = useState(projectId);
    const canWrite = can("KNOWLEDGE_WRITE");
    const canGrant = can("GRANT_WRITE");

    if (shownProject !== projectId) {
        setShownProject(projectId);
        setDocuments([]);
        setForm(null);
        setRefused(false);
    }

    const load = useCallback(async () => {
        try {
            setDocuments((await librepm.documentsList(projectId)) || []);
        } catch (e) {
            if (e.status === 403) setRefused(true);
            else toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, t]);

    useEffect(() => { load(); }, [load]);
    useEffect(() => {
        librepm.projectMembersList(projectId).then((list) => setMembers(list || [])).catch((error) => setMembers(orEmpty([])(error)));
        librepm.attachmentsListForProject(projectId).then((list) => setFiles(list || [])).catch((error) => setFiles(orEmpty([])(error)));
        // Requirements of the project's grant calls, for those who read grants.
        librepm.grantCallsList(projectId).then(async (calls) => {
            const lists = await Promise.all((calls || []).map((call) => librepm.grantRequirementsList(projectId, call.id)
                .then((list) => (list || []).map((r) => ({ ...r, callTitle: call.title }))).catch(orEmpty([]))));
            setRequirements(lists.flat());
        }).catch((error) => setRequirements(orEmpty([])(error)));
        remoteStorageBridge()?.read().then((r) => setStorage(r?.ok ? r.result : null)).catch(() => setStorage(null));
    }, [projectId]);

    if (refused || !can("KNOWLEDGE_READ")) {
        return <NoAccess>{t("Your role in this project does not include the wiki and documents.")}</NoAccess>;
    }

    const typeLabels = {
        PLAN: t("Plan"), REPORT: t("Report"), CONTRACT: t("Contract"), DELIVERABLE: t("Deliverable"),
        POLICY: t("Policy"), MINUTES: t("Minutes"), OTHER: t("Other"),
    };
    const statusLabels = { DRAFT: t("Draft"), IN_REVIEW: t("In review"), APPROVED: t("Approved"), SUPERSEDED: t("Superseded") };
    const memberName = (m) => m.user?.displayName || m.user?.username;
    const memberId = (m) => m.user?.id;

    const copy = async (document, quiet = false) => {
        const outcome = await copyDocumentToStorage(document, { projectId, projectName });
        if (outcome.ok) {
            if (!quiet) toast.success(t("Copy saved in remote storage: {{path}}", { path: outcome.remotePath }));
        } else {
            toast.warn(t("The copy to remote storage did not succeed: {{reason}}", { reason: t(`remoteStorage.error.${outcome.code}`) }));
        }
        remoteStorageBridge()?.read().then((r) => setStorage(r?.ok ? r.result : null)).catch(() => {});
    };

    const save = async (event) => {
        event.preventDefault();
        const body = { ...form };
        for (const key of ["ownerId", "dueDate", "assetId", "requirementId", "versionLabel", "description"]) if (body[key] === "") body[key] = null;
        delete body.id;
        try {
            const saved = form.id ? await librepm.documentUpdate(projectId, form.id, body) : await librepm.documentCreate(projectId, body);
            const wasApproved = documents.find((d) => d.id === saved.id)?.status === "APPROVED";
            setForm(null);
            await load();
            toast.success(t("Document saved"));
            // An approved document with a file goes to remote storage when the installation asks for it, in the background.
            if (saved.status === "APPROVED" && !wasApproved && saved.assetId && storage?.enabled && storage.options?.copyDocuments) copy(saved, true);
        } catch (e) {
            toast.error(e.status === 403 ? t("Linking or approving a document for a grant requirement needs permission to change grants.") : e.message);
        }
    };

    const remove = async (document) => {
        const ok = await modal.confirm({ title: t("Remove this document from the register?"), name: document.title, danger: true, confirmLabel: t("Remove"),
            message: t("The file stays among the project attachments.") });
        if (!ok) return;
        try {
            await librepm.documentDelete(projectId, document.id);
            await load();
        } catch (e) { toast.error(e.message); }
    };

    const field = (key) => ({ id: `${id}-${key}`, value: form[key] ?? "", onChange: (e) => setForm((f) => ({ ...f, [key]: e.target.value })) });
    const requirementLocked = !canGrant;
    const canCopy = storage?.enabled;

    return (
        <section className="grant-detail" aria-labelledby={`${id}-title`}>
            <div className="mtg-list-head">
                <h2 className="fin-section-title" id={`${id}-title`}><i className="bi bi-folder2-open" aria-hidden="true"></i>{t("Documents")}</h2>
                {canWrite && !form && (
                    <button type="button" className="btn btn-sm btn-primary" onClick={() => setForm({ ...EMPTY })}>
                        <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("New document")}
                    </button>
                )}
            </div>
            <p className="text-muted small mb-0">{t("Work documents of the project: deliverables, documents a call asks for, plans and reports.")}</p>

            {form && (
                <form className="card card-body doc-form" onSubmit={save} aria-label={form.id ? t("Edit document") : t("New document")}>
                    <fieldset className="grant-form">
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${id}-title-input`}>{t("Title")}</label>
                            <input className="form-control form-control-sm" id={`${id}-title-input`} required maxLength={255}
                                value={form.title} onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-docType`}>{t("Type")}</label>
                            <select className="form-select form-select-sm" {...field("docType")}>
                                {DOCUMENT_TYPES.map((v) => <option key={v} value={v}>{typeLabels[v]}</option>)}
                            </select>
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-status`}>{t("Status")}</label>
                            <select className="form-select form-select-sm" {...field("status")}>
                                {DOCUMENT_STATUSES.map((v) => (
                                    <option key={v} value={v} disabled={v === "APPROVED" && form.requirementId && requirementLocked}>{statusLabels[v]}</option>
                                ))}
                            </select>
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-versionLabel`}>{t("Version")}</label>
                            <input className="form-control form-control-sm" maxLength={50} {...field("versionLabel")} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-ownerId`}>{t("Owner")}</label>
                            <select className="form-select form-select-sm" {...field("ownerId")}>
                                <option value="">{t("Nobody")}</option>
                                {members.map((m) => <option key={memberId(m)} value={memberId(m)}>{memberName(m)}</option>)}
                            </select>
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-dueDate`}>{t("Due")}</label>
                            <input type="date" className="form-control form-control-sm" {...field("dueDate")} />
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-assetId`}>{t("File")}</label>
                            <select className="form-select form-select-sm" {...field("assetId")}>
                                <option value="">{t("No file")}</option>
                                {files.map((f) => <option key={f.id} value={f.id}>{f.fileName}</option>)}
                            </select>
                        </div>
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${id}-requirementId`}>{t("Grant requirement it satisfies")}</label>
                            <select className="form-select form-select-sm" {...field("requirementId")} disabled={requirementLocked}
                                aria-describedby={requirementLocked ? `${id}-requirement-hint` : undefined}>
                                <option value="">{t("None")}</option>
                                {requirements.map((r) => <option key={r.id} value={r.id}>{`${r.callTitle} — ${r.description}`}</option>)}
                            </select>
                            {requirementLocked && <p className="grant-meta" id={`${id}-requirement-hint`}>{t("Only who changes grants links a document to a requirement.")}</p>}
                        </div>
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${id}-description`}>{t("Notes")}</label>
                            <textarea className="form-control form-control-sm" rows={2} {...field("description")} />
                        </div>
                    </fieldset>
                    <p className="grant-meta mb-2">{t("Once approved, the document ticks its grant requirement.")}</p>
                    <div className="d-flex gap-2">
                        <button type="submit" className="btn btn-sm btn-primary" disabled={!form.title.trim()}>{t("Save")}</button>
                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setForm(null)}>{t("Cancel")}</button>
                    </div>
                </form>
            )}

            {documents.length === 0 ? (
                <div className="grant-empty text-muted">
                    <i className="bi bi-folder2-open fs-1 d-block mb-3" aria-hidden="true"></i>
                    <p className="mb-0">{t("No documents in the register yet")}</p>
                </div>
            ) : (
                <div className="table-responsive" tabIndex={0} role="region" aria-labelledby={`${id}-title`}>
                    <table className="table table-sm align-middle doc-table">
                        <thead>
                            <tr>
                                <th scope="col">{t("Title")}</th>
                                <th scope="col">{t("Type")}</th>
                                <th scope="col">{t("Status")}</th>
                                <th scope="col">{t("Version")}</th>
                                <th scope="col">{t("Owner")}</th>
                                <th scope="col">{t("Due")}</th>
                                <th scope="col">{t("File")}</th>
                                <th scope="col">{t("Grant requirement")}</th>
                                <th scope="col"><span className="visually-hidden">{t("Actions")}</span></th>
                            </tr>
                        </thead>
                        <tbody>
                            {documents.map((d) => (
                                <tr key={d.id} className={d.id === focusId ? "is-focused" : undefined} ref={d.id === focusId ? scrollIntoView : undefined}>
                                    <th scope="row" className="doc-title">{d.title}</th>
                                    <td>{typeLabels[d.docType] || d.docType}</td>
                                    <td><StatusChip tone={DOCUMENT_STATUS_TONES[d.status]}>{statusLabels[d.status] || d.status}</StatusChip></td>
                                    <td>{d.versionLabel || "—"}</td>
                                    <td>{d.owner || "—"}</td>
                                    <td className="text-nowrap">{d.dueDate ? dayLabel(d.dueDate) : "—"}</td>
                                    <td>{d.fileName || "—"}</td>
                                    <td>
                                        {d.requirement ? (
                                            <span className="doc-requirement">
                                                <i className={`bi ${d.requirementMet ? "bi-check-circle" : "bi-circle"} me-1`} aria-hidden="true"></i>
                                                {d.requirement}
                                                <span className="visually-hidden"> — {d.requirementMet ? t("satisfied") : t("not yet satisfied")}</span>
                                            </span>
                                        ) : "—"}
                                    </td>
                                    <td className="text-end text-nowrap">
                                        <WatchButton projectId={projectId} kind="DOCUMENT" entityId={d.id} title={d.title} className="me-1" />
                                        {canCopy && d.assetId && (
                                            <button type="button" className="btn btn-sm btn-outline-secondary me-1" onClick={() => copy(d)}
                                                aria-label={t("Copy {{title}} to remote storage", { title: d.title })} title={t("Copy to remote storage")}>
                                                <i className="bi bi-cloud-upload" aria-hidden="true"></i>
                                            </button>
                                        )}
                                        {canWrite && (
                                            <>
                                                <button type="button" className="btn btn-sm btn-outline-secondary me-1"
                                                    aria-label={t("Edit {{title}}", { title: d.title })} title={t("Edit")}
                                                    onClick={() => setForm({ ...EMPTY, ...Object.fromEntries(Object.keys(EMPTY).map((k) => [k, d[k] ?? ""])), id: d.id })}>
                                                    <i className="bi bi-pencil" aria-hidden="true"></i>
                                                </button>
                                                <button type="button" className="btn btn-sm btn-outline-danger" aria-label={t("Remove {{title}}", { title: d.title })}
                                                    title={t("Remove")} onClick={() => remove(d)}>
                                                    <i className="bi bi-trash" aria-hidden="true"></i>
                                                </button>
                                            </>
                                        )}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
            {storage?.enabled && (
                <p className="grant-meta" role="status">
                    <i className="bi bi-cloud me-1" aria-hidden="true"></i>
                    {storage.status?.lastError
                        ? t("Last copy to remote storage failed: {{reason}}", { reason: t(`remoteStorage.error.${storage.status.lastError}`) })
                        : storage.status?.lastSuccessAt
                            ? t("Last copy to remote storage: {{when}}", { when: new Date(storage.status.lastSuccessAt).toLocaleString() })
                            : t("Remote storage is set up: approved documents can be copied there.")}
                </p>
            )}
        </section>
    );
}

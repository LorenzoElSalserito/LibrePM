import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { orEmpty } from "../../utils/load-failed.js";

const PROJECT_ROLES = ["OWNER", "ADMIN", "EDITOR", "VIEWER"];

function parseRoles(value) {
    try {
        const list = JSON.parse(value || "[]");
        return Array.isArray(list) ? list.filter((r) => typeof r === "string") : [];
    } catch {
        return [];
    }
}

/**
 * Who reads a note: everyone who reads the project, the project team (who writes notes) or chosen roles. The author
 * always reads their own notes. Only the author changes it; everyone else sees it stated.
 */
export default function NoteAudience({ note, editable, onChanged }) {
    const { t } = useTranslation();
    const id = useId();
    const [open, setOpen] = useState(false);
    const [visibility, setVisibility] = useState(note.visibility || "ALL");
    const [roles, setRoles] = useState(parseRoles(note.restrictedRoles));
    const [catalog, setCatalog] = useState([]);
    const [saving, setSaving] = useState(false);

    useEffect(() => {
        setVisibility(note.visibility || "ALL");
        setRoles(parseRoles(note.restrictedRoles));
    }, [note.id, note.visibility, note.restrictedRoles]);

    useEffect(() => {
        if (!open || catalog.length) return;
        librepm.rolesList().then((list) => setCatalog(list || [])).catch((error) => setCatalog(orEmpty([])(error)));
    }, [open, catalog.length]);

    const projectRoles = { OWNER: t("Owner"), ADMIN: t("Admin"), EDITOR: t("Editor"), VIEWER: t("Viewer") };
    const labels = { ALL: t("Everyone in the project"), PROJECT_MEMBERS: t("Project team"), ROLE_RESTRICTED: t("Chosen roles") };
    const icon = { ALL: "bi-people", PROJECT_MEMBERS: "bi-person-workspace", ROLE_RESTRICTED: "bi-person-lock" }[note.visibility || "ALL"];

    if (!editable) {
        if (!note.visibility || note.visibility === "ALL") return null;
        return (
            <span className="note-audience-badge">
                <i className={`bi ${icon}`} aria-hidden="true"></i>{labels[note.visibility]}
            </span>
        );
    }

    const toggle = (role) => setRoles((list) => (list.includes(role) ? list.filter((r) => r !== role) : [...list, role]));
    const save = async () => {
        if (visibility === "ROLE_RESTRICTED" && roles.length === 0) {
            toast.warn(t("Choose at least one role that reads this note"));
            return;
        }
        setSaving(true);
        try {
            const updated = await librepm.notesUpdate(note.id, {
                visibility,
                restrictedRoles: visibility === "ROLE_RESTRICTED" ? JSON.stringify(roles) : undefined,
            });
            onChanged(updated);
            setOpen(false);
            toast.success(t("Readers updated"));
        } catch (e) {
            toast.error(e.message);
        } finally {
            setSaving(false);
        }
    };
    const roleName = (role) => (PROJECT_ROLES.includes(role) ? projectRoles[role] : catalog.find((r) => r.id === role)?.name || role);

    return (
        <div className="note-audience">
            <button type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={open} aria-controls={`${id}-panel`}
                onClick={() => setOpen((v) => !v)} disabled={note.frozen}>
                <i className={`bi ${icon} me-1`} aria-hidden="true"></i>{labels[note.visibility || "ALL"]}
            </button>
            {open && (
                <fieldset className="note-audience-panel" id={`${id}-panel`}>
                    <legend className="note-audience-legend">{t("Who reads this note")}</legend>
                    {["ALL", "PROJECT_MEMBERS", "ROLE_RESTRICTED"].map((value) => (
                        <div className="form-check" key={value}>
                            <input className="form-check-input" type="radio" name={`${id}-visibility`} id={`${id}-${value}`}
                                checked={visibility === value} onChange={() => setVisibility(value)} />
                            <label className="form-check-label" htmlFor={`${id}-${value}`}>{labels[value]}</label>
                        </div>
                    ))}
                    {visibility === "ROLE_RESTRICTED" && (
                        <div className="note-audience-roles" role="group" aria-label={t("Roles that read this note")}>
                            {[...PROJECT_ROLES, ...catalog.map((r) => r.id)].map((role) => (
                                <div className="form-check" key={role}>
                                    <input className="form-check-input" type="checkbox" id={`${id}-role-${role}`}
                                        checked={roles.includes(role)} onChange={() => toggle(role)} />
                                    <label className="form-check-label" htmlFor={`${id}-role-${role}`}>{roleName(role)}</label>
                                </div>
                            ))}
                        </div>
                    )}
                    <p className="note-audience-hint">{t("You always read your own notes.")}</p>
                    <div className="d-flex gap-2">
                        <button type="button" className="btn btn-sm btn-primary" onClick={save} disabled={saving}>{t("Save")}</button>
                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setOpen(false)}>{t("Cancel")}</button>
                    </div>
                </fieldset>
            )}
        </div>
    );
}

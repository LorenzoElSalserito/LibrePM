import { useEffect, useId, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { labelled } from "../../utils/format.js";
import {
    MODULE_LABELS, PROJECT_ROLES, PROJECT_ROLE_LABELS, SUBJECT_LABELS,
    grantedKeys, permissionsCsv, reportRows, roleLabel, subjectOf,
} from "../../utils/permissions.js";
import { orEmpty } from "../../utils/load-failed.js";

function Cell({ value }) {
    const { t } = useTranslation();
    return value
        ? <span className="jl-perm-yes"><i className="bi bi-check-lg" aria-hidden="true"></i> {t("Yes")}</span>
        : <span className="jl-perm-no">{t("No")}</span>;
}

/**
 * What a project role, a catalog role or a member of the chosen project can do, area by area, from the catalog the
 * server checks; exportable as CSV (every role) and printable.
 */
export default function PermissionReport({ roles, members, projectId, projectName }) {
    const { t } = useTranslation();
    const ids = useId();
    const [catalog, setCatalog] = useState([]);
    const [effective, setEffective] = useState({});
    const [choice, setChoice] = useState("project:VIEWER");

    useEffect(() => {
        librepm.rolesCatalog().then(setCatalog).catch((error) => toast.error(labelled(t("Error"), error.message)));
    }, [t]);

    useEffect(() => {
        setEffective({});
        if (!projectId) return;
        librepm.projectMembersPermissions(projectId)
            .then((list) => setEffective(Object.fromEntries(list.map((entry) => [entry.userId, entry.permissions]))))
            .catch(orEmpty());
    }, [projectId]);

    // A member of a project no longer shown falls back to the viewer role.
    useEffect(() => {
        if (choice.startsWith("member:") && !effective[choice.slice(7)]) setChoice("project:VIEWER");
    }, [choice, effective]);

    const columns = useMemo(() => [
        ...PROJECT_ROLES.map((role) => ({ id: `project:${role}`, label: t(PROJECT_ROLE_LABELS[role]), who: { kind: "project", role } })),
        ...roles.map((role) => ({ id: `role:${role.id}`, label: roleLabel(t, role), who: { kind: "role", permissions: role.permissions ?? [] } })),
    ], [roles, t]);

    const people = members.filter((member) => effective[member.user.id]);
    const selected = choice.startsWith("member:")
        ? (() => {
            const member = people.find((m) => m.user.id === choice.slice(7));
            return member && { label: member.user.displayName || member.user.username, who: { kind: "member", permissions: effective[member.user.id] } };
        })()
        : columns.find((column) => column.id === choice);
    const groups = selected && catalog.length ? reportRows(catalog, grantedKeys(catalog, selected.who)) : [];

    const exportCsv = () => {
        const actions = { READ: t("Read access"), WRITE: t("Write access") };
        const csv = permissionsCsv(catalog,
            columns.map((column) => ({ label: column.label, granted: grantedKeys(catalog, column.who) })),
            { module: t("Module"), area: t("Area"), action: t("Action"), yes: t("Yes"), no: t("No") },
            (permission) => ({
                module: t(MODULE_LABELS[permission.module] ?? permission.module),
                area: t(SUBJECT_LABELS[subjectOf(permission.key)] ?? permission.key),
                action: actions[permission.action] ?? permission.action,
            }));
        const link = document.createElement("a");
        link.href = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
        link.download = "librepm-permissions.csv";
        link.click();
        URL.revokeObjectURL(link.href);
    };

    // Only the report goes to paper: the page hides everything else while printing.
    const print = () => {
        document.body.classList.add("jl-printing-permissions");
        window.addEventListener("afterprint", () => document.body.classList.remove("jl-printing-permissions"), { once: true });
        window.print();
    };

    return (
        <section className="jl-perm" aria-labelledby={`${ids}-title`}>
            <div className="jl-perm-head">
                <h2 id={`${ids}-title`} className="jl-perm-title">{t("Roles and permissions")}</h2>
                <div className="jl-perm-actions">
                    <button type="button" className="btn btn-sm btn-outline-primary" onClick={exportCsv} disabled={!catalog.length}>
                        <i className="bi bi-filetype-csv" aria-hidden="true"></i> {t("Export CSV")}
                    </button>
                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={print} disabled={!groups.length}>
                        <i className="bi bi-printer" aria-hidden="true"></i> {t("Print")}
                    </button>
                </div>
            </div>
            <p className="jl-perm-intro">
                {t("What each role can do in a project. A catalog role, when a member has one, replaces the permissions of the project role. Roles shipped with LibrePM cannot be changed.")}
            </p>
            <div className="jl-perm-pick">
                <label className="form-label" htmlFor={`${ids}-who`}>{t("Show the permissions of")}</label>
                <select id={`${ids}-who`} className="form-select form-select-sm" value={choice} onChange={(event) => setChoice(event.target.value)}>
                    <optgroup label={t("Project roles")}>
                        {columns.filter((c) => c.who.kind === "project").map((c) => <option key={c.id} value={c.id}>{c.label}</option>)}
                    </optgroup>
                    {roles.length > 0 && (
                        <optgroup label={t("Catalog roles")}>
                            {columns.filter((c) => c.who.kind === "role").map((c) => <option key={c.id} value={c.id}>{c.label}</option>)}
                        </optgroup>
                    )}
                    {people.length > 0 && (
                        <optgroup label={t("Members of {{project}}", { project: projectName })}>
                            {people.map((m) => <option key={m.user.id} value={`member:${m.user.id}`}>{m.user.displayName || m.user.username}</option>)}
                        </optgroup>
                    )}
                </select>
            </div>
            {selected && (
                <div className="jl-perm-table-wrap">
                    <table className="jl-perm-table">
                        <caption>{t("What {{name}} can do", { name: selected.label })}</caption>
                        <thead>
                            <tr>
                                <th scope="col">{t("Area")}</th>
                                <th scope="col">{t("Read access")}</th>
                                <th scope="col">{t("Write access")}</th>
                            </tr>
                        </thead>
                        {groups.map((group) => (
                            <tbody key={group.module}>
                                <tr className="jl-perm-module">
                                    <th scope="rowgroup" colSpan={3}>{t(MODULE_LABELS[group.module] ?? group.module)}</th>
                                </tr>
                                {group.rows.map((row) => (
                                    <tr key={row.subject}>
                                        <th scope="row">{t(SUBJECT_LABELS[row.subject] ?? row.subject)}</th>
                                        <td><Cell value={row.read} /></td>
                                        <td><Cell value={row.write} /></td>
                                    </tr>
                                ))}
                            </tbody>
                        ))}
                    </table>
                </div>
            )}
        </section>
    );
}

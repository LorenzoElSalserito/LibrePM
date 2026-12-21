// Permission report: pure functions over the catalog the server sends (GET /roles/catalog). The server decides every
// permission; these only arrange what it says into rows a person can read and a file a spreadsheet can open.

export const MODULE_ORDER = ["core", "planning", "finance", "grants", "portfolio"];

/** The modules a person can switch off (core features always stay). */
export const SWITCHABLE_MODULES = MODULE_ORDER.slice(1);

/** Translation keys of the module names. */
export const MODULE_LABELS = Object.freeze({
    core: "Core features", planning: "Planning", finance: "Finance", grants: "Grants", portfolio: "Portfolio",
});

/** Translation keys of the areas a permission covers. */
export const SUBJECT_LABELS = Object.freeze({
    PROJECT: "Project", TASK: "Tasks", NOTE: "Notes", MESSAGES: "Messages", EVIDENCE: "Evidence",
    STAKEHOLDER: "Stakeholders", TIME_ENTRY: "Time entries", GANTT: "Gantt and phases", DEPENDENCY: "Dependencies",
    BUDGET: "Budgets", COST: "Costs", GRANT: "Grants", MEETING: "Meetings", KNOWLEDGE: "Wiki and documents",
});

export const PROJECT_ROLES = ["OWNER", "ADMIN", "EDITOR", "VIEWER"];
export const PROJECT_ROLE_LABELS = Object.freeze({ OWNER: "Owner", ADMIN: "Admin", EDITOR: "Editor", VIEWER: "Viewer" });

/** Names of roles shipped with LibrePM are translated; custom roles are shown as their author typed them. */
export function roleLabel(t, role) {
    return role.system ? t(role.name) : role.name;
}

/** The area of a permission key: TASK_WRITE → TASK. */
export function subjectOf(key) {
    return key.replace(/_(READ|WRITE)$/, "");
}

/**
 * The permission keys someone holds.
 * @param {Array<{key: string, projectRoles: string[]}>} catalog
 * @param {{kind: "project", role: string} | {kind: "role", permissions: string[]} | {kind: "member", permissions: string[]}} who
 */
export function grantedKeys(catalog, who) {
    if (who.kind === "project") return new Set(catalog.filter((p) => p.projectRoles.includes(who.role)).map((p) => p.key));
    const known = new Set(catalog.map((p) => p.key));
    return new Set(who.permissions.filter((key) => known.has(key)));
}

/**
 * Rows of the report, grouped by module in a fixed order: one row per area, with reading and writing. An area without
 * a read permission of its own (tasks, notes...) is read by whoever reads the project, as the server does.
 */
export function reportRows(catalog, granted) {
    const modules = new Map(MODULE_ORDER.map((module) => [module, new Map()]));
    for (const permission of catalog) {
        const areas = modules.get(permission.module) ?? modules.set(permission.module, new Map()).get(permission.module);
        const subject = subjectOf(permission.key);
        const row = areas.get(subject) ?? { subject, read: granted.has("PROJECT_READ"), write: false };
        row[permission.action === "READ" ? "read" : "write"] = granted.has(permission.key);
        areas.set(subject, row);
    }
    return [...modules].filter(([, areas]) => areas.size > 0).map(([module, areas]) => ({ module, rows: [...areas.values()] }));
}

/** A cell of a spreadsheet: quoted when needed, and never read as a formula (role names are typed by people). */
function cell(value) {
    let text = String(value ?? "");
    if (/^[=+\-@\t\r]/.test(text)) text = `'${text}`;
    return /[",;\n\r]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text;
}

/**
 * The whole matrix as CSV: one row per permission, one column per role.
 * @param {Array<{key: string, module: string, action: string}>} catalog
 * @param {Array<{label: string, granted: Set<string>}>} columns
 * @param {{module: string, area: string, action: string, yes: string, no: string}} headings translated words
 * @param {(permission: {key: string, module: string, action: string}) => {module: string, area: string, action: string}} describe
 */
export function permissionsCsv(catalog, columns, headings, describe) {
    const lines = [[headings.module, headings.area, headings.action, ...columns.map((column) => column.label)]];
    const ordered = [...catalog].sort((a, b) => MODULE_ORDER.indexOf(a.module) - MODULE_ORDER.indexOf(b.module));
    for (const permission of ordered) {
        const text = describe(permission);
        lines.push([text.module, text.area, text.action,
            ...columns.map((column) => (column.granted.has(permission.key) ? headings.yes : headings.no))]);
    }
    // The byte order mark lets spreadsheet programs read accented letters correctly.
    return "﻿" + lines.map((line) => line.map(cell).join(",")).join("\r\n") + "\r\n";
}

import { test } from "node:test";
import assert from "node:assert/strict";
import { grantedKeys, permissionsCsv, reportRows, subjectOf } from "../src/utils/permissions.js";

const catalog = [
    { key: "PROJECT_READ", module: "core", action: "READ", projectRoles: ["OWNER", "ADMIN", "EDITOR", "VIEWER"] },
    { key: "PROJECT_WRITE", module: "core", action: "WRITE", projectRoles: ["OWNER", "ADMIN", "EDITOR"] },
    { key: "TASK_WRITE", module: "core", action: "WRITE", projectRoles: ["OWNER", "ADMIN", "EDITOR"] },
    { key: "TIME_ENTRY_WRITE", module: "core", action: "WRITE", projectRoles: ["OWNER", "ADMIN", "EDITOR"] },
    { key: "BUDGET_READ", module: "finance", action: "READ", projectRoles: ["OWNER", "ADMIN", "EDITOR", "VIEWER"] },
    { key: "BUDGET_WRITE", module: "finance", action: "WRITE", projectRoles: ["OWNER", "ADMIN", "EDITOR"] },
];

test("areas group reading and writing of the same subject", () => {
    assert.equal(subjectOf("TASK_WRITE"), "TASK");
    assert.equal(subjectOf("TIME_ENTRY_WRITE"), "TIME_ENTRY");
    assert.equal(subjectOf("PROJECT_READ"), "PROJECT");
});

test("a project role holds what the catalog says it grants; a catalog role or a member only known keys", () => {
    assert.deepEqual([...grantedKeys(catalog, { kind: "project", role: "VIEWER" })].sort(), ["BUDGET_READ", "PROJECT_READ"]);
    assert.deepEqual([...grantedKeys(catalog, { kind: "role", permissions: ["BUDGET_WRITE", "task:create", "MEMBER_MANAGE"] })], ["BUDGET_WRITE"]);
});

test("rows follow the module order; areas without a read permission are read with the project", () => {
    const viewer = grantedKeys(catalog, { kind: "project", role: "VIEWER" });
    const groups = reportRows([...catalog].reverse(), viewer);
    assert.deepEqual(groups.map((group) => group.module), ["core", "finance"]);
    const rows = Object.fromEntries(groups[0].rows.map((row) => [row.subject, [row.read, row.write]]));
    assert.deepEqual(rows, { PROJECT: [true, false], TASK: [true, false], TIME_ENTRY: [true, false] });
    assert.deepEqual(groups[1].rows, [{ subject: "BUDGET", read: true, write: false }]);

    // Someone who cannot read the project reads none of its tasks either.
    const budgetsOnly = reportRows(catalog, new Set(["BUDGET_READ", "BUDGET_WRITE"]));
    assert.deepEqual(budgetsOnly[0].rows.find((row) => row.subject === "TASK"), { subject: "TASK", read: false, write: false });
    assert.deepEqual(budgetsOnly[1].rows[0], { subject: "BUDGET", read: true, write: true });
});

test("the CSV has a column per role, cannot carry formulas and keeps accents readable", () => {
    const csv = permissionsCsv(catalog.slice(0, 2), [
        { label: "Visualizzatore", granted: grantedKeys(catalog, { kind: "project", role: "VIEWER" }) },
        { label: "=HYPERLINK(\"x\")", granted: new Set(["PROJECT_WRITE"]) },
    ], { module: "Modulo", area: "Area", action: "Azione", yes: "Sì", no: "No" },
    (p) => ({ module: p.module, area: "Progetto, dati", action: p.action }));
    assert.ok(csv.startsWith("﻿"));
    const lines = csv.slice(1).trimEnd().split("\r\n");
    assert.equal(lines[0], `Modulo,Area,Azione,Visualizzatore,"'=HYPERLINK(""x"")"`);
    assert.equal(lines[1], `core,"Progetto, dati",READ,Sì,No`);
    assert.equal(lines[2], `core,"Progetto, dati",WRITE,No,Sì`);
});

import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { LIFECYCLE_STAGES, PROJECT_STATUSES, descendantIds, projectTree } from "../src/utils/project-states.js";

const projects = [
    { id: "leaf", parentProjectId: "middle" },
    { id: "root" },
    { id: "middle", parentProjectId: "root" },
    { id: "orphan", parentProjectId: "hidden-parent" },
    { id: "sibling", parentProjectId: "root" },
];

test("subprojects follow their parent depth-first, with depth and child count", () => {
    const tree = projectTree(projects).map(({ project, depth, childCount }) => [project.id, depth, childCount]);
    assert.deepEqual(tree, [
        ["root", 0, 2],
        ["middle", 1, 1],
        ["leaf", 2, 0],
        ["sibling", 1, 0],
        ["orphan", 0, 0],
    ]);
});

test("a project cannot move under itself or any of its descendants", () => {
    assert.deepEqual([...descendantIds(projects, "root")].sort(), ["leaf", "middle", "root", "sibling"]);
    assert.deepEqual([...descendantIds(projects, "leaf")], ["leaf"]);
});

test("status and stage maps match the backend enums, and every status has text, icon and tone", () => {
    const entity = readFileSync(
        new URL("../../src/main/java/com/lorenzodm/librepm/core/entity/Project.java", import.meta.url), "utf8");
    const values = (name) => entity.match(new RegExp(`enum ${name} \\{([^}]*)\\}`))[1]
        .split(",").map(v => v.trim()).filter(Boolean);
    assert.deepEqual(Object.keys(PROJECT_STATUSES), values("Status"));
    assert.deepEqual(Object.keys(LIFECYCLE_STAGES), values("LifecycleStage"));
    for (const state of Object.values(PROJECT_STATUSES)) {
        assert.ok(state.label && state.icon.startsWith("bi-") && state.tone);
    }

    const locales = ["en", "it"].map(lang => JSON.parse(readFileSync(
        new URL(`../src/locales/${lang}/translation.json`, import.meta.url), "utf8")));
    for (const state of [...Object.values(PROJECT_STATUSES), ...Object.values(LIFECYCLE_STAGES)]) {
        for (const locale of locales) assert.ok(locale[state.label], `missing translation for ${state.label}`);
    }
});

test("projects caught in a cycle in the data are still listed, once, at the top level", () => {
    const cyclic = [{ id: "a", parentProjectId: "b" }, { id: "b", parentProjectId: "a" }, { id: "solo" }];
    const tree = projectTree(cyclic).map(({ project, depth }) => [project.id, depth]);
    assert.deepEqual(tree, [["solo", 0], ["a", 0], ["b", 1]]);
});


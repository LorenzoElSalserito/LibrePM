import test from "node:test";
import assert from "node:assert/strict";
import { openTarget } from "../src/utils/navigation.js";

const target = { page: "finance", context: { lineId: "7" }, projectId: "X" };

/** A shell that writes down what it is asked, with the projects the server would give on a new read. */
function shell(projects, onServer) {
    const calls = [];
    return { calls, currentProject: { id: "A" }, projects, setCurrentProject: (p) => calls.push(`project ${p.id}`), navigate: (page) => calls.push(page),
        refreshProjects: async () => { calls.push("read again"); if (!onServer) throw new Error("offline"); return onServer; } };
}

test("a notification opens its own project, even one joined after the list was read", async () => {
    const known = shell([{ id: "A" }, { id: "X" }]);
    openTarget(known, target);
    // Without a new read nothing waits: the page changes in the same instant.
    assert.deepEqual(known.calls, ["project X", "finance"]);

    const joined = shell([{ id: "A" }], [{ id: "A" }, { id: "X" }]);
    await openTarget(joined, target);
    assert.deepEqual(joined.calls, ["read again", "project X", "finance"]);
});

test("without the project, or without the server, the page still opens", async () => {
    for (const onServer of [[{ id: "A" }], null]) {
        const left = shell([{ id: "A" }], onServer);
        await openTarget(left, target);
        assert.deepEqual(left.calls, ["read again", "finance"]);
    }
});

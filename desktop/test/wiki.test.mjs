import test from "node:test";
import assert from "node:assert/strict";
import { renderWiki, macroOptions, macroTasks, markdownText, wikiLinkTarget, wikiTree } from "../src/utils/wiki.js";

const tasks = [
    { id: "1", title: "Bozza | piano", statusName: "In corso", priorityName: "Alta", deadline: "2027-03-02", assignedToId: "me", type: "TASK", tags: [{ name: "comunicazione" }] },
    { id: "2", title: "<img src=x onerror=alert(1)>", statusName: "Da fare", priorityName: "Bassa", deadline: "2027-03-01", assignedToId: "other", isOverdue: true, type: "MEETING", tags: [] },
    { id: "3", title: "Archiviato", statusName: "In corso", archived: true, tags: [] },
];

test("page links point to the page by its title, and a missing page says so", () => {
    const pages = [{ id: "p-1", title: "Procedure acquisti" }];
    const out = renderWiki("Vedi [[procedure acquisti]] e [[Manca]].", { pages, t: (s) => s });
    assert.equal(out, "Vedi [Procedure acquisti](#wiki-p-1) e Manca *(page not found)*.");
    assert.equal(wikiLinkTarget("#wiki-p-1"), "p-1");
    assert.equal(wikiLinkTarget("https://example.org/#wiki-p-1"), null);
    assert.equal(wikiLinkTarget("javascript:alert(1)"), null);
});

test("the task macro lists the tasks that match its filters, escaped, and nothing is run", () => {
    assert.deepEqual(macroOptions(' status="In corso" assignee=me limit=5'), { status: "In corso", assignee: "me", limit: "5" });
    assert.deepEqual(macroTasks(tasks, {}, { currentUserId: "me" }).map((t) => t.id), ["2", "1"], "ordered by deadline, archived left out");
    assert.deepEqual(macroTasks(tasks, { assignee: "me" }, { currentUserId: "me" }).map((t) => t.id), ["1"]);
    assert.deepEqual(macroTasks(tasks, { status: "in corso" }).map((t) => t.id), ["1"]);
    assert.deepEqual(macroTasks(tasks, { tag: "Comunicazione" }).map((t) => t.id), ["1"]);
    assert.deepEqual(macroTasks(tasks, { type: "meeting" }).map((t) => t.id), ["2"]);
    assert.deepEqual(macroTasks(tasks, { due: "overdue" }).map((t) => t.id), ["2"]);
    assert.deepEqual(macroTasks(tasks, { limit: "1" }).map((t) => t.id), ["2"]);

    const out = renderWiki('Elenco:\n{{tasks priority="Alta"}}\nfine', { tasks, t: (s) => s });
    assert.match(out, /\| Task \| Status \| Priority \| Deadline \|\n\| --- \| --- \| --- \| --- \|\n\| Bozza \\\| piano \| In corso \| Alta \| 2027-03-02 \|/);
    const listed = renderWiki("{{tasks}}", { tasks });
    assert.ok(listed.includes("\\<img src=x onerror=alert\\(1\\)\\>") && !/(^|[^\\])<img/.test(listed), "markup in a task title is shown as text");
    assert.match(renderWiki('{{tasks status="Nessuno"}}', { tasks }), /No task matches this list/);
});

test("code blocks keep macros and links exactly as written", () => {
    const source = "```\n{{tasks}} [[Pagina]]\n```\n[[Pagina]]";
    const out = renderWiki(source, { pages: [{ id: "a", title: "Pagina" }], tasks });
    assert.ok(out.startsWith("```\n{{tasks}} [[Pagina]]\n```\n"));
    assert.ok(out.endsWith("[Pagina](#wiki-a)"));
});

test("markdown text escapes what Markdown or HTML would read as syntax", () => {
    assert.equal(markdownText("a|b <c> [d](e)\nf"), "a\\|b \\<c\\> \\[d\\]\\(e\\) f");
    assert.equal(markdownText("- voce"), "\\- voce");
});

test("pages come back as a tree in their order, with orphans kept", () => {
    const tree = wikiTree([
        { id: "b", parentId: null, title: "B", position: 1 },
        { id: "a", parentId: null, title: "A", position: 0 },
        { id: "a1", parentId: "a", title: "A1", position: 0 },
        { id: "x", parentId: "gone", title: "X", position: 0 },
    ]);
    assert.deepEqual(tree.map((p) => `${p.depth}:${p.id}`), ["0:a", "1:a1", "0:b", "0:x"]);
});

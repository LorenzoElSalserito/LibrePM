// Wiki pages: links between pages and the task macro. Both are plain text replacements made before the Markdown is
// shown: nothing in a page is ever run as code, and every value taken from a task is escaped.

const LINK = /\[\[([^[\]\n]{1,255})\]\]/g;
const MACRO = /\{\{\s*tasks((?:\s+[a-z]+=(?:"[^"\n]*"|[^\s}]+))*)\s*\}\}/g;
const OPTION = /([a-z]+)=(?:"([^"\n]*)"|([^\s}]+))/g;
const MAX_ROWS = 200;

/** Text that Markdown and HTML show as written, also inside a table cell. */
export function markdownText(value) {
    return String(value ?? "")
        .replace(/[\r\n]+/g, " ")
        .replace(/[\\`*_{}[\]()#+!|<>~]/g, (c) => `\\${c}`)
        .replace(/^(\s*)-/, "$1\\-")
        .trim();
}

/** The options of a macro: status, type, priority, tag, assignee (a name or "me"), due ("overdue") and limit. */
export function macroOptions(text) {
    const options = {};
    for (const [, key, quoted, bare] of String(text ?? "").matchAll(OPTION)) options[key] = quoted ?? bare;
    return options;
}

function sameText(a, b) {
    return String(a ?? "").trim().toLocaleLowerCase() === String(b ?? "").trim().toLocaleLowerCase();
}

/** The tasks a macro lists, in the order of their deadline and then title. */
export function macroTasks(tasks, options, { currentUserId } = {}) {
    const limit = Math.max(1, Math.min(MAX_ROWS, Number.parseInt(options.limit, 10) || 50));
    return (tasks ?? [])
        .filter((task) => !task.archived)
        .filter((task) => !options.status || sameText(task.statusName, options.status))
        .filter((task) => !options.type || sameText(task.type, options.type))
        .filter((task) => !options.priority || sameText(task.priorityName, options.priority))
        .filter((task) => !options.tag || (task.tags ?? []).some((tag) => sameText(tag.name, options.tag)))
        .filter((task) => !options.assignee || (options.assignee === "me" ? task.assignedToId === currentUserId : sameText(task.owner, options.assignee)))
        .filter((task) => options.due !== "overdue" || task.isOverdue === true)
        .sort((a, b) => String(a.deadline ?? "9999").localeCompare(String(b.deadline ?? "9999")) || String(a.title).localeCompare(String(b.title)))
        .slice(0, limit);
}

function table(rows, t, formatDate) {
    if (rows.length === 0) return `*${markdownText(t("No task matches this list."))}*`;
    const head = [t("Task"), t("Status"), t("Priority"), t("Deadline")].map(markdownText);
    const lines = [`| ${head.join(" | ")} |`, `| ${head.map(() => "---").join(" | ")} |`];
    for (const task of rows) {
        lines.push(`| ${[task.title, task.statusName, task.priorityName, task.deadline ? formatDate(task.deadline) : ""].map(markdownText).join(" | ")} |`);
    }
    return lines.join("\n");
}

/** The page's Markdown with links to other pages and task lists in place; code blocks are left exactly as written. */
export function renderWiki(markdown, { pages = [], tasks = [], currentUserId, t = (s) => s, formatDate = (d) => d } = {}) {
    const byTitle = new Map(pages.map((page) => [String(page.title).trim().toLocaleLowerCase(), page]));
    return String(markdown ?? "").split(/(```[\s\S]*?(?:```|$))/).map((part, index) => {
        if (index % 2 === 1) return part;
        return part
            .replace(MACRO, (_, text) => `\n\n${table(macroTasks(tasks, macroOptions(text), { currentUserId }), t, formatDate)}\n\n`)
            .replace(LINK, (_, title) => {
                const page = byTitle.get(title.trim().toLocaleLowerCase());
                return page ? `[${markdownText(page.title)}](#wiki-${page.id})` : `${markdownText(title)} *(${markdownText(t("page not found"))})*`;
            });
    }).join("");
}

/** The id of a page from a link made by renderWiki, or null for any other link. */
export function wikiLinkTarget(href) {
    return /^#wiki-([A-Za-z0-9-]{1,64})$/.exec(String(href ?? ""))?.[1] ?? null;
}

/** Pages as a tree in display order: each entry carries its depth. */
export function wikiTree(pages) {
    const children = new Map();
    for (const page of pages ?? []) {
        const key = page.parentId ?? null;
        if (!children.has(key)) children.set(key, []);
        children.get(key).push(page);
    }
    for (const list of children.values()) list.sort((a, b) => a.position - b.position || String(a.title).localeCompare(String(b.title)));
    const known = new Set((pages ?? []).map((p) => p.id));
    const out = [];
    const seen = new Set();
    const walk = (parentId, depth) => {
        for (const page of children.get(parentId) ?? []) {
            if (seen.has(page.id)) continue;
            seen.add(page.id);
            out.push({ ...page, depth });
            walk(page.id, depth + 1);
        }
    };
    walk(null, 0);
    // A page whose parent is gone shows at the top rather than disappearing.
    for (const page of pages ?? []) if (!seen.has(page.id) && !known.has(page.parentId)) { seen.add(page.id); out.push({ ...page, depth: 0 }); walk(page.id, 1); }
    return out;
}

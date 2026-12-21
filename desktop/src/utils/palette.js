// What the command palette offers: pages to go to, actions, recent items and search results, each with where it leads.

const RECENT_MAX = 6;

/** The search result kinds the palette shows, in order, with their group, icon and destination. */
const SEARCH_KINDS = [
    { key: "tasks", group: "Tasks", icon: "bi-check2-square", target: (r) => ({ page: "planner", context: { taskId: r.id } }) },
    { key: "notes", group: "Notes", icon: "bi-journal-text", target: (r) => ({ page: "notes", context: { noteId: r.id } }) },
    { key: "wiki", group: "Wiki", icon: "bi-book", target: (r) => ({ page: "notes", context: { mode: "wiki", pageId: r.id } }) },
    { key: "documents", group: "Documents", icon: "bi-file-earmark-text", target: (r) => ({ page: "notes", context: { mode: "documents", documentId: r.id } }) },
    { key: "meetings", group: "Meetings", icon: "bi-people", target: (r) => ({ page: "calendar", context: { mode: "meetings", meetingId: r.id } }) },
    { key: "grants", group: "Grants", icon: "bi-megaphone", target: (r) => ({ page: "grants", context: { tab: "calls", callId: r.id } }) },
    { key: "stakeholders", group: "Stakeholders", icon: "bi-diagram-3", target: (r) => ({ page: "stakeholders", context: { tab: "map", stakeholderId: r.id } }) },
];

/** Whether {@code text} contains every word of {@code query}, case and accents aside. */
export function matches(text, query) {
    const fold = (value) => String(value ?? "").normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();
    const haystack = fold(text);
    return fold(query).split(/\s+/).filter(Boolean).every((word) => haystack.includes(word));
}

/**
 * A search excerpt as plain text: the full-text index marks the matched words with {@code <mark>}, which the
 * palette does not render.
 */
export function plainSnippet(snippet) {
    return String(snippet ?? "").replace(/<\/?mark>/g, "").replace(/\s+/g, " ").trim();
}

/** The search answer as palette items, grouped by kind; {@code t} names the groups. */
export function searchItems(data, t) {
    return SEARCH_KINDS.flatMap((kind) => (data?.[kind.key] ?? []).map((result) => ({
        id: `${kind.key}:${result.id}`,
        group: t(kind.group),
        icon: kind.icon,
        label: result.title || t("Untitled"),
        sublabel: plainSnippet(result.snippet),
        target: { ...kind.target(result), projectId: result.projectId || null },
    })));
}

function recentKey(userId) {
    return `librepm_palette_recent_${userId}`;
}

/** The items the person opened last from the palette, newest first. */
export function readRecent(userId, storage = globalThis.localStorage) {
    if (!userId || !storage) return [];
    try {
        const list = JSON.parse(storage.getItem(recentKey(userId)) || "[]");
        return Array.isArray(list) ? list.filter((item) => item?.id && item?.label && item?.target?.page) : [];
    } catch {
        return [];
    }
}

/** Remembers an opened item at the head of the recent list, once, keeping the last few. */
export function rememberRecent(userId, item, storage = globalThis.localStorage) {
    if (!userId || !storage || !item?.target) return;
    const kept = { id: item.id, label: item.label, icon: item.icon, target: item.target };
    const list = [kept, ...readRecent(userId, storage).filter((other) => other.id !== item.id)].slice(0, RECENT_MAX);
    try {
        storage.setItem(recentKey(userId), JSON.stringify(list));
    } catch {
        // A full or refused storage only loses the list of recent items.
    }
}

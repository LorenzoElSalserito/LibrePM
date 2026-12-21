// Code repositories and what links them to tasks, as the renderer shows them.

/** Each kind of repository: its icon and the label key of its name. */
export const REPOSITORY_KINDS = {
    LOCAL: { icon: "bi-folder2-open", label: "code.kind.LOCAL" },
    GITHUB: { icon: "bi-github", label: "code.kind.GITHUB" },
    GITLAB: { icon: "bi-gitlab", label: "code.kind.GITLAB" },
};

/** A server refusal in the reader's language: the codes the code features answer with, or a general sentence. */
export function codeError(t, error) {
    const code = error?.message;
    return /^[A-Z_]+$/.test(code || "") ? t(`code.error.${code}`, { defaultValue: t("code.error.generic") }) : t("code.error.generic");
}

/** «PR n. 12», «MR !7», «a1b2c3d» for a commit, the name for a branch. */
export function linkLabel(t, link) {
    switch (link.kind) {
        case "PULL_REQUEST": return t("code.pullRequest", { number: link.ref });
        case "MERGE_REQUEST": return t("code.mergeRequest", { number: link.ref });
        case "COMMIT": return link.ref.slice(0, 7);
        default: return link.ref;
    }
}

/** Pull and merge requests first, then branches, then commits; newest first inside each group. */
export function sortLinks(links) {
    const order = { PULL_REQUEST: 0, MERGE_REQUEST: 0, BRANCH: 1, COMMIT: 2 };
    return [...(links || [])].sort((a, b) => (order[a.kind] - order[b.kind])
        || String(b.occurredAt || "").localeCompare(String(a.occurredAt || "")));
}

/** Whether a merged pull or merge request asks the person to close the task. */
export function proposesDone(links) {
    return (links || []).some((link) => link.state === "MERGED" && (link.kind === "PULL_REQUEST" || link.kind === "MERGE_REQUEST"));
}

/** The full address a provider calls, from the path the server gives (`/api/webhooks/…`) and the API base. */
export function webhookUrl(apiUrl, path) {
    return path ? `${String(apiUrl).replace(/\/api\/?$/, "")}${path}` : "";
}

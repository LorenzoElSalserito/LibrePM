/**
 * One map for the project domain states (suite contract §4): every chip shows text and an icon,
 * never colour alone. Labels are i18n keys.
 */
export const PROJECT_STATUSES = {
    ON_TRACK: { label: "On track", icon: "bi-check-circle", tone: "success" },
    AT_RISK: { label: "At risk", icon: "bi-exclamation-triangle", tone: "warning" },
    OFF_TRACK: { label: "Off track", icon: "bi-x-octagon", tone: "danger" },
    PAUSED: { label: "Paused", icon: "bi-pause-circle", tone: "neutral" },
    CLOSED: { label: "Closed", icon: "bi-check2-all", tone: "info" },
};

export const LIFECYCLE_STAGES = {
    CONCEPT: { label: "Concept", icon: "bi-lightbulb" },
    INITIATION: { label: "Initiation", icon: "bi-flag" },
    PLANNING: { label: "Planning", icon: "bi-calendar3" },
    EXECUTION: { label: "Execution", icon: "bi-play-circle" },
    MONITORING: { label: "Monitoring", icon: "bi-activity" },
    CLOSING: { label: "Closing", icon: "bi-box-arrow-in-down" },
};

/** Ids of a project and of every project below it: none of them can become its parent. */
export function descendantIds(projects, rootId) {
    const result = new Set([rootId]);
    let grew = true;
    while (grew) {
        grew = false;
        for (const project of projects) {
            if (project.parentProjectId && result.has(project.parentProjectId) && !result.has(project.id)) {
                result.add(project.id);
                grew = true;
            }
        }
    }
    return result;
}

/**
 * Depth-first order with each project's depth, so subprojects follow their parent. A project whose
 * parent is not in the list is shown at the top level, and so is any project the walk never reaches
 * (a cycle in the data): nothing disappears from the page.
 */
export function projectTree(projects) {
    const ids = new Set(projects.map(p => p.id));
    const children = new Map();
    for (const project of projects) {
        const parent = project.parentProjectId && ids.has(project.parentProjectId) ? project.parentProjectId : null;
        if (!children.has(parent)) children.set(parent, []);
        children.get(parent).push(project);
    }
    const ordered = [];
    const placed = new Set();
    const place = (project, depth) => {
        if (placed.has(project.id)) return;
        placed.add(project.id);
        ordered.push({ project, depth, childCount: (children.get(project.id) || []).length });
        for (const child of children.get(project.id) || []) place(child, depth + 1);
    };
    for (const project of children.get(null) || []) place(project, 0);
    for (const project of projects) place(project, 0);
    return ordered;
}

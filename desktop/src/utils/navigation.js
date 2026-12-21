// Opening something that lives in a project: the project is selected first, then its page opens on the item.

/** Opens {@code target} ({ page, context, projectId }) from the shell; nothing happens without a target. */
export function openTarget(shell, target) {
    if (!shell || !target) return;
    if (target.projectId && shell.currentProject?.id !== target.projectId) {
        const project = shell.projects?.find((p) => p.id === target.projectId);
        if (project) shell.setCurrentProject(project);
    }
    shell.navigate(target.page, target.context ?? null);
}

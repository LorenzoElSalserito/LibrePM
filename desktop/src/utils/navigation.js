// Opening something that lives in a project: the project is selected first, then its page opens on the item.

/** Opens {@code target} ({ page, context, projectId }) from the shell; nothing happens without a target. */
export async function openTarget(shell, target) {
    if (!shell || !target) return;
    if (target.projectId && shell.currentProject?.id !== target.projectId) {
        const wanted = (projects) => projects?.find((p) => p.id === target.projectId);
        // Someone may have added the person to the project after the list was read: then it is read again.
        const project = wanted(shell.projects) ?? wanted(await shell.refreshProjects().catch(() => []));
        if (project) shell.setCurrentProject(project);
    }
    shell.navigate(target.page, target.context ?? null);
}

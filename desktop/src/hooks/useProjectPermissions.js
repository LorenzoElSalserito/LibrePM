import { useEffect, useState } from "react";
import { librepm } from "@api/librepm.js";

/**
 * The current user's permissions in a project, as the server decides them. While they are loading, or if they cannot
 * be read, nothing is hidden: the server still refuses what is not allowed.
 * @returns {{can: (key: string) => boolean, known: boolean}} whether the user holds a permission, and whether the
 *     answer has come: what would only be refused can wait for it
 */
export function useProjectAccess(projectId, userId) {
    const [answer, setAnswer] = useState({});

    useEffect(() => {
        if (!projectId || !userId) return undefined;
        let current = true;
        librepm.myProjectPermissions(projectId)
            .then((keys) => { if (current) setAnswer({ projectId, granted: new Set(keys) }); })
            .catch(() => { if (current) setAnswer({ projectId }); });
        return () => { current = false; };
    }, [projectId, userId]);

    const known = answer.projectId === projectId;
    return { can: (key) => !known || !answer.granted || answer.granted.has(key), known };
}

/** Only the check, for what can be shown before the answer comes. */
export function useProjectPermissions(projectId, userId) {
    return useProjectAccess(projectId, userId).can;
}

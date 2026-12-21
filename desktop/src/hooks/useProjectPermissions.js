import { useEffect, useState } from "react";
import { librepm } from "@api/librepm.js";

/**
 * The current user's permissions in a project, as the server decides them. While they are loading, or if they cannot
 * be read, nothing is hidden: the server still refuses what is not allowed.
 * @returns {(key: string) => boolean} whether the user holds the permission
 */
export function useProjectPermissions(projectId, userId) {
    const [granted, setGranted] = useState(null);

    useEffect(() => {
        setGranted(null);
        if (!projectId || !userId) return undefined;
        let current = true;
        librepm.myProjectPermissions(projectId)
            .then((keys) => { if (current) setGranted(new Set(keys)); })
            .catch(() => {});
        return () => { current = false; };
    }, [projectId, userId]);

    return (key) => granted === null || granted.has(key);
}

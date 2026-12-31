import { useEffect, useState } from "react";
import { librepm } from "@api/librepm.js";
import { orEmpty } from "../utils/load-failed.js";

/**
 * Whether the user manages the project and its team: its owner or an administrator, as the server decides it.
 * @returns {boolean}
 */
export function useManagesProject(projectId, userId, ownerId) {
    const [manages, setManages] = useState(false);

    useEffect(() => {
        setManages(Boolean(userId) && ownerId === userId);
        if (!projectId || !userId) return undefined;
        let current = true;
        librepm.projectMembersList(projectId)
            .then((members) => {
                const role = (members || []).find((m) => (m.userId ?? m.user?.id) === userId)?.role;
                if (current && (role === "OWNER" || role === "ADMIN")) setManages(true);
            })
            .catch(orEmpty());
        return () => { current = false; };
    }, [projectId, userId, ownerId]);

    return manages;
}

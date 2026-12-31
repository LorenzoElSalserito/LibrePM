import { useState, useEffect, useCallback } from "react";
import { librepm } from "@api/librepm.js";

import { WorkflowContext } from "./workflow.js";
import { orEmpty } from "../utils/load-failed.js";

export function WorkflowProvider({ children }) {
    const [statuses, setStatuses] = useState([]);
    const [priorities, setPriorities] = useState([]);
    const [transitions, setTransitions] = useState([]);
    const [loaded, setLoaded] = useState(false);

    useEffect(() => {
        async function load() {
            try {
                const [s, p, w] = await Promise.all([
                    librepm.taskStatusesList(),
                    librepm.taskPrioritiesList(),
                    librepm.workflowTransitionsList().catch(orEmpty([])),
                ]);
                setStatuses(s || []);
                setPriorities(p || []);
                setTransitions(Array.isArray(w) ? w : []);
            } catch (e) {
                console.error("[WorkflowContext] Failed to load statuses/priorities:", e);
                orEmpty()(e);
            } finally {
                setLoaded(true);
            }
        }
        load();
    }, []);

    const getStatusById = useCallback((id) => statuses.find(s => s.id === id), [statuses]);
    const getStatusByName = useCallback((name) => statuses.find(s => s.name === name), [statuses]);
    const getPriorityById = useCallback((id) => priorities.find(p => p.id === id), [priorities]);
    const getPriorityByName = useCallback((name) => priorities.find(p => p.name === name), [priorities]);
    const reloadTransitions = useCallback(async () => {
        const w = await librepm.workflowTransitionsList();
        setTransitions(Array.isArray(w) ? w : []);
    }, []);

    // Show a lightweight spinner while workflow data loads (avoids full UI flash)
    if (!loaded) return (
        <div className="d-flex justify-content-center align-items-center" style={{height: '100%'}}>
            <div className="spinner-border spinner-border-sm text-primary" />
        </div>
    );

    return (
        <WorkflowContext.Provider value={{
            statuses,
            priorities,
            loaded,
            getStatusById,
            getStatusByName,
            getPriorityById,
            getPriorityByName,
            transitions,
            reloadTransitions,
        }}>
            {children}
        </WorkflowContext.Provider>
    );
}

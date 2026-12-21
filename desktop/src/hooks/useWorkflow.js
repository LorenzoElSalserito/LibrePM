import { useContext } from "react";
import { WorkflowContext } from "../context/workflow.js";

export function useWorkflow() {
    const ctx = useContext(WorkflowContext);
    if (!ctx) throw new Error("useWorkflow must be used within WorkflowProvider");
    return ctx;
}

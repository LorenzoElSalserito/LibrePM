import { librepm } from "@api/librepm.js";

/** The closed vocabularies of the document register, as the server knows them. */
export const DOCUMENT_TYPES = ["PLAN", "REPORT", "CONTRACT", "DELIVERABLE", "POLICY", "MINUTES", "OTHER"];
export const DOCUMENT_STATUSES = ["DRAFT", "IN_REVIEW", "APPROVED", "SUPERSEDED"];
export const DOCUMENT_STATUS_TONES = { DRAFT: "neutral", IN_REVIEW: "info", APPROVED: "success", SUPERSEDED: "warning" };

/** The remote storage of the desktop app, absent in a browser. */
export function remoteStorageBridge() {
    return typeof window !== "undefined" ? window.librepm?.remoteStorage ?? null : null;
}

/**
 * Copies the file of a document to the remote storage of the installation. Never throws: the outcome is
 * { ok, remotePath } or { ok: false, code } with a code of the suite contract.
 */
export async function copyDocumentToStorage(document, { projectId, projectName }, { bridge = remoteStorageBridge(), bytes = librepm.attachmentBytes } = {}) {
    if (!bridge) return { ok: false, code: "disabled" };
    if (!document?.assetId) return { ok: false, code: "invalidSettings" };
    try {
        const data = await bytes(document.assetId);
        const response = await bridge.copy({ projectId, projectName, docType: document.docType, title: document.title,
            fileName: document.fileName, data });
        return response?.ok ? { ok: true, remotePath: response.result.remotePath } : { ok: false, code: response?.code || "unreachable" };
    } catch {
        return { ok: false, code: "unreachable" };
    }
}

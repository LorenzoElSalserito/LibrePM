import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";

/**
 * Follow or stop following an item of a project (TASK, WIKI_PAGE, DOCUMENT, BUDGET or GRANT_CALL): whoever follows
 * it hears of the changes other people make. Hidden when the person cannot read the item.
 */
export default function WatchButton({ projectId, kind, entityId, title = null, className = "" }) {
    const { t } = useTranslation();
    // undefined while it loads, null when the person cannot follow the item.
    const [state, setState] = useState(undefined);
    const [busy, setBusy] = useState(false);

    useEffect(() => {
        let alive = true;
        if (!projectId || !entityId) {
            setState(null);
            return undefined;
        }
        setState(undefined);
        librepm.watchState(projectId, kind, entityId)
            .then((s) => { if (alive) setState(s ?? null); })
            .catch(() => { if (alive) setState(null); });
        return () => { alive = false; };
    }, [projectId, kind, entityId]);

    // While the state loads, an invisible button of the same size keeps the place, so the row does not jump.
    if (state === undefined) {
        return (
            <span className={`btn btn-sm btn-outline-secondary watch-toggle ${className}`} style={{ visibility: "hidden" }}
                aria-hidden="true" data-testid="watch-placeholder">
                <i className="bi bi-eye" aria-hidden="true"></i>
                {!title && <span>{t("watch.follow")}</span>}
                {!title && <span className="watch-count">0</span>}
            </span>
        );
    }
    if (!state) return null;

    const toggle = async () => {
        setBusy(true);
        try {
            setState(await librepm.watchSet(projectId, kind, entityId, !state.watching));
        } catch {
            toast.error(t("Error"));
        } finally {
            setBusy(false);
        }
    };

    const hint = state.watching ? t("watch.stopHint") : t("watch.hint");
    // A toggle keeps its name and says its state with aria-pressed. In a row of a list ({@code title} given) only the
    // eye shows, and the name says which item it follows.
    return (
        <button type="button" className={`btn btn-sm btn-outline-secondary watch-toggle ${className}`} aria-pressed={state.watching}
            disabled={busy} onClick={toggle} title={hint} aria-label={title ? t("watch.followItem", { title }) : undefined}>
            <i className={`bi ${state.watching ? "bi-eye-fill" : "bi-eye"}`} aria-hidden="true"></i>
            {!title && <span>{t("watch.follow")}</span>}
            {!title && <span className="watch-count" aria-hidden="true">{state.watchers}</span>}
            {!title && <span className="visually-hidden">{t("watch.count", { count: state.watchers })}</span>}
        </button>
    );
}

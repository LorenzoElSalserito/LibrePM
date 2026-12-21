import { Children, Fragment, isValidElement, useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";

/** Flattens fragments so every page action is measured and moved on its own. */
function flatten(nodes) {
    const out = [];
    Children.forEach(nodes, (node) => {
        if (node === null || node === undefined || node === false || node === "") return;
        if (isValidElement(node) && node.type === Fragment) out.push(...flatten(node.props.children));
        else out.push(node);
    });
    return out;
}

const isPrimary = (item) => isValidElement(item) && /\bbtn-primary\b/.test(item.props.className || "");

/**
 * Pages wrap their actions in one flex row: open it, so each action can move on its own.
 * The primary action goes first, whatever the page's order, so it is the last to move into «More actions».
 */
function actionsOf(children) {
    const items = flatten(children);
    const only = items.length === 1 ? items[0] : null;
    const actions = isValidElement(only) && only.type === "div" && /\bd-flex\b/.test(only.props.className || "") ? flatten(only.props.children) : items;
    return [...actions.filter(isPrimary), ...actions.filter((item) => !isPrimary(item))];
}

const GAP = 8;

/**
 * Actions of the current view, in a row at the top of the page body (suite contract §Shell 2.2, as AssociaGo's PageToolbar).
 *
 * A labelled group, not a toolbar: plain Tab order. The primary action comes first, then at most
 * `maxSecondary` secondary actions; the rest, and whatever does not fit, move into «More actions».
 * Widths are measured before paint, so the row never wraps and never scrolls sideways.
 * The overflow holds any control a page offers (buttons, selects, fields), so it is a
 * disclosure group rather than an ARIA menu; Escape closes it and returns focus to its button.
 */
export default function PageActions({ children, maxSecondary = 2 }) {
    const { t } = useTranslation();
    const items = actionsOf(children);
    // Actions that may be shown in the row: the primary ones plus at most `maxSecondary` others.
    const limit = Math.min(items.length, items.filter(isPrimary).length + maxSecondary);
    const signature = items.map((item, index) => (isValidElement(item) && item.key) || index).join("|");
    const rowRef = useRef(null);
    const moreRef = useRef(null);
    const popoverRef = useRef(null);
    const widths = useRef([]);
    const [visibleCount, setVisibleCount] = useState(limit);
    const [open, setOpen] = useState(false);

    // A new set of actions starts fully shown, so every item can be measured once.
    useLayoutEffect(() => {
        widths.current = [];
        setVisibleCount(limit);
        setOpen(false);
    }, [signature, limit]);

    const fit = useCallback(() => {
        const row = rowRef.current;
        if (!row) return;
        const cells = [...row.querySelectorAll(":scope > [data-action-index]")];
        cells.forEach((cell) => { widths.current[Number(cell.dataset.actionIndex)] = cell.getBoundingClientRect().width; });
        const candidates = widths.current.slice(0, limit);
        if (candidates.length < limit || candidates.some((w) => w === undefined)) return;
        const available = row.clientWidth;
        const total = candidates.reduce((sum, w, i) => sum + w + (i ? GAP : 0), 0);
        const moreWidth = (moreRef.current?.getBoundingClientRect().width || 40) + GAP;
        if (total + (limit < items.length ? moreWidth : 0) <= available) { setVisibleCount(limit); return; }
        let used = moreWidth, count = 0;
        for (const w of candidates) {
            if (used + w + (count ? GAP : 0) > available) break;
            used += w + (count ? GAP : 0);
            count += 1;
        }
        setVisibleCount(count);
    }, [items.length, limit]);

    useLayoutEffect(() => { fit(); });

    useEffect(() => {
        const row = rowRef.current;
        if (!row || typeof ResizeObserver === "undefined") return undefined;
        const observer = new ResizeObserver(() => fit());
        observer.observe(row.parentElement || row);
        return () => observer.disconnect();
    }, [fit]);

    useEffect(() => {
        if (!open) return undefined;
        const onKey = (event) => {
            if (event.key === "Escape") {
                event.stopPropagation();
                setOpen(false);
                moreRef.current?.focus();
            }
        };
        const onPointer = (event) => {
            if (!popoverRef.current?.contains(event.target) && !moreRef.current?.contains(event.target)) setOpen(false);
        };
        document.addEventListener("keydown", onKey, true);
        document.addEventListener("pointerdown", onPointer);
        return () => {
            document.removeEventListener("keydown", onKey, true);
            document.removeEventListener("pointerdown", onPointer);
        };
    }, [open]);

    useEffect(() => {
        if (open) popoverRef.current?.querySelector("button, select, input, a[href], [tabindex]:not([tabindex='-1'])")?.focus();
    }, [open]);

    if (items.length === 0) return <div className="jl-header-actions" role="group" aria-label={t("Page actions")} ref={rowRef} />;

    const hidden = items.slice(visibleCount);
    return (
        <div className="jl-header-actions" role="group" aria-label={t("Page actions")} ref={rowRef}>
            {items.slice(0, visibleCount).map((item, index) => (
                <div className="jl-action" data-action-index={index} key={(isValidElement(item) && item.key) || index}>{item}</div>
            ))}
            {hidden.length > 0 && (
                <div className="jl-action-more">
                    <button ref={moreRef} type="button" className="btn btn-sm btn-outline-secondary jl-icon-btn"
                        aria-expanded={open} aria-controls="page-actions-more" title={t("More actions")}
                        onClick={() => setOpen((value) => !value)}>
                        <i className="bi bi-three-dots" aria-hidden="true" />
                        <span className="visually-hidden">{t("More actions")}</span>
                    </button>
                    {open && (
                        <div id="page-actions-more" ref={popoverRef} className="jl-action-popover" role="group" aria-label={t("More actions")}>
                            {hidden.map((item, index) => (
                                <div className="jl-action-popover-item" key={(isValidElement(item) && item.key) || visibleCount + index}>{item}</div>
                            ))}
                        </div>
                    )}
                </div>
            )}
        </div>
    );
}

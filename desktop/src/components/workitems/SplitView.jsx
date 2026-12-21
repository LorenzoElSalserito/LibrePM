import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { SPLIT, clampSplit, splitKey } from "../../utils/workItemViews.js";

function storedWidth(userId) {
    try { return clampSplit(localStorage.getItem(splitKey(userId))); } catch { return SPLIT.initial; }
}

/**
 * Table and detail side by side. The separator moves with the pointer or the keyboard (arrows by 5%, Home and End to
 * the limits) and the width is kept per user on this computer. Without a detail the table takes the whole width; on
 * narrow windows the detail goes below the table (CSS).
 */
export default function SplitView({ userId, primary, secondary }) {
    const { t } = useTranslation();
    const primaryId = useId();
    const container = useRef(null);
    const [width, setWidth] = useState(() => storedWidth(userId));
    const dragging = useRef(false);

    useEffect(() => { setWidth(storedWidth(userId)); }, [userId]);

    const keep = (value) => {
        const next = clampSplit(value);
        setWidth(next);
        try { localStorage.setItem(splitKey(userId), String(next)); } catch { /* private mode: width lasts the session */ }
    };

    const fromPointer = (event) => {
        const box = container.current?.getBoundingClientRect();
        if (!box || box.width === 0) return null;
        return ((event.clientX - box.left) / box.width) * 100;
    };

    const onKeyDown = (event) => {
        const moves = { ArrowLeft: width - SPLIT.step, ArrowRight: width + SPLIT.step, Home: SPLIT.min, End: SPLIT.max };
        if (!(event.key in moves)) return;
        event.preventDefault();
        keep(moves[event.key]);
    };

    return (
        <div ref={container} className={`jl-split${secondary ? " has-detail" : ""}`} style={{ "--jl-split": `${width}%` }}>
            <div id={primaryId} className="jl-split-primary">{primary}</div>
            {secondary && (
                <>
                    <div
                        className="jl-split-handle"
                        role="separator"
                        tabIndex={0}
                        aria-orientation="vertical"
                        aria-controls={primaryId}
                        aria-label={t("Resize the table and the detail")}
                        aria-valuemin={SPLIT.min}
                        aria-valuemax={SPLIT.max}
                        aria-valuenow={width}
                        aria-valuetext={t("Table {{percent}}% of the width", { percent: width })}
                        onKeyDown={onKeyDown}
                        onPointerDown={(event) => { dragging.current = true; event.currentTarget.setPointerCapture(event.pointerId); }}
                        onPointerMove={(event) => { if (dragging.current) { const value = fromPointer(event); if (value !== null) setWidth(clampSplit(value)); } }}
                        onPointerUp={(event) => { if (!dragging.current) return; dragging.current = false; const value = fromPointer(event); keep(value ?? width); }}
                        onPointerCancel={() => { dragging.current = false; keep(width); }}
                    />
                    <div className="jl-split-secondary">{secondary}</div>
                </>
            )}
        </div>
    );
}

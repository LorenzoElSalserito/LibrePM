import { useLayoutEffect, useRef, useState } from "react";

const GAP = 4;
const EDGE = 8;

/**
 * A button that opens a list of commands (`<li>` with `.dropdown-item` buttons). The list is a popover: it lies above
 * cards, columns and dialogs, and what scrolls around it never cuts it. Arrows, Home and End move among the commands;
 * Esc, Tab and a click elsewhere close.
 *
 * @param {object} trigger properties of the button, its content included
 */
export default function ActionMenu({ trigger, align = "end", className = "", children }) {
    const [open, setOpen] = useState(false);
    const rootRef = useRef(null);
    const buttonRef = useRef(null);
    const listRef = useRef(null);
    // The command that takes focus on opening, from the keyboard: 0 the first, -1 the last.
    const startRef = useRef(null);

    const commands = () => [...listRef.current.querySelectorAll("button:not(:disabled)")];

    useLayoutEffect(() => {
        if (!open) return undefined;
        const list = listRef.current;
        const place = () => {
            const at = buttonRef.current.getBoundingClientRect();
            list.style.maxHeight = "";
            const { width, height } = list.getBoundingClientRect();
            const below = window.innerHeight - at.bottom - GAP - EDGE;
            const above = at.top - GAP - EDGE;
            const up = height > below && above > below;
            const shown = Math.min(height, up ? above : below);
            const left = align === "end" ? at.right - width : at.left;
            list.style.maxHeight = `${shown}px`;
            list.style.top = `${up ? at.top - GAP - shown : at.bottom + GAP}px`;
            list.style.left = `${Math.max(EDGE, Math.min(left, window.innerWidth - width - EDGE))}px`;
        };
        const closeOutside = (event) => { if (!rootRef.current.contains(event.target)) setOpen(false); };
        list.showPopover();
        place();
        if (startRef.current !== null) commands().at(startRef.current)?.focus();
        startRef.current = null;
        document.addEventListener("pointerdown", closeOutside);
        window.addEventListener("resize", place);
        window.addEventListener("scroll", place, true);
        return () => {
            document.removeEventListener("pointerdown", closeOutside);
            window.removeEventListener("resize", place);
            window.removeEventListener("scroll", place, true);
            list.hidePopover();
        };
    }, [open, align]);

    const openAt = (start) => { startRef.current = start; setOpen(true); };
    // Focus goes back to the button: a dialog opened by a command returns it there when it closes.
    const close = () => { setOpen(false); buttonRef.current.focus(); };

    const onKeyDown = (event) => {
        if (!["ArrowDown", "ArrowUp", "Home", "End", "Escape", "Tab"].includes(event.key)) return;
        if (!open) {
            if (event.key.startsWith("Arrow")) { event.preventDefault(); openAt(event.key === "ArrowDown" ? 0 : -1); }
            return;
        }
        if (event.key === "Tab") { close(); return; }
        event.preventDefault();
        // Esc closes the list only, not the dialog around it.
        if (event.key === "Escape") { event.stopPropagation(); close(); return; }
        const items = commands();
        const index = items.indexOf(document.activeElement);
        const next = { Home: 0, End: -1, ArrowDown: (index + 1) % items.length, ArrowUp: index <= 0 ? -1 : index - 1 }[event.key];
        items.at(next)?.focus();
    };

    return (
        <div ref={rootRef} className={className} onKeyDown={onKeyDown}>
            <button type="button" {...trigger} ref={buttonRef} aria-expanded={open}
                onClick={(event) => (open ? close() : openAt(event.detail === 0 ? 0 : null))} />
            <ul ref={listRef} popover="manual" className="dropdown-menu jl-action-menu"
                onClick={(event) => { if (event.target.closest("button")) close(); }}>
                {children}
            </ul>
        </div>
    );
}

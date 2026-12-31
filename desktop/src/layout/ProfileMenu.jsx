import { useEffect, useId, useRef, useState } from "react";

/**
 * The profile button and its menu, as the suite contract asks (WAI-ARIA menu button): Enter, Space and Down open it on
 * the first command, Up on the last; arrows, Home and End move in a circle; Esc closes and returns to the button, Tab
 * and a click elsewhere close.
 *
 * @author Lorenzo DM
 * @since 0.2.0
 */
export default function ProfileMenu({ initials = "U", title, subtitle, items = [] }) {
    const id = useId();
    // Position of the command to focus on opening (0 the first, -1 the last); null when the menu is closed.
    const [start, setStart] = useState(null);
    const rootRef = useRef(null);
    const buttonRef = useRef(null);
    const menuRef = useRef(null);
    const open = start !== null;
    // The visible initials are part of the name: voice control finds the button by them. It would skip a parenthesis.
    const name = `${title}, ${initials}`;

    const commands = () => [...menuRef.current.querySelectorAll('[role="menuitem"]')];
    const close = () => { setStart(null); buttonRef.current.focus(); };

    useEffect(() => {
        if (!open) return undefined;
        commands().at(start)?.focus();
        const closeOutside = (event) => { if (!rootRef.current.contains(event.target)) setStart(null); };
        document.addEventListener("pointerdown", closeOutside);
        return () => document.removeEventListener("pointerdown", closeOutside);
    }, [open, start]);

    const onButtonKeyDown = (event) => {
        if (event.key !== "ArrowDown" && event.key !== "ArrowUp") return;
        event.preventDefault();
        setStart(event.key === "ArrowDown" ? 0 : -1);
    };

    const onMenuKeyDown = (event) => {
        if (event.key === "Tab") { setStart(null); return; }
        if (!["ArrowDown", "ArrowUp", "Home", "End", "Escape"].includes(event.key)) return;
        event.preventDefault();
        if (event.key === "Escape") { close(); return; }
        const list = commands();
        const index = list.indexOf(document.activeElement);
        list.at({ Home: 0, End: -1, ArrowDown: (index + 1) % list.length, ArrowUp: index - 1 }[event.key]).focus();
    };

    return (
        <div className="profile-menu" ref={rootRef}>
            <button ref={buttonRef} type="button" className="profile-avatar" title={title} aria-label={name}
                aria-haspopup="menu" aria-expanded={open} aria-controls={open ? `${id}-menu` : undefined}
                onClick={() => setStart(open ? null : 0)} onKeyDown={onButtonKeyDown}>
                {initials}
            </button>

            {open && (
                <div className="profile-dropdown">
                    <div className="profile-dropdown-header">
                        <div className="profile-dropdown-avatar" aria-hidden="true">{initials}</div>
                        <div className="profile-dropdown-info">
                            <div className="profile-dropdown-title">{title}</div>
                            {subtitle && <div className="profile-dropdown-subtitle">{subtitle}</div>}
                        </div>
                    </div>

                    <hr className="dropdown-divider" />

                    <div className="profile-dropdown-items" role="menu" id={`${id}-menu`} aria-label={title}
                        ref={menuRef} onKeyDown={onMenuKeyDown}>
                        {items.map((item, index) => (item.type === "sep" ? <hr key={index} className="dropdown-divider" /> : (
                            <button key={item.id} type="button" role="menuitem" tabIndex={-1} className="profile-dropdown-item"
                                onClick={() => { close(); item.onClick?.(); }}>
                                {item.icon && <i className={`bi ${item.icon} me-2`} aria-hidden="true"></i>}
                                {item.label}
                            </button>
                        )))}
                    </div>
                </div>
            )}
        </div>
    );
}

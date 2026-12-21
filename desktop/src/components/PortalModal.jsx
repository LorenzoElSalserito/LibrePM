import { useEffect, useRef, useCallback, useState } from "react";
import { createPortal } from "react-dom";

const FOCUSABLE =
    'a[href], button:not([disabled]), input:not([type=hidden]):not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

/**
 * Modal dialog rendered in document.body. Escape and the backdrop call `onClick`; the first field
 * (or `[autofocus]`) receives focus once on mount, Tab stays inside the topmost dialog and focus
 * returns to the opener on close. `labelledBy` names the dialog for assistive technology.
 *
 * @author Lorenzo DM
 * @since 0.6.13
 */
export default function PortalModal({ children, className = "", style = {}, onClick, labelledBy }) {
    const mount = document.body;
    const modalRef = useRef(null);
    const onClickRef = useRef(onClick);
    // Read on the first render: fields with autoFocus take focus during commit, before any effect runs.
    const [opener] = useState(() => document.activeElement);

    // Keep the ref always up to date with the latest callback
    useEffect(() => {
        onClickRef.current = onClick;
    }, [onClick]);

    // Effect for event handling (ESC and backdrop)
    useEffect(() => {
        const handleEsc = (e) => {
            if (e.key === "Escape" && onClickRef.current) {
                onClickRef.current();
            }
        };

        // Tab wraps at the dialog edges; focus inside portals outside the dialog (date pickers) is left alone.
        const handleTab = (e) => {
            const dialog = modalRef.current;
            if (e.key !== "Tab" || !dialog) return;
            const open = document.querySelectorAll('[data-portal-modal="true"]');
            if (open[open.length - 1] !== dialog.parentElement) return;
            const focusable = [...dialog.querySelectorAll(FOCUSABLE)].filter((el) => el.offsetParent !== null);
            if (focusable.length === 0) return;
            const first = focusable[0];
            const last = focusable[focusable.length - 1];
            const active = document.activeElement;
            if (!dialog.contains(active)) {
                if (active === document.body) {
                    e.preventDefault();
                    first.focus();
                }
                return;
            }
            if (e.shiftKey && active === first) {
                e.preventDefault();
                last.focus();
            } else if (!e.shiftKey && active === last) {
                e.preventDefault();
                first.focus();
            }
        };

        document.addEventListener("keydown", handleEsc);
        document.addEventListener("keydown", handleTab);
        return () => {
            document.removeEventListener("keydown", handleEsc);
            document.removeEventListener("keydown", handleTab);
        };
    }, []);

    // Effect for modal setup/teardown (style and focus)
    useEffect(() => {
        const originalOverflow = mount.style.overflow;
        mount.style.overflow = "hidden";
        mount.classList.add("modal-open");

        // Force reflow for transitions
        if (modalRef.current) {
            void modalRef.current.offsetHeight;
        }

        // Initial focus, unless the user (or an autoFocus field) already moved focus into the dialog:
        // stealing it back would interrupt typing in another field.
        const timer = setTimeout(() => {
            if (modalRef.current && !modalRef.current.contains(document.activeElement)) {
                const autoFocusEl = modalRef.current.querySelector('[autofocus], [data-autofocus="true"]');
                const firstFocusableEl = modalRef.current.querySelector('input:not([type=hidden]), textarea, select, button');
                
                const targetEl = autoFocusEl || firstFocusableEl;

                if (targetEl) {
                    try {
                        targetEl.focus({ preventScroll: true });
                    } catch (e) {
                        try { targetEl.focus(); } catch (e2) { /* ignore */ }
                    }
                }
            }
        }, 100);

        return () => {
            clearTimeout(timer);
            mount.style.overflow = originalOverflow;
            mount.classList.remove("modal-open");
            if (opener instanceof HTMLElement && opener.isConnected) opener.focus({ preventScroll: true });
        };
    }, [mount, opener]);

    const handleBackdropClick = useCallback((e) => {
        if (e.target === e.currentTarget && onClickRef.current) {
            onClickRef.current();
        }
    }, []);

    const handleDialogClick = useCallback((e) => {
        e.stopPropagation();
    }, []);

    return createPortal(
        <div
            className="modal fade show d-block"
            style={{ backgroundColor: "rgba(0,0,0,0.5)", zIndex: 10000 }}
            onClick={handleBackdropClick}
            data-portal-modal="true"
        >
            <div
                ref={modalRef}
                role="dialog"
                aria-modal="true"
                aria-labelledby={labelledBy}
                className={`modal-dialog ${className}`}
                style={style}
                onClick={handleDialogClick}
            >
                <div
                    className="modal-content"
                    style={{
                        maxHeight: "calc(100vh - 3.5rem)",
                        overflowY: "auto"
                    }}
                >
                    {children}
                </div>
            </div>
        </div>,
        mount
    );
}

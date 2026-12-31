import React, { useEffect, useId, useRef } from 'react';
import './modal.css';

function Modal({ children, title, onClose }) {
  const modalRef = useRef(null);
  const titleId = useId();

  // Escape closes only this dialog: handled in the capture phase and stopped, so a PortalModal
  // underneath (for example Project Detail) stays open.
  useEffect(() => {
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        event.stopPropagation();
        onClose();
      } else if (event.key === 'Tab') {
        const controls = [...modalRef.current.querySelectorAll('button:not(:disabled), [href], input, select, textarea')];
        const edge = event.shiftKey ? controls[0] : controls.at(-1);
        if (document.activeElement !== edge && modalRef.current.contains(document.activeElement)) return;
        event.preventDefault();
        (event.shiftKey ? controls.at(-1) : controls[0])?.focus();
      }
    };
    document.addEventListener('keydown', handleKeyDown, true);
    return () => document.removeEventListener('keydown', handleKeyDown, true);
  }, [onClose]);

  // Keeps the focus inside the dialog
  useEffect(() => {
    const firstFocusableElement = modalRef.current?.querySelector(
      'button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])'
    );
    firstFocusableElement?.focus();
  }, []);

  return (
    <div className="modal-backdrop lp-confirm-layer" data-portal-modal="true" onMouseDown={onClose}>
      <div
        ref={modalRef}
        className="modal-container"
        onMouseDown={(e) => e.stopPropagation()} // Evita chiusura se si clicca dentro il modale
        role="dialog"
        aria-modal="true"
        aria-labelledby={title ? titleId : undefined}
      >
        {title && <h3 id={titleId} className="modal-title">{title}</h3>}
        {children}
      </div>
    </div>
  );
}

export default Modal;

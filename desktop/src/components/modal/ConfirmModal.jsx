import React from 'react';
import { useTranslation } from 'react-i18next';
import Modal from './Modal';

/** Asks before an action. `name` says which thing it is about, when the title does not. */
function ConfirmModal({ title, name, message, confirmLabel, danger = false, onConfirm, onCancel }) {
  const { t } = useTranslation();
  return (
    <Modal title={title} onClose={onCancel}>
      <div className="modal-body">
        {name && <p className="fw-semibold text-break">{name}</p>}
        {message && <p>{message}</p>}
      </div>
      <div className="modal-footer">
        <button type="button" className="btn btn-secondary" onClick={onCancel}>
          {t("Cancel")}
        </button>
        <button type="button" className={`btn ${danger ? 'btn-danger' : 'btn-primary'}`} onClick={onConfirm} autoFocus>
          {confirmLabel || t("Confirm")}
        </button>
      </div>
    </Modal>
  );
}

export default ConfirmModal;

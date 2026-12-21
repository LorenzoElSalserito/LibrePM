import { useState } from "react";
import { useTranslation } from "react-i18next";
import PrivacyNoticeModal from "./PrivacyNoticeModal.jsx";

export default function PrivacyGate({ userId, children }) {
    const { t } = useTranslation();
    const key = `librepm_privacy_notice_ack_${userId}`;
    const [acknowledged, setAcknowledged] = useState(() => {
        try {
            const value = localStorage.getItem(key);
            return value !== null && Number.isFinite(Date.parse(value)) && new Date(value).toISOString() === value;
        } catch { return false; }
    });
    const [open, setOpen] = useState(false);
    function acknowledge() {
        try { localStorage.setItem(key, new Date().toISOString()); }
        catch { /* Without storage the next visit requires acknowledgement again. */ }
        setAcknowledged(true);
        setOpen(false);
    }
    return <>
        {acknowledged ? <>
            <button type="button" className="btn btn-outline-secondary mb-3" onClick={() => setOpen(true)} data-testid="privacy-reopen">{t("privacyNotice.reopen")}</button>
            {children}
        </> : <section className="card" data-testid="privacy-gate"><div className="card-body">
            <h2 className="h5">{t("privacyNotice.gateTitle")}</h2>
            <p className="text-muted">{t("privacyNotice.gateDescription")}</p>
            <button type="button" className="btn btn-primary" onClick={() => setOpen(true)} data-testid="privacy-open">{t("privacyNotice.open")}</button>
        </div></section>}
        {open && <PrivacyNoticeModal onAcknowledge={acknowledge} />}
    </>;
}

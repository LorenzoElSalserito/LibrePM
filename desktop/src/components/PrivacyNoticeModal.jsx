import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { useTranslation } from "react-i18next";
import "../styles/privacy.css";

export default function PrivacyNoticeModal({ remote = false, onAcknowledge }) {
    const { t } = useTranslation();
    const [checked, setChecked] = useState(false);
    const [downloadError, setDownloadError] = useState(false);
    const dialog = useRef(null);
    useEffect(() => {
        const previous = document.activeElement;
        const root = document.getElementById("root");
        const wasInert = root.inert;
        root.inert = true;
        dialog.current.focus();
        return () => { root.inert = wasInert; if (previous?.isConnected) previous.focus(); };
    }, []);
    async function download() {
        setDownloadError(false);
        try {
            const response = await fetch(new URL("./templates/informativa-privacy-modello.odt", document.baseURI));
            if (!response.ok) throw new Error("Template unavailable");
            const url = URL.createObjectURL(await response.blob());
            const link = document.createElement("a");
            link.href = url;
            link.download = t("privacyNotice.fileName");
            document.body.append(link);
            link.click();
            link.remove();
            setTimeout(() => URL.revokeObjectURL(url), 1000);
        } catch { setDownloadError(true); }
    }
    function handleKey(event) {
        event.stopPropagation();
        if (event.key === "Escape") event.preventDefault();
        if (event.key !== "Tab") return;
        const controls = [...dialog.current.querySelectorAll('button:not(:disabled), input:not(:disabled)')];
        const first = controls[0], last = controls.at(-1);
        if (event.shiftKey && (document.activeElement === first || document.activeElement === dialog.current)) {
            event.preventDefault(); last.focus();
        } else if (!event.shiftKey && (document.activeElement === last || document.activeElement === dialog.current)) {
            event.preventDefault(); first.focus();
        }
    }
    return createPortal(<div className="privacy-notice-backdrop" data-theme={document.documentElement.dataset.theme || (window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light")}>
        <section className="privacy-notice" role="dialog" aria-modal="true" aria-labelledby="privacy-notice-title"
            aria-describedby="privacy-notice-description" tabIndex={-1} ref={dialog} onKeyDown={handleKey}>
            <h2 id="privacy-notice-title">{t("privacyNotice.title")}</h2>
            <p id="privacy-notice-description">{t("privacyNotice.description")}</p>
            {remote && <p className="privacy-notice-remote">{t("privacyNotice.remote")}</p>}
            <button type="button" className="btn btn-outline-primary" onClick={download} data-testid="privacy-template-download">{t("privacyNotice.download")}</button>
            {downloadError && <p role="alert" className="text-danger mt-3">{t("privacyNotice.downloadError")}</p>}
            <label className="privacy-notice-check"><input type="checkbox" checked={checked} onChange={event => setChecked(event.target.checked)} />
                <span>{t("privacyNotice.acknowledgement")}</span></label>
            <button type="button" className="btn btn-primary" disabled={!checked} onClick={onAcknowledge} data-testid="privacy-acknowledge">{t("privacyNotice.continue")}</button>
        </section>
    </div>, document.body);
}

import { useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { useTranslation } from "react-i18next";
import Logo from "../assets/icon.png";
import { DONATION_TIERS, donationUrl, supportIsDue, supportMonth, supportStorageKey } from "../utils/support.js";
import "../styles/support.css";

export default function SupportPrompt({ userId, manualOpen, onOpenChange, theme }) {
    const { t } = useTranslation();
    const [monthlyOpen, setMonthlyOpen] = useState(() => {
        try {
            const key = supportStorageKey(userId);
            const previousVersion = localStorage.getItem(`${key}:version`);
            return supportIsDue(localStorage.getItem(key)) || (previousVersion !== null && previousVersion !== __APP_VERSION__);
        }
        catch { return true; }
    });
    const card = useRef(null);
    const opener = useRef(null);
    const open = monthlyOpen || manualOpen;

    const close = useCallback(() => {
        if (card.current?.contains(document.activeElement) && opener.current?.isConnected)
            opener.current.focus();
        setMonthlyOpen(false);
        onOpenChange(false);
    }, [onOpenChange]);

    useEffect(() => {
        if (!open) return;
        const element = card.current;
        // A queued prompt may be hidden behind onboarding or another application dialog.
        const observer = new IntersectionObserver((entries) => {
            if (!entries.some(entry => entry.isIntersecting)) return;
            try {
                const key = supportStorageKey(userId);
                const now = new Date();
                if (supportIsDue(localStorage.getItem(key), now)) localStorage.setItem(key, supportMonth(now));
                localStorage.setItem(`${key}:version`, __APP_VERSION__);
            }
            catch { /* The current session remains usable when storage is unavailable. */ }
            observer.disconnect();
        });
        observer.observe(element);
        return () => observer.disconnect();
    }, [open, userId]);

    useEffect(() => {
        if (!open) return;
        if (manualOpen) {
            opener.current = document.activeElement;
            card.current?.focus({ preventScroll: true });
        }
        const visible = () => card.current?.getClientRects().length > 0;
        const outside = event => {
            if (visible() && !card.current.contains(event.target)) close();
        };
        const keydown = event => {
            if (visible() && (event.key === "Escape" || ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k"))) {
                if (event.key === "Escape") event.stopPropagation();
                close();
            }
        };
        document.addEventListener("pointerdown", outside, true);
        document.addEventListener("keydown", keydown);
        return () => {
            document.removeEventListener("pointerdown", outside, true);
            document.removeEventListener("keydown", keydown);
        };
    }, [open, manualOpen, close]);

    if (!open) return null;
    return createPortal(
        <section className="support-popup" data-theme={theme} role="dialog" aria-modal="false"
            aria-labelledby="support-title" aria-describedby="support-description" tabIndex={-1} ref={card}>
            <div className="support-popup-brand">
                <img src={Logo} alt="" width="40" height="40" />
                <span>LibrePM<span className="support-popup-kicker">{t("support.kicker")}</span></span>
                <button type="button" className="support-popup-close" aria-label={t("Close")} onClick={close}>
                    <i className="bi bi-x-lg" aria-hidden="true" />
                </button>
            </div>
            <div aria-live="polite">
                <h2 id="support-title">{t("support.title")}</h2>
                <p id="support-description">{t("support.description")}</p>
            </div>
            <div className="support-tiers" aria-label={t("support.amounts")}>
                {DONATION_TIERS.map(tier => (
                    <a key={tier.amount} href={donationUrl(tier.amount)} target="_blank" rel="noopener noreferrer"
                        className={`support-tier${tier.suggested ? " support-tier-suggested" : ""}`}>
                        <span className="support-tier-heading"><strong>{tier.amount} €</strong>
                            {tier.suggested && <span className="support-tier-badge">{t("support.suggested")}</span>}
                        </span>
                        <span>{t(tier.effect)}</span>
                    </a>
                ))}
            </div>
            <a className="support-other" href={donationUrl()} target="_blank" rel="noopener noreferrer">
                {t("support.other")} <i className="bi bi-arrow-up-right" aria-hidden="true" />
            </a>
            <p className="support-popup-note">{t("support.note")}</p>
            <button type="button" className="support-continue" onClick={close}>{t("support.continue")}</button>
        </section>, document.body,
    );
}

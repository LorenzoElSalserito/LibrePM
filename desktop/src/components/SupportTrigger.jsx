import { useTranslation } from "react-i18next";

export default function SupportTrigger({ onClick, panel = false, compact = false }) {
    const { t } = useTranslation();
    return <button type="button" className={panel ? "support-panel-trigger" : "jl-support-trigger"}
        onClick={onClick} title={t("support.open")} aria-label={t("support.open")}
        data-testid={panel ? "support-panel-trigger" : "support-sidebar-trigger"}>
        <i className="bi bi-heart" aria-hidden="true" />
        {!compact && <span>{t("support.open")}</span>}
        {panel && <i className="bi bi-chevron-right ms-auto" aria-hidden="true" />}
    </button>;
}

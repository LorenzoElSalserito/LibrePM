import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import BudgetTab from "../components/finance/BudgetTab.jsx";
import FundingTab from "../components/finance/FundingTab.jsx";
import CostsTab from "../components/finance/CostsTab.jsx";
import RatesTab from "../components/finance/RatesTab.jsx";
import AnalyticsTab from "../components/finance/AnalyticsTab.jsx";

const TABS = [
    { key: "budget", label: "Budget", icon: "bi-calculator" },
    { key: "funding", label: "Funding", icon: "bi-cash-stack" },
    { key: "costs", label: "Costs", icon: "bi-receipt" },
    { key: "rates", label: "Rates", icon: "bi-person-badge" },
    { key: "analytics", label: "Analytics", icon: "bi-graph-up" },
];

/** Project finance: budgets with their versions, funding, recorded costs, hourly rates and analytics. */
export default function FinancePage({ shell }) {
    const { t } = useTranslation();
    const projectId = shell?.currentProject?.id;
    const userId = shell?.currentUser?.id;
    const navContext = shell?.navContext;
    const requested = navContext?.tab;
    const [tab, setTab] = useState(TABS.some((x) => x.key === requested) ? requested : "budget");

    // Each navigation brings a new context: the tab it names opens, also when asked for twice.
    useEffect(() => {
        if (TABS.some((x) => x.key === navContext?.tab)) setTab(navContext.tab);
    }, [navContext]);

    useEffect(() => {
        shell?.setTitle?.(t("Finance"));
        shell?.setHeaderActions?.(null);
        shell?.setRightPanel?.(null);
    }, [shell, t]);

    if (!projectId) {
        return (
            <div className="text-center py-5 text-muted">
                <i className="bi bi-folder2-open fs-1 d-block mb-3" aria-hidden="true"></i>
                <p>{t("Select a project")}</p>
            </div>
        );
    }

    return (
        <div className="container-fluid p-4">
            <ul className="nav nav-tabs mb-4">
                {TABS.map(({ key, label, icon }) => (
                    <li className="nav-item" key={key}>
                        <button type="button" className={`nav-link ${tab === key ? "active" : ""}`} onClick={() => setTab(key)}
                            aria-current={tab === key ? "page" : undefined}>
                            <i className={`bi ${icon} me-1`} aria-hidden="true"></i>{t(label)}
                        </button>
                    </li>
                ))}
            </ul>
            {tab === "budget" && <BudgetTab key={projectId} projectId={projectId} userId={userId} />}
            {tab === "funding" && <FundingTab key={projectId} projectId={projectId} userId={userId} />}
            {tab === "costs" && <CostsTab key={projectId} projectId={projectId} userId={userId} />}
            {tab === "rates" && <RatesTab key={projectId} projectId={projectId} userId={userId} />}
            {tab === "analytics" && <AnalyticsTab key={projectId} projectId={projectId} />}
        </div>
    );
}

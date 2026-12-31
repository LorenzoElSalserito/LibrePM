import ProjectTabsPage from "../components/ProjectTabsPage.jsx";
import BudgetTab from "../components/finance/BudgetTab.jsx";
import FundingTab from "../components/finance/FundingTab.jsx";
import CostsTab from "../components/finance/CostsTab.jsx";
import RatesTab from "../components/finance/RatesTab.jsx";
import AnalyticsTab from "../components/finance/AnalyticsTab.jsx";

/** Project finance: budgets with their versions, funding, recorded costs, hourly rates and analytics. */
export default function FinancePage({ shell }) {
    const userId = shell?.currentUser?.id;
    const tabs = [
        { key: "budget", label: "Budget", icon: "bi-calculator", render: ({ projectId }) => <BudgetTab projectId={projectId} userId={userId} /> },
        { key: "funding", label: "Funding", icon: "bi-cash-stack", render: ({ projectId }) => <FundingTab projectId={projectId} userId={userId} /> },
        { key: "costs", label: "Costs", icon: "bi-receipt", reads: "COST_READ", render: ({ projectId }) => <CostsTab projectId={projectId} userId={userId} /> },
        { key: "rates", label: "Rates", icon: "bi-person-badge", render: ({ projectId }) => <RatesTab projectId={projectId} userId={userId} /> },
        { key: "analytics", label: "Analytics", icon: "bi-graph-up", render: ({ projectId }) => <AnalyticsTab projectId={projectId} /> },
    ];
    return <ProjectTabsPage shell={shell} title="Finance" reads="BUDGET_READ" permission="BUDGET_WRITE" tabs={tabs} />;
}

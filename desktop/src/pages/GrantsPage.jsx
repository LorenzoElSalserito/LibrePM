import ProjectTabsPage from "../components/ProjectTabsPage.jsx";
import CallsTab from "../components/grants/CallsTab.jsx";
import ObligationsTab from "../components/grants/ObligationsTab.jsx";
import ReportingTab from "../components/grants/ReportingTab.jsx";

/** Grant calls with their eligibility, submissions and project, the obligations towards funders, and reporting. */
export default function GrantsPage({ shell }) {
    const tabs = [
        { key: "calls", label: "Calls", icon: "bi-megaphone", render: (p) => <CallsTab shell={shell} {...p} /> },
        { key: "obligations", label: "Obligations", icon: "bi-clipboard-check", render: (p) => <ObligationsTab {...p} /> },
        { key: "reporting", label: "Reporting", icon: "bi-calendar-range", render: (p) => <ReportingTab {...p} /> },
    ];
    return <ProjectTabsPage shell={shell} title="Grants" reads="GRANT_READ" permission="GRANT_WRITE" tabs={tabs} />;
}

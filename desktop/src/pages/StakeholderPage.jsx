import ProjectTabsPage from "../components/ProjectTabsPage.jsx";
import StakeholderMapTab from "../components/stakeholders/StakeholderMapTab.jsx";
import SponsorsTab from "../components/stakeholders/SponsorsTab.jsx";
import DonorsTab from "../components/stakeholders/DonorsTab.jsx";
import PartnersTab from "../components/stakeholders/PartnersTab.jsx";

const TABS = [
    { key: "map", label: "Stakeholder Map", icon: "bi-diagram-3", render: (p) => <StakeholderMapTab {...p} /> },
    { key: "sponsors", label: "Sponsors", icon: "bi-building", render: (p) => <SponsorsTab {...p} /> },
    { key: "donors", label: "Donors", icon: "bi-heart", render: (p) => <DonorsTab {...p} /> },
    { key: "partners", label: "Partners", icon: "bi-people", render: (p) => <PartnersTab {...p} /> },
];

/** The people and organisations around the project: who matters and how much, sponsors, donors and partners. */
export default function StakeholderPage({ shell }) {
    return <ProjectTabsPage shell={shell} title="Stakeholders" reads="STAKEHOLDER_READ" permission="STAKEHOLDER_WRITE" tabs={TABS} />;
}

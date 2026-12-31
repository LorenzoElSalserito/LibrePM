import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { useProjectAccess } from "../hooks/useProjectPermissions.js";
import NoAccess from "./NoAccess.jsx";

/**
 * A page of the active project made of tabs. The tab named in the navigation context opens first; each tab receives
 * whether the user holds {@code permission} in the project. Without {@code reads}, the permission that opens the page
 * (a tab may name its own), a note takes the place of what the server would refuse.
 * @param tabs [{ key, label, icon, reads, render: ({ projectId, canWrite, navContext }) => element }]
 */
export default function ProjectTabsPage({ shell, title, reads, permission, tabs }) {
    const { t } = useTranslation();
    const projectId = shell?.currentProject?.id;
    const { can, known } = useProjectAccess(projectId, shell?.currentUser?.id);
    const navContext = shell?.navContext;
    const requested = navContext?.tab;
    const keys = tabs.map((x) => x.key).join(" ");
    const [tab, setTab] = useState(keys.split(" ").includes(requested) ? requested : tabs[0].key);

    // A tab asked for by the navigation (a notification, a link) opens even when the page is already shown, and
    // again when the same tab is asked for twice: each navigation brings a new context.
    useEffect(() => {
        if (keys.split(" ").includes(navContext?.tab)) setTab(navContext.tab);
    }, [navContext, keys]);

    useEffect(() => {
        shell?.setTitle?.(t(title));
        shell?.setHeaderActions?.(null);
        shell?.setRightPanel?.(null);
    }, [shell, t, title]);

    if (!projectId) {
        return (
            <div className="text-center py-5 text-muted">
                <i className="bi bi-folder2-open fs-1 d-block mb-3" aria-hidden="true"></i>
                <p>{t("Select a project")}</p>
            </div>
        );
    }

    if (!known) return <div className="p-5 text-center" role="status"><span className="spinner-border text-primary" /><span className="visually-hidden">{t("Loading page")}</span></div>;

    const noAccess = <NoAccess>{t("Your role in this project does not include this page.")}</NoAccess>;
    if (!can(reads)) return noAccess;

    const current = tabs.find((x) => x.key === tab);
    return (
        <div className="container-fluid p-4">
            <ul className="nav nav-tabs mb-4">
                {tabs.map(({ key, label, icon }) => (
                    <li className="nav-item" key={key}>
                        <button type="button" className={`nav-link ${tab === key ? "active" : ""}`} onClick={() => setTab(key)}
                            aria-current={tab === key ? "page" : undefined}>
                            <i className={`bi ${icon} me-1`} aria-hidden="true"></i>{t(label)}
                        </button>
                    </li>
                ))}
            </ul>
            <div key={`${projectId}-${tab}`} className="project-tab-body">
                {current.reads && !can(current.reads) ? noAccess : current.render({ projectId, canWrite: can(permission), navContext })}
            </div>
        </div>
    );
}

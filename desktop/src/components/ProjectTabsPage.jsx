import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";

/**
 * A page of the active project made of tabs. The tab named in the navigation context opens first; each tab receives
 * whether the user holds {@code permission} in the project.
 * @param tabs [{ key, label, icon, render: ({ projectId, canWrite, navContext }) => element }]
 */
export default function ProjectTabsPage({ shell, title, permission, tabs }) {
    const { t } = useTranslation();
    const projectId = shell?.currentProject?.id;
    const canWrite = useProjectPermissions(projectId, shell?.currentUser?.id)(permission);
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
            <div key={`${projectId}-${tab}`} className="project-tab-body">{current.render({ projectId, canWrite, navContext })}</div>
        </div>
    );
}

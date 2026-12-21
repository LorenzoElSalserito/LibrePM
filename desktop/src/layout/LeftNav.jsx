import { useEffect, useRef, useState } from "react";
import SupportTrigger from "../components/SupportTrigger.jsx";
import Logo from "../assets/brand-mark.png";
import PeerMark from "../assets/associago-mark.png";
import { toast } from "react-toastify";
import { useTranslation } from 'react-i18next';

const COLLAPSED_KEY = "librepm_rail_collapsed";

/**
 * Rail (suite contract §Shell 2.1).
 *
 * - 248 px with labels; below 1024 px it shows icons only (64 px), with the label as tooltip and accessible name;
 *   below 600 px it becomes a drawer opened from the command bar (focus kept inside, Escape closes).
 * - The active item has its own background, a 3 px accent bar and aria-current="page": never colour alone.
 * - Tab enters the list on the active item; Up/Down, Home/End move between items.
 * - Under the logo, the active context (project and user), with «Change» only when there is more than one project.
 */
/** True while the system can open AssociaGo: checked at start and each time the window regains focus. */
function usePeerInstalled() {
    const [installed, setInstalled] = useState(false);
    useEffect(() => {
        const bridge = window.librepm;
        if (typeof bridge?.suitePeerInstalled !== "function") return undefined;
        let active = true;
        const check = () => bridge.suitePeerInstalled().then((value) => { if (active) setInstalled(value === true); }).catch(() => {});
        check();
        const off = bridge.on?.("app:focus", check);
        return () => { active = false; off?.(); };
    }, []);
    return installed;
}

export default function LeftNav({ items, activeId, onSelect, onSupport, showSupport = true, layout = "wide",
    drawerOpen = false, onOpenDrawer, onCloseDrawer, context }) {
    const { t } = useTranslation();
    const [userCollapsed, setUserCollapsed] = useState(() => {
        try { return localStorage.getItem(COLLAPSED_KEY) === "true"; } catch { return false; }
    });
    const [compactExpanded, setCompactExpanded] = useState(false);
    const navRef = useRef(null);
    const collapseRef = useRef(null);
    const peerInstalled = usePeerInstalled();
    const openPeer = async () => {
        if (!(await window.librepm.openSuitePeer())) toast.info(t("Open AssociaGo from the applications menu."));
    };
    const drawer = layout === "drawer";
    // Below 600 px the rail stays as icons; the menu button opens it in full over the content.
    const overlay = drawer && drawerOpen;
    const collapsed = drawer ? !drawerOpen : layout === "compact" ? !compactExpanded : userCollapsed;
    const groupOrder = ["overview", "projects", "planning", "collaboration", "governance", "tools", "help", "other"];
    const groups = groupOrder.map(id => ({ id, items: items.filter(item => (groupOrder.includes(item.group) ? item.group : "other") === id) })).filter(group => group.items.length);
    const focusId = items.some(item => item.id === activeId) ? activeId : items[0]?.id;

    const toggle = () => {
        if (drawer) { if (drawerOpen) onCloseDrawer?.(); else onOpenDrawer?.(); return; }
        if (layout === "compact") { setCompactExpanded(value => !value); return; }
        setUserCollapsed(value => {
            try { localStorage.setItem(COLLAPSED_KEY, String(!value)); } catch { /* preference only */ }
            return !value;
        });
    };

    // Drawer: focus the current item on open, keep Tab inside, Escape closes.
    useEffect(() => {
        if (!drawer || !drawerOpen) return undefined;
        const nav = navRef.current;
        nav?.querySelector(`[data-page="${focusId}"]`)?.focus();
        const onKey = (event) => {
            if (event.key === "Escape") { event.preventDefault(); onCloseDrawer?.(); collapseRef.current?.focus(); return; }
            if (event.key !== "Tab" || !nav) return;
            const focusable = [...nav.querySelectorAll("button:not([disabled]), a[href], [tabindex]:not([tabindex='-1'])")].filter(el => el.offsetParent !== null);
            if (!focusable.length) return;
            // Move within the drawer ourselves: the tab order outside it (backdrop, page) is never reached.
            event.preventDefault();
            const at = focusable.indexOf(document.activeElement);
            const next = at === -1 ? 0 : (at + (event.shiftKey ? -1 : 1) + focusable.length) % focusable.length;
            focusable[next].focus();
        };
        document.addEventListener("keydown", onKey);
        return () => document.removeEventListener("keydown", onKey);
    }, [drawer, drawerOpen, focusId, onCloseDrawer]);

    const onListKey = (event) => {
        if (!["ArrowDown", "ArrowUp", "Home", "End"].includes(event.key)) return;
        const links = [...navRef.current.querySelectorAll(".jl-nav-link")];
        const index = links.indexOf(document.activeElement);
        if (index < 0) return;
        event.preventDefault();
        const next = event.key === "Home" ? 0 : event.key === "End" ? links.length - 1
            : (index + (event.key === "ArrowDown" ? 1 : -1) + links.length) % links.length;
        links[next].focus();
    };

    const select = (id) => {
        onSelect(id);
        if (drawer) onCloseDrawer?.();
    };

    const classes = ["jl-sidebar", collapsed ? "collapsed" : "", overlay ? "drawer open" : ""].filter(Boolean).join(" ");
    return (
        <>
            {overlay && <><div className="jl-rail-spacer" aria-hidden="true" /><div className="jl-drawer-backdrop" onClick={onCloseDrawer} aria-hidden="true" /></>}
            <nav id="main-navigation" ref={navRef} aria-label={t("Main navigation")} className={classes}>
                <div className="jl-sidebar-header">
                    <div className="jl-logo">
                        <span className="jl-logo-tile"><img src={Logo} alt="" className="jl-logo-img" /></span>
                        {!collapsed && <span className="jl-logo-text">LibrePM</span>}
                        {collapsed && <span className="visually-hidden">LibrePM</span>}
                    </div>
                    {!collapsed && context && (
                        <div className="jl-rail-context" data-testid="rail-context">
                            <span className="jl-rail-context-label">{t("Active Project")}</span>
                            <span className="jl-rail-context-name">{context.project || t("No project")}</span>
                            {context.user && <span className="jl-rail-context-user">{context.user}</span>}
                            {context.canSwitch && (
                                <button type="button" className="jl-rail-context-switch" onClick={() => { context.onSwitch(); if (drawer) onCloseDrawer?.(); }}>
                                    {t("Change")}
                                </button>
                            )}
                            {peerInstalled && (
                                <button type="button" className="jl-suite-peer" onClick={openPeer} data-testid="suite-peer">
                                    <span className="jl-suite-peer-tile"><img src={PeerMark} alt="" /></span>
                                    {t("Open AssociaGo")}
                                </button>
                            )}
                        </div>
                    )}
                </div>

                <div className="jl-nav-scroll" id="main-navigation-groups" onKeyDown={onListKey}>
                    {groups.map(group => <div className="jl-nav-group" role="group" aria-label={t(`navigation.${group.id}`)} key={group.id}>
                        {!collapsed && <div className="jl-nav-group-label" aria-hidden="true">{t(`navigation.${group.id}`)}</div>}
                        <ul className="jl-nav-list">
                            {group.items.map(item => <li key={item.id} className="jl-nav-item">
                                <button className={`jl-nav-link position-relative ${activeId === item.id ? "active" : ""}`}
                                    aria-current={activeId === item.id ? "page" : undefined} data-page={item.id}
                                    tabIndex={item.id === focusId ? 0 : -1}
                                    aria-label={item.badge ? t("{{label}}, {{count}} to review", { label: item.label, count: item.badge }) : item.label}
                                    onClick={() => select(item.id)} title={collapsed ? item.label : undefined}>
                                    <i className={`bi ${item.icon || "bi-circle"} jl-nav-icon`} aria-hidden="true" />
                                    {!collapsed && <span className="jl-nav-label">{item.label}</span>}
                                    {item.badge > 0 && (
                                        <span className={`badge rounded-pill text-bg-primary ${collapsed ? "position-absolute top-0 end-0" : "ms-auto"}`}
                                              aria-hidden="true" data-testid={`nav-badge-${item.id}`}>{item.badge}</span>
                                    )}
                                </button>
                            </li>)}
                        </ul>
                    </div>)}
                </div>

                <div className="jl-sidebar-footer">
                    {showSupport && <SupportTrigger onClick={onSupport} compact={collapsed} />}
                    <div className="jl-footer-row">
                    <button
                            ref={collapseRef}
                            className="jl-collapse-btn"
                            onClick={toggle}
                            title={collapsed ? t("Expand menu") : t("Collapse menu")}
                            aria-label={collapsed ? t("Expand menu") : t("Collapse menu")}
                            aria-expanded={!collapsed}
                            aria-controls="main-navigation-groups"
                        >
                            <i className={`bi ${collapsed ? "bi-chevron-right" : "bi-chevron-left"}`} aria-hidden="true"></i>
                        </button>
                        {!collapsed && <span className="jl-app-version">LibrePM v{__APP_VERSION__}</span>}
                    </div>
                </div>
            </nav>
        </>
    );
}

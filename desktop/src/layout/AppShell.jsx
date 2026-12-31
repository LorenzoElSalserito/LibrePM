import { useEffect, useLayoutEffect, useMemo, useRef, useState, useCallback, Suspense } from "react";
import { useDueReminders } from "../hooks/useDueReminders.js";
import { useRunningTimer } from "../hooks/useRunningTimer.js";
import RunningTimer from "../components/time/RunningTimer.jsx";
import TimerStopDialog from "../components/time/TimerStopDialog.jsx";
import { librepm } from "@api/librepm.js";
import { toast } from "react-toastify";
import { useTranslation } from 'react-i18next';
import { useModal } from "../hooks/useModal.js";

// Layout components
import LeftNav from "./LeftNav.jsx";
import TopHeader from "./TopHeader.jsx";
import PageActions from "./PageActions.jsx";
import ProfileMenu from "./ProfileMenu.jsx";
import CommandPalette from "../components/CommandPalette.jsx";
import NoAccess from "../components/NoAccess.jsx";
import NotificationBell from "../components/NotificationBell.jsx";
import WorkspaceStatus from "../components/WorkspaceStatus.jsx";
import PortalModal from "../components/PortalModal.jsx";
import PrivacyGate from "../components/PrivacyGate.jsx";
import SupportPrompt from "../components/SupportPrompt.jsx";
import SupportTrigger from "../components/SupportTrigger.jsx";
import { DONATION_URL } from "../utils/support.js";

// Pages
import PageErrorBoundary from "../components/PageErrorBoundary.jsx";
import {
    MessagesPage,
    MenuPage,
    CalendarPage,
    PlannerPage,
    KanbanPage,
    NotesPage,
    SettingsPage,
    Dashboard,
    AnalyticsPage,
    TeamPage,
    ResourcePage,
    ConnectionsPage,
    GanttPage,
    ChartPage,
    TemplatesPage,
    IntegrationsPage,
    GuidesPage,
    NotificationsPage,
    InboxPage,
    TimeTrackingPage,
    ConflictReviewPage,
    DataReviewPage,
    FinancePage,
    GrantsPage,
    StakeholderPage,
    ChangeControlPage,
    PortfolioPage,
} from "./pages.js";

function AboutLibrePMModal({ onClose, t }) {
    return (
        <PortalModal labelledBy="about-dialog-title" className="modal-dialog-centered modal-md" onClick={onClose}>
            <div className="modal-header border-0 pb-0">
                <div>
                    <h5 id="about-dialog-title" className="modal-title d-flex align-items-center gap-2 mb-1">
                        <span className="d-inline-flex align-items-center justify-content-center rounded-2 bg-primary-subtle text-primary" style={{ width: "2.25rem", height: "2.25rem" }}>
                            <i className="bi bi-info-circle"></i>
                        </span>
                        LibrePM
                    </h5>
                    <div className="text-muted small">{t("Planner & Task Manager")}</div>
                </div>
                <button type="button" className="btn-close" aria-label={t("Close")} onClick={onClose}></button>
            </div>
            <div className="modal-body pt-3">
                <div className="border rounded-2 p-3 mb-3">
                    <div className="d-flex justify-content-between gap-3 mb-2">
                        <span className="text-muted">{t("Version")}</span>
                        <span className="fw-semibold">LibrePM v{__APP_VERSION__}</span>
                    </div>
                    <div className="d-flex justify-content-between gap-3 mb-2">
                        <span className="text-muted">{t("Website")}</span>
                        <a href="https://www.lorenzodm.it" target="_blank" rel="noopener noreferrer">
                            https://www.lorenzodm.it
                        </a>
                    </div>
                    <div className="d-flex justify-content-between gap-3 mb-2">
                        <span className="text-muted">{t("Copyright")}</span>
                        <span className="text-end">© Lorenzo DM 2026 - All Rights Reserved</span>
                    </div>
                    <div className="d-flex justify-content-between gap-3">
                        <span className="text-muted">{t("License")}</span>
                        <span className="text-end">Distributed under the LICENSE AGPLv3</span>
                    </div>
                </div>
                <a
                    className="btn btn-primary w-100"
                    href={DONATION_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                >
                    <i className="bi bi-heart me-2"></i>
                    {t("Donations")}
                </a>
            </div>
        </PortalModal>
    );
}

/** The project to start from: one the person's role reads, if there is one. */
const firstToOpen = (projects) => projects.find((project) => project.readable !== false) ?? projects[0] ?? null;

/** In place of a page made of the current project's content, for a role that does not read the project. */
function ClosedPage({ shell, title }) {
    const { t } = useTranslation();
    useEffect(() => {
        shell.setTitle(title);
        shell.setHeaderActions(null);
        shell.setRightPanel(null);
    }, [shell, title]);
    return <NoAccess>{t("Your role in this project does not include this page.")}</NoAccess>;
}

function NoProjectsNotice({ t, onClose, onOpenProjects }) {
    return <PortalModal labelledBy="no-projects-title" onClick={onClose} className="modal-dialog-centered">
        <section>
            <div className="modal-header"><h2 id="no-projects-title" className="modal-title h5">{t("no_projects_title")}</h2></div>
            <div className="modal-body">
                <p>{t("no_projects_message")}</p>
            </div>
            <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={onClose}>{t("Close")}</button>
                <button type="button" className="btn btn-primary" onClick={onOpenProjects}>
                    <i className="bi bi-folder2-open me-2" aria-hidden="true" />{t("Go to Projects")}
                </button>
            </div>
        </section>
    </PortalModal>;
}

// Context
import { WorkflowProvider } from "../context/WorkflowContext.jsx";
import { labelled } from "../utils/format.js";

const NARROW_PANEL = "(max-width: 1023.98px)";

/** Rail layout by window width (suite §Shell 2.1): drawer below 600 px, icons below 1024 px. */
function useRailLayout() {
    const read = () => (window.matchMedia("(max-width: 599.98px)").matches ? "drawer"
        : window.matchMedia("(max-width: 1023.98px)").matches ? "compact" : "wide");
    const [layout, setLayout] = useState(read);
    useEffect(() => {
        const queries = ["(max-width: 599.98px)", "(max-width: 1023.98px)"].map((q) => window.matchMedia(q));
        const update = () => setLayout(read());
        queries.forEach((q) => q.addEventListener("change", update));
        return () => queries.forEach((q) => q.removeEventListener("change", update));
    }, []);
    return layout;
}

// Assets

/**
 * AppShell - Main Layout Component for LibrePM.
 *
 * Provides the structural skeleton for the authenticated application:
 * - Sidebar Navigation (LeftNav)
 * - Top Header with dynamic title and actions
 * - Collapsible Right Panel for context details
 * - Main Content Area for pages
 * - Global features like Command Palette and Notifications
 *
 * It also manages global state like the current project, theme, and user session.
 *
 * @component
 * @param {Object} props
 * @param {Object} props.initialUser - The currently logged-in user.
 * @param {Function} props.onLogout - Callback function to handle logout.
 *
 * @author Lorenzo DM
 * @since 0.2.0
 * @updated 0.10.0 - Added Integrations Page
 */
export default function AppShell({ initialUser, onLogout }) {
    const { t, i18n } = useTranslation();
    const modal = useModal();

    // ========================================
    // State - Backend Data
    // ========================================

    const [currentUser] = useState(initialUser);
    const [currentProject, setCurrentProject] = useState(null);
    const [projects, setProjects] = useState([]);
    const [loading, setLoading] = useState(true);
    const [supportOpen, setSupportOpen] = useState(false);
    const [showNoProjectsNotice, setShowNoProjectsNotice] = useState(false);
    const [error, setError] = useState(null);
    const [workspaceModules, setWorkspaceModules] = useState({});
    // Cases an update could not settle alone: shown on the navigation until they are reviewed.
    const [dataReviewOpen, setDataReviewOpen] = useState(0);

    // ========================================
    // State - Pages and Navigation
    // ========================================

    // `project`: "reads" for a page made of the current project's content, closed to a role that does not read the
    // project; "asks" for one that asks the role about its own area. The others work without a current project.
    const PAGES = useMemo(() => [
        { id: "dashboard", group: "overview", label: t("Dashboard"), icon: "bi-speedometer2", component: Dashboard },
        { id: "inbox", group: "overview", label: t("Inbox"), icon: "bi-inbox", component: InboxPage },
        { id: "menu", group: "projects", label: t("Projects"), icon: "bi-folder2-open", component: MenuPage },
        { id: "charter", group: "projects", label: t("Charter"), icon: "bi-file-earmark-text", component: ChartPage, project: "reads" },
        { id: "templates", group: "projects", label: t("Gallery"), icon: "bi-grid-3x3-gap", component: TemplatesPage },
        { id: "planner", group: "planning", label: t("Planner"), icon: "bi-card-checklist", component: PlannerPage, project: "reads" },
        { id: "gantt", group: "planning", label: t("Gantt"), icon: "bi-bar-chart-steps", component: GanttPage, project: "reads", module: "planning" },
        { id: "kanban", group: "planning", label: t("Kanban"), icon: "bi-kanban", component: KanbanPage, project: "reads" },
        { id: "calendar", group: "planning", label: t("Calendar"), icon: "bi-calendar3", component: CalendarPage, project: "asks" },
        { id: "resources", group: "planning", label: t("Resources"), icon: "bi-person-workspace", component: ResourcePage, module: "planning" },
        { id: "time-tracking", group: "planning", label: t("Time Tracking"), icon: "bi-clock", component: TimeTrackingPage, project: "reads" },
        { id: "messages", group: "collaboration", label: t("Messages"), icon: "bi-chat-dots", component: MessagesPage, project: "asks" },
        { id: "notes", group: "collaboration", label: t("Notes"), icon: "bi-journal-text", component: NotesPage, project: "asks" },
        { id: "team", group: "collaboration", label: t("Team"), icon: "bi-people", component: TeamPage },
        { id: "connections", group: "collaboration", label: t("Contacts"), icon: "bi-person-lines-fill", component: ConnectionsPage },
        { id: "finance", group: "governance", label: t("Finance"), icon: "bi-calculator", component: FinancePage, project: "asks", module: "finance" },
        { id: "grants", group: "governance", label: t("Grants"), icon: "bi-megaphone", component: GrantsPage, project: "asks", module: "grants" },
        { id: "stakeholders", group: "governance", label: t("Stakeholders"), icon: "bi-diagram-3", component: StakeholderPage, project: "asks" },
        { id: "change-control", group: "governance", label: t("Change Control"), icon: "bi-signpost-split", component: ChangeControlPage, project: "reads" },
        { id: "portfolio", group: "governance", label: t("Portfolio"), icon: "bi-collection", component: PortfolioPage, module: "portfolio" },
        { id: "analytics", group: "governance", label: t("Analytics"), icon: "bi-graph-up", component: AnalyticsPage },
        { id: "integrations", group: "tools", label: t("Integrations"), icon: "bi-plug", component: IntegrationsPage },
        { id: "data-review", group: "tools", label: t("Complete the data"), icon: "bi-clipboard-check", component: DataReviewPage, badge: dataReviewOpen,
          // Listed only while an update has left cases to review, or while it is open.
          hidden: dataReviewOpen === 0 },
        { id: "sync-conflicts", group: "tools", label: t("Sync Conflicts"), icon: "bi-arrow-left-right", component: ConflictReviewPage },
        { id: "settings", group: "tools", label: t("Settings"), icon: "bi-gear", component: SettingsPage },
        { id: "guides", group: "help", label: t("Guides"), icon: "bi-book", component: GuidesPage },
        // Opened from the bell and the command palette, not listed in the navigation.
        { id: "notifications", group: "overview", label: t("Notifications"), icon: "bi-bell", component: NotificationsPage, outsideNav: true },
    ], [t, dataReviewOpen]);

    const [activeId, setActiveId] = useState(() => {
        try { return localStorage.getItem('librepm_lastPage') || 'dashboard'; } catch { return 'dashboard'; }
    });
    const [navContext, setNavContext] = useState(null);
    const [navAction, setNavAction] = useState(null);

    // A page of a module the user switched off leaves the navigation and the command palette; opening it shows the
    // first page instead.
    const filteredPages = useMemo(() => {
        if (loading) return []; // Return empty array while loading
        return PAGES.filter((p) => (!p.hidden || p.id === activeId) && (!p.module || workspaceModules[p.module] !== false));
    }, [PAGES, loading, activeId, workspaceModules]);

    const activePage = useMemo(() => filteredPages.find((p) => p.id === activeId) ?? filteredPages[0], [filteredPages, activeId]);

    // ========================================
    // State - UI Components
    // ========================================

    const [title, setTitle] = useState(activePage?.label || "Loading...");
    const [headerActions, setHeaderActions] = useState(null);
    const [rightPanel, setRightPanel] = useState(null);
    // Below 1024 px, where the rail becomes icons, the right panel floats over the page: it starts closed there, closes
    // when the window narrows to that width and opens again when it widens, unless the person closed it.
    const [rightPanelOpen, setRightPanelOpen] = useState(() => !window.matchMedia(NARROW_PANEL).matches);
    const rightPanelOpenNow = useRef(rightPanelOpen);
    rightPanelOpenNow.current = rightPanelOpen;
    const closedByWidth = useRef(window.matchMedia(NARROW_PANEL).matches);
    /** The person opens or closes the panel: from now on the window width leaves it as they chose. */
    const setRightPanelByPerson = useCallback((open) => {
        closedByWidth.current = false;
        setRightPanelOpen(open);
    }, []);
    useEffect(() => {
        const query = window.matchMedia(NARROW_PANEL);
        const onChange = (event) => {
            if (event.matches) {
                closedByWidth.current = rightPanelOpenNow.current;
                setRightPanelOpen(false);
            } else if (closedByWidth.current) {
                closedByWidth.current = false;
                setRightPanelOpen(true);
            }
        };
        query.addEventListener("change", onChange);
        return () => query.removeEventListener("change", onChange);
    }, []);

    // ========================================
    // State - Theme
    // ========================================

    const [currentTheme, setCurrentTheme] = useState("dark");
    const railLayout = useRailLayout();
    const [drawerOpen, setDrawerOpen] = useState(false);
    const [scrolled, setScrolled] = useState(false);
    const closeDrawer = useCallback(() => setDrawerOpen(false), []);
    useEffect(() => { if (railLayout !== "drawer") setDrawerOpen(false); }, [railLayout]);
    const toggleTheme = useCallback(() => {
        const next = currentTheme === "dark" ? "light" : "dark";
        setCurrentTheme(next);
        librepm.settingsUpdate({ theme: next }).catch(() => toast.error(t("Error saving settings")));
    }, [currentTheme, t]);

    // ========================================
    // State - Profile Menu
    // ========================================

    const [profileItems, setProfileItems] = useState([]);

    // Update profile items when language changes
    useEffect(() => {
        setProfileItems([
            {
                id: "settings",
                label: t("Settings"),
                icon: "bi-gear",
                onClick: () => setActiveId("settings"),
            },
            {
                id: "about",
                label: t("Info LibrePM"),
                icon: "bi-info-circle",
                onClick: () => {
                    modal.showModal(AboutLibrePMModal, {
                        t,
                        onClose: modal.hideModal,
                    });
                },
            },
            { type: "sep" },
            {
                id: "openData",
                label: t("Open Data Folder"),
                icon: "bi-folder2-open",
                onClick: async () => {
                    const path = await librepm.getLocalDataPath();
                    if (path) {
                        toast.info(labelled(t("Data folder"), path));
                    } else {
                        toast.warning(t("Data path not available"));
                    }
                },
            },
            {
                id: "export",
                label: t("Export data (JSON)"),
                icon: "bi-box-arrow-up",
                onClick: async () => {
                    // Same workspace JSON export as Integrations; works on SQLite and MariaDB.
                    const pending = toast.loading(t("Export in progress..."));
                    try {
                        const result = await librepm.transferExportJson();
                        toast.dismiss(pending);
                        if (result?.canceled) return;
                        const s = result?.summary;
                        toast.success(`${t("JSON export completed.")}${s ? ` ${t("{{projects}} projects, {{tasks}} tasks.", { projects: s.projects ?? 0, tasks: s.tasks ?? 0 })}` : ""}${result?.filePath ? ` ${t("Saved to {{path}}", { path: result.filePath })}` : ""}`);
                    } catch (e) {
                        toast.dismiss(pending);
                        console.error('Export error:', e);
                        toast.error(labelled(t("Export error"), e.message));
                    }
                },
            },
            { type: "sep" },
            {
                id: "switchProfile",
                label: t("Change Profile"),
                icon: "bi-person-badge",
                onClick: async () => {
                    if (onLogout) {
                        const confirmed = await modal.confirm({
                            title: t("Change Profile"),
                            message: t("Change profile? You will return to the selection screen."),
                            confirmLabel: t("Change Profile"),
                        });
                        if (confirmed) {
                            onLogout();
                        }
                    }
                },
            },
            {
                id: "logout",
                label: t("Exit"),
                icon: "bi-box-arrow-right",
                danger: true,
                onClick: async () => {
                    if (onLogout) {
                        const confirmed = await modal.confirm({
                            title: t("Exit"),
                            message: t("Exit? Autologin will be disabled."),
                            confirmLabel: t("Exit"),
                        });
                        if (confirmed) {
                            onLogout();
                        }
                    }
                },
            },
        ]);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [t, onLogout]);

    // ========================================
    // Effect - Lock session shortcut (Ctrl+L)
    // ========================================

    useEffect(() => {
        const handleKeyDown = (e) => {
            // Ctrl+L — Lock session
            if ((e.ctrlKey || e.metaKey) && e.key === "l") {
                e.preventDefault();
                if (onLogout) onLogout();
            }
            // Ctrl+N — New task (navigate to planner)
            if ((e.ctrlKey || e.metaKey) && !e.shiftKey && e.key === "n") {
                e.preventDefault();
                setActiveId("planner");
                setNavAction("newTask");
            }
            // Ctrl+Shift+N — New note
            if ((e.ctrlKey || e.metaKey) && e.shiftKey && e.key === "N") {
                e.preventDefault();
                setActiveId("notes");
                setNavAction("newNote");
            }
            // Esc — Close modals/panels
            if (e.key === "Escape") {
                if (rightPanelOpen) {
                    setRightPanelByPerson(false);
                }
            }
        };
        window.addEventListener("keydown", handleKeyDown);
        return () => window.removeEventListener("keydown", handleKeyDown);
    }, [onLogout, rightPanelOpen, setRightPanelByPerson]);

    // ========================================
    // Effect - Load theme and language from settings
    // ========================================

    useEffect(() => {
        async function loadPreferences() {
            try {
                const settings = await librepm.settingsGet();
                if (settings?.theme) {
                    setCurrentTheme(settings.theme);
                }
                // Until a language is chosen on this computer, the one saved for the person counts.
                if (settings?.language && !librepm.hasLocalLanguage()) await i18n.changeLanguage(settings.language);
            } catch (e) {
                console.warn("[AppShell] Could not load the theme, using the default:", e.message);
                setCurrentTheme("dark");
            }
        }

        if (currentUser) {
            loadPreferences();
        }
    }, [currentUser, i18n]);

    useDueReminders(currentUser?.id);
    const timer = useRunningTimer(currentUser?.id);

    useEffect(() => {
        if (!currentUser) return;
        librepm.dataReviewCount().then((r) => setDataReviewOpen(r?.open || 0)).catch(() => setDataReviewOpen(0));
    }, [currentUser]);

    // ========================================
    // Effect - Apply theme to DOM
    // ========================================

    useEffect(() => {
        document.documentElement.setAttribute('data-theme', currentTheme);
        // Read by the Markdown editor and its previews, in pages and in dialogs.
        document.documentElement.setAttribute('data-color-mode', currentTheme === 'dark' ? 'dark' : 'light');
        document.body.setAttribute('data-theme', currentTheme);

        if (currentTheme === 'dark') {
            document.documentElement.setAttribute('data-bs-theme', 'dark');
        } else {
            document.documentElement.removeAttribute('data-bs-theme');
        }
    }, [currentTheme]);

    // ========================================
    // Initialization - Load projects
    // ========================================

    useEffect(() => {
        async function loadData() {
            try {
                setLoading(true);
                setError(null);

                const projectsList = await librepm.projectsList({ unreadable: true });
                setProjects(projectsList);
                setShowNoProjectsNotice(projectsList.length === 0);

                if (projectsList.length > 0) {
                    const first = firstToOpen(projectsList);
                    setCurrentProject(first);
                    librepm.setCurrentProject(first.id);
                }

                // The user's modules; if they cannot be read every page stays, as for a user who never chose.
                try {
                    setWorkspaceModules(await librepm.userModulesGet(currentUser.id));
                } catch (wpErr) {
                    console.warn('[AppShell] Could not load the modules, all enabled:', wpErr.message);
                    setWorkspaceModules({});
                }

                setLoading(false);
            } catch (e) {
                console.error('[AppShell] Could not load the data:', e);
                setError(e.message);
                setLoading(false);
            }
        }

        if (currentUser) {
            loadData();
        }
    }, [currentUser]);

    // ========================================
    // Shell API exposed to pages (stable refs)
    // ========================================

    // Keep stable refs for functions to avoid shell object recreation
    const setTitleRef = useRef(setTitle);
    const setHeaderActionsRef = useRef(setHeaderActions);
    const setRightPanelRef = useRef(setRightPanel);
    const setRightPanelOpenRef = useRef(setRightPanelOpen);
    const setProfileItemsRef = useRef(setProfileItems);

    // Update refs on each render (cheap, no re-render triggered)
    setTitleRef.current = setTitle;
    setHeaderActionsRef.current = setHeaderActions;
    setRightPanelRef.current = setRightPanel;
    setRightPanelOpenRef.current = setRightPanelOpen;
    setProfileItemsRef.current = setProfileItems;

    const navigateFn = useCallback((pageId, context = null, action = null) => {
        setActiveId(pageId);
        setNavContext(context);
        setNavAction(action);
    }, []);

    const clearNavActionFn = useCallback(() => setNavAction(null), []);

    const setCurrentProjectFn = useCallback((project) => {
        setCurrentProject(project);
        librepm.setCurrentProject(project?.id);
    }, []);

    const refreshProjectsFn = useCallback(async () => {
        const projectsList = await librepm.projectsList({ unreadable: true });
        setProjects(projectsList);
        return projectsList;
    }, []);

    const createProjectFn = useCallback(async (name, description, options) => {
        const newProject = await librepm.projectsCreate(name, description, options);
        const projectsList = await librepm.projectsList({ unreadable: true });
        setProjects(projectsList);
        setCurrentProject(newProject);
        librepm.setCurrentProject(newProject.id);
        return newProject;
    }, []);

    const deleteProjectFn = useCallback(async (projectId) => {
        await librepm.projectsDelete(projectId);
        const remaining = await librepm.projectsList({ unreadable: true });
        setProjects(remaining);
        setCurrentProject(prev => {
            if (prev?.id === projectId) {
                const newCurrent = firstToOpen(remaining);
                librepm.setCurrentProject(newCurrent?.id);
                return newCurrent;
            }
            return prev;
        });
    }, []);

    // What a page that reads the project offers; the others name every project the person belongs to.
    const readableProjects = useMemo(() => projects.filter((project) => project.readable !== false), [projects]);
    const shell = useMemo(() => ({
        // UI Controls (stable via ref wrappers)
        setTitle: (...args) => setTitleRef.current(...args),
        setHeaderActions: (...args) => setHeaderActionsRef.current(...args),
        setRightPanel: (...args) => setRightPanelRef.current(...args),
        setRightPanelOpen: (...args) => setRightPanelOpenRef.current(...args),
        setProfileMenuItems: (...args) => setProfileItemsRef.current(...args),
        navigate: navigateFn,
        clearNavAction: clearNavActionFn,

        // Reactive data (these change, triggering shell recreation only when needed)
        navContext,
        navAction,
        currentTheme,
        setTheme: setCurrentTheme,
        currentUser,
        currentProject,
        projects,
        readableProjects,

        // Workspace profile
        workspaceModules,
        setWorkspaceModules,
        setDataReviewOpen,

        // Stable action callbacks
        setCurrentProject: setCurrentProjectFn,
        refreshProjects: refreshProjectsFn,
        createProject: createProjectFn,
        deleteProject: deleteProjectFn,
        logout: onLogout,

        // The person's running timer (one at a time, stopped through its dialog)
        timer,
    }), [timer, currentUser, currentProject, projects, readableProjects, currentTheme, onLogout, navContext, navAction, workspaceModules,
         navigateFn, clearNavActionFn, setCurrentProjectFn, refreshProjectsFn, createProjectFn, deleteProjectFn]);

    // With a role that does not read the current project, only the pages that ask about their own area get it.
    const closed = currentProject?.readable === false;
    const readingShell = useMemo(() => (closed ? { ...shell, currentProject: null } : shell), [shell, closed]);

    // Suite deep links: the main process keeps the validated link until this signed-in shell takes it, so the
    // sign-in always comes first. Opening only navigates; access is checked by the API as for any other page.
    const openDeepLink = useCallback(async (link) => {
        if (link.type === "project") {
            const project = projects.find((item) => item.id === link.id && item.readable !== false);
            if (!project) { toast.warning(t("This link points to something you cannot open here.")); return; }
            setCurrentProjectFn(project);
            navigateFn("dashboard");
            return;
        }
        if (link.type === "task") {
            const located = await librepm.taskProject(link.id).catch(() => null);
            const project = located && projects.find((item) => item.id === located.projectId);
            if (!project) { toast.warning(t("This link points to something you cannot open here.")); return; }
            setCurrentProjectFn(project);
            navigateFn("planner", { taskId: link.id });
            return;
        }
        if (link.type === "home") return;
        toast.info(t("LibrePM cannot open this kind of link yet."));
    }, [projects, setCurrentProjectFn, navigateFn, t]);

    const openDeepLinkRef = useRef(openDeepLink);
    openDeepLinkRef.current = openDeepLink;
    useEffect(() => {
        if (loading || typeof window.librepm?.takeDeepLink !== "function") return undefined;
        let active = true;
        const take = async () => {
            const link = await window.librepm.takeDeepLink();
            if (active && link) await openDeepLinkRef.current(link);
        };
        take();
        const off = window.librepm.on?.("app:deep-link", take);
        return () => { active = false; off?.(); };
    }, [loading]);

    // ========================================
    // Effect - Reset slots on page change ONLY
    // ========================================

    useLayoutEffect(() => {
        if (activePage) {
            setTitle(activePage.label);
        }
        setRightPanel(null);
        try { localStorage.setItem('librepm_lastPage', activeId); } catch { /* ignore */ }
    }, [activeId, activePage]);

    // ========================================
    // Render - Loading State
    // ========================================

    if (loading || !activePage) {
        return (
            <div className={`jl-root ${currentTheme === 'dark' ? 'dark-theme' : ''}`}>
                <div className="jl-loading d-flex flex-column align-items-center justify-content-center vh-100">
                    <div className="spinner-border text-primary mb-3" role="status">
                        <span className="visually-hidden">{t("Loading...")}</span>
                    </div>
                    <h5 className="text-muted">{t("Loading projects...")}</h5>
                    <p className="small text-muted">
                        {currentUser?.displayName || currentUser?.username || t("User")}
                    </p>
                </div>
            </div>
        );
    }

    // ========================================
    // Render - Error State
    // ========================================

    if (error) {
        return (
            <div className={`jl-root ${currentTheme === 'dark' ? 'dark-theme' : ''}`}>
                <div className="jl-error d-flex flex-column align-items-center justify-content-center vh-100">
                    <div className="alert alert-danger text-center" style={{ maxWidth: "31.25rem" }}>
                        <h5 className="alert-heading">
                            <i className="bi bi-exclamation-triangle me-2"></i>
                            {t("Loading Error")}
                        </h5>
                        <p className="mb-2">{error}</p>
                        <hr />
                        <p className="small mb-3">
                            {t("An error occurred while loading data.")}
                        </p>
                        <div className="d-flex gap-2 justify-content-center">
                            <button
                                className="btn btn-primary"
                                onClick={() => window.location.reload()}
                            >
                                <i className="bi bi-arrow-clockwise me-2"></i>
                                {t("Retry")}
                            </button>
                            {onLogout && (
                                <button
                                    className="btn btn-outline-secondary"
                                    onClick={onLogout}
                                >
                                    <i className="bi bi-person-badge me-2"></i>
                                    {t("Change Profile")}
                                </button>
                            )}
                        </div>
                    </div>
                </div>
            </div>
        );
    }

    // ========================================
    // Render - Main App
    // ========================================

    const PageComponent = activePage.component;
    const pageShell = activePage.project === "asks" ? shell : readingShell;

    const panelToggleBtn = (
        <button
            className="btn jl-cmd-btn"
            type="button"
            title={rightPanelOpen ? t("Hide right panel") : t("Show right panel")}
            aria-label={rightPanelOpen ? t("Hide right panel") : t("Show right panel")}
            aria-expanded={rightPanelOpen}
            aria-controls="context-panel"
            onClick={() => setRightPanelByPerson(!rightPanelOpen)}
        >
            <i className={`bi ${rightPanelOpen ? "bi-layout-sidebar-inset-reverse" : "bi-layout-sidebar-reverse"}`} aria-hidden="true" />
        </button>
    );

    return (
        <WorkflowProvider>
        <div className={`jl-root ${currentTheme === 'dark' ? 'dark-theme' : ''}`}>
            <div className="jl-appframe">
                <div className="jl-shell">
                    <a className="jl-skip-link" href="#main-content">{t("navigation.skip")}</a>
                    {/* Command Palette */}
                    <CommandPalette shell={readingShell} pages={filteredPages} />
                    {timer.stopping && timer.session && (
                        <TimerStopDialog session={timer.session} onFinish={timer.finish} onCancel={timer.cancelStop} />
                    )}

                    {/* Sidebar Navigation */}
                    <LeftNav
                        layout={railLayout}
                        drawerOpen={drawerOpen}
                        onOpenDrawer={() => setDrawerOpen(true)}
                        onCloseDrawer={closeDrawer}
                        context={{
                            project: currentProject?.name,
                            user: currentUser?.displayName || currentUser?.username,
                            canSwitch: projects.length > 1,
                            onSwitch: () => navigateFn("menu"),
                        }}
                        onSupport={() => setSupportOpen(true)}
                        showSupport={!rightPanelOpen}
                        items={filteredPages.filter((p) => !p.outsideNav)}
                        activeId={activeId}
                        onSelect={(id) => {
                            setActiveId(id);
                            setNavContext(null); // Reset context on manual nav
                            setNavAction(null); // Reset action on manual nav
                        }}
                    />

                    {/* Main Content Area */}
                    <main className="jl-main">
                        {/* Top Header */}
                        <TopHeader
                            title={title}
                            crumbs={[currentProject?.name, t(`navigation.${activePage.group}`)].filter(Boolean)}
                            reference={currentProject?.reference}
                            scrolled={scrolled}
                            globalActions={
                                <>
                                    <button type="button" className="btn jl-cmd-btn jl-search-btn" onClick={() => window.dispatchEvent(new Event("librepm:command-palette"))}
                                        aria-keyshortcuts="Control+K Meta+K" title={t("Find a function")}>
                                        <i className="bi bi-search" aria-hidden="true" />
                                        <span className="jl-search-label">{t("Find a function")}</span>
                                        <kbd className="jl-search-kbd" aria-hidden="true">Ctrl / ⌘ K</kbd>
                                    </button>
                                    <button type="button" className="btn jl-cmd-btn" onClick={toggleTheme}
                                        aria-label={currentTheme === "dark" ? t("Light theme") : t("Dark theme")}
                                        title={currentTheme === "dark" ? t("Light theme") : t("Dark theme")}>
                                        <i className={`bi ${currentTheme === "dark" ? "bi-sun" : "bi-moon"}`} aria-hidden="true" />
                                    </button>
                                    <RunningTimer session={timer.session} onStop={timer.requestStop} />
                                    <NotificationBell shell={shell} />
                                    {panelToggleBtn}
                                    <ProfileMenu
                                        initials={(currentUser?.displayName || currentUser?.username || "").substring(0, 2).toUpperCase()}
                                        title={currentUser?.displayName || t("User")}
                                        subtitle={`@${currentUser?.username || "librepm"}`}
                                        items={profileItems}
                                    />
                                </>
                            }
                        />

                        {/* Content Section */}
                        <section className="jl-content">
                            {/* Page Content */}
                            <div className="jl-page" id="main-content" tabIndex={-1}
                                onScroll={(event) => { const next = event.currentTarget.scrollTop > 0; if (next !== scrolled) setScrolled(next); }}>
                                {headerActions && <div className="jl-page-toolbar"><PageActions>{headerActions}</PageActions></div>}
                                <PageErrorBoundary key={activePage.id}>
                                    <Suspense fallback={<div className="p-5 text-center" role="status"><span className="spinner-border text-primary" /><span className="visually-hidden">{t("Loading page")}</span></div>}>
                                        {closed && activePage.project === "reads" ? <ClosedPage shell={shell} title={activePage.label} />
                                            : ["team", "connections", "stakeholders"].includes(activePage.id) ? <PrivacyGate key={currentUser.id} userId={currentUser.id}><PageComponent shell={pageShell} /></PrivacyGate> : <PageComponent shell={pageShell} />}
                                    </Suspense>
                                </PageErrorBoundary>
                            </div>

                            {/* Right Panel */}
                            <aside id="context-panel" className={"jl-rightpanel " + (rightPanelOpen ? "" : "closed")}
                                aria-hidden={!rightPanelOpen} inert={rightPanelOpen ? undefined : ""}>
                                <div className="support-panel-header" data-testid="support-panel-header">
                                    <SupportTrigger panel onClick={() => setSupportOpen(true)} />
                                </div>
                                <div className="jl-rightpanel-body" data-testid="right-panel-content">
                                {rightPanel}
                                </div>
                                <div className="jl-rightpanel-status">
                                    <WorkspaceStatus />
                                </div>
                            </aside>
                        </section>
                    </main>
                </div>
            </div>
        </div>
            {showNoProjectsNotice && projects.length === 0 && activePage.id === "dashboard" && <NoProjectsNotice t={t}
                onClose={() => setShowNoProjectsNotice(false)}
                onOpenProjects={() => { setShowNoProjectsNotice(false); navigateFn("menu"); }} />}
            <SupportPrompt userId={currentUser.id} manualOpen={supportOpen} onOpenChange={setSupportOpen} theme={currentTheme} />
        </WorkflowProvider>
    );
}

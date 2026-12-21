import { lazy } from "react";

// Each page is its own chunk, so the first paint carries none of them. preloadPages() fetches them right after that
// paint, while the sign-in runs: opening a page then does not wait for its code (the markdown editor alone is 1 MB).
const loaders = [];
function page(load) {
    loaders.push(load);
    return lazy(load);
}

/** Starts loading every page in the background; a failure is left to the page itself, which retries when opened. */
export function preloadPages() {
    for (const load of loaders) load().catch(() => {});
}

export const MessagesPage = page(() => import("../pages/MessagesPage.jsx"));
export const MenuPage = page(() => import("../pages/MenuPage.jsx"));
export const CalendarPage = page(() => import("../pages/CalendarPage.jsx"));
export const PlannerPage = page(() => import("../pages/PlannerPage.jsx"));
export const KanbanPage = page(() => import("../pages/KanbanPage.jsx"));
export const NotesPage = page(() => import("../pages/NotesPage.jsx"));
export const SettingsPage = page(() => import("../pages/SettingsPage.jsx"));
export const Dashboard = page(() => import("../pages/Dashboard.jsx"));
export const AnalyticsPage = page(() => import("../pages/AnalyticsPage.jsx"));
export const TeamPage = page(() => import("../pages/TeamPage.jsx"));
export const ResourcePage = page(() => import("../pages/ResourcePage.jsx"));
export const ConnectionsPage = page(() => import("../pages/ConnectionsPage.jsx"));
export const GanttPage = page(() => import("../pages/GanttPage.jsx"));
export const ChartPage = page(() => import("../pages/ChartPage.jsx"));
export const TemplatesPage = page(() => import("../pages/TemplatesPage.jsx"));
export const IntegrationsPage = page(() => import("../pages/IntegrationsPage.jsx"));
export const GuidesPage = page(() => import("../pages/GuidesPage.jsx"));
export const NotificationsPage = page(() => import("../pages/NotificationsPage.jsx"));
export const InboxPage = page(() => import("../pages/InboxPage.jsx"));
export const TimeTrackingPage = page(() => import("../pages/TimeTrackingPage.jsx"));
export const ConflictReviewPage = page(() => import("../pages/ConflictReviewPage.jsx"));
export const DataReviewPage = page(() => import("../pages/DataReviewPage.jsx"));
export const FinancePage = page(() => import("../pages/FinancePage.jsx"));
export const GrantsPage = page(() => import("../pages/GrantsPage.jsx"));
export const StakeholderPage = page(() => import("../pages/StakeholderPage.jsx"));
export const ChangeControlPage = page(() => import("../pages/ChangeControlPage.jsx"));
export const PortfolioPage = page(() => import("../pages/PortfolioPage.jsx"));

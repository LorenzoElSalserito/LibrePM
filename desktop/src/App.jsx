import { useState, useEffect, useCallback, useRef } from "react";
import { ToastContainer, toast } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";
import { librepm } from "@api/librepm.js";
import DatabaseSettings from "./components/DatabaseSettings.jsx";
import AppShell from "./layout/AppShell.jsx";
import { preloadPages } from "./layout/pages.js";
import OnboardingPage from "./pages/OnboardingPage.jsx";
import SplashScreen from "@pages/SplashScreen.jsx";
import i18n from "./i18n";
import { labelled } from "./utils/format.js";
import { followRootSize } from "./utils/chart-scale.js";
import { windowClosing } from "./utils/window-closing.js";
import { useTranslation } from 'react-i18next';

// Import Chart.js registration
import {
    Chart as ChartJS,
    CategoryScale,
    LinearScale,
    PointElement,
    LineElement,
    BarElement,
    Title,
    Tooltip,
    Legend,
    ArcElement,
} from 'chart.js';

// Register Chart.js components globally
ChartJS.register(
    CategoryScale,
    LinearScale,
    PointElement,
    LineElement,
    BarElement,
    Title,
    Tooltip,
    Legend,
    ArcElement
);
followRootSize(ChartJS);

/**
 * Application States
 * @enum {string}
 */
const AppState = {
    APP_START: "APP_START",
    BOOTSTRAP_LOADING: "BOOTSTRAP_LOADING",
    ONBOARDING: "ONBOARDING",
    ENTER_APP: "ENTER_APP",
    BOOTSTRAP_ERROR: "BOOTSTRAP_ERROR",
    LOGGING_OUT: "LOGGING_OUT",
};

/**
 * App - Root Component of LibrePM Application.
 *
 * Orchestrates the application lifecycle:
 * 1. Initialization (API, Backend connection)
 * 2. Bootstrap (Loading user profiles and preferences)
 * 3. Routing (Onboarding vs Main App)
 * 4. Global Context Providers (Toast, FocusManager)
 *
 * @component
 * @author Lorenzo DM
 * @since 0.5.2
 * @updated 0.7.0 - Hard Reload on Logout
 */
/** The close button of a notice, named in the language in use (the library's own says "close" in English). */
function ToastClose({ closeToast }) {
    const { t } = useTranslation();
    return (
        <button type="button" className="Toastify__close-button Toastify__close-button--colored" aria-label={t("Close")} onClick={closeToast}>
            <i className="bi bi-x-lg" aria-hidden="true"></i>
        </button>
    );
}

/** Signing out reloads the page: like closing the window, it saves first. */
const signingOut = windowClosing(() => toast.error(i18n.t("startup.signOutNotSaved")));

const toastClose = ({ closeToast }) => <ToastClose closeToast={closeToast} />;

function ApplicationFlow() {
    // After the first paint: the pages load while the person signs in.
    useEffect(() => { preloadPages(); }, []);
    useEffect(() => window.librepm?.onWindowClosing?.(windowClosing(() => toast.error(i18n.t("startup.closeNotSaved")))), []);
    const { t } = useTranslation();

    // ========================================
    // State
    // ========================================

    const [appState, setAppState] = useState(AppState.APP_START);
    const [bootstrapData, setBootstrapData] = useState(null);
    const [currentUser, setCurrentUser] = useState(null);
    const [error, setError] = useState(null);
    const bootstrapRunning = useRef(false);

    // ========================================
    // Bootstrap Logic
    // ========================================

    /**
     * Executes the bootstrap sequence.
     * - Initializes API client
     * - Checks backend health
     * - Loads bootstrap data (profiles, prefs)
     * - Handles auto-login logic
     */
    const runBootstrap = useCallback(async () => {
        // Guard: prevent concurrent executions (React StrictMode double-invoke)
        if (bootstrapRunning.current) {
            return;
        }
        bootstrapRunning.current = true;

        setAppState(AppState.BOOTSTRAP_LOADING);
        setError(null);

        try {
            // 1. Initialize API client
            await librepm.init();

            // 2. Health check
            const health = await librepm.healthCheck();
            if (!health.ok) {
                throw new Error(labelled(i18n.t("startup.backendUnreachable"), health.error));
            }

            // 3. Load bootstrap data
            const bootstrap = await librepm.bootstrapGet();
            setBootstrapData(bootstrap);

            // 4. Check autologin and language preferences
            const { autologinEnabled, lastUserId } = bootstrap.preferences;
            const localPrefs = librepm.getLocalPreferences();

            // Apply language preference ONLY if different
            if (localPrefs.language && i18n.language !== localPrefs.language) {
                await i18n.changeLanguage(localPrefs.language);
            }

            // Client choice takes precedence over shared backend preferences
            const databaseChanged = new URLSearchParams(window.location.search).has("databaseChanged");
            const shouldAutologin = !databaseChanged && (localPrefs.lastUserId ? localPrefs.autologinEnabled : autologinEnabled);
            const userIdToUse = localPrefs.lastUserId || lastUserId;

            if (shouldAutologin && userIdToUse) {

                // Validate user existence
                const validation = await librepm.bootstrapValidateUser(userIdToUse);
                if (validation.valid) {
                    // Autologin successful!
                    const user = await librepm.bootstrapSelectProfile(userIdToUse);
                    setCurrentUser(user);
                    setAppState(AppState.ENTER_APP);
                    toast.success(i18n.t("startup.welcomeBack", { name: user.displayName || user.username }));
                    return;
                } else {
                    console.warn("[App] Automatic sign-in skipped: the saved person no longer exists");
                    // Reset local prefs to avoid loops
                    librepm.setLocalPreferences({ lastUserId: null });
                }
            }

            // 5. Show onboarding (profile selection or creation)
            setAppState(AppState.ONBOARDING);

        } catch (e) {
            console.error("[App] Start-up failed:", e);
            setError(e.message || i18n.t("startup.failed"));
            setAppState(AppState.BOOTSTRAP_ERROR);
        } finally {
            bootstrapRunning.current = false;
        }
    }, []);

    // ========================================
    // Effects
    // ========================================

    useEffect(() => {
        runBootstrap();
    }, [runBootstrap]);

    /**
     * Theme Management Effect.
     * Forces light theme during onboarding for consistency.
     */
    useEffect(() => {
        if (appState === AppState.ONBOARDING) {
            document.documentElement.setAttribute("data-theme", "light");
            document.body.setAttribute("data-theme", "light");
            document.documentElement.removeAttribute("data-bs-theme");

            // Extra cleanup for modal/body styles
            document.body.classList.remove("modal-open");
            document.body.style.overflow = "";
            document.body.style.paddingRight = "";
        }
    }, [appState]);

    // ========================================
    // Handlers
    // ========================================

    /**
     * Callback when a profile is selected or created.
     * Transitions state to ENTER_APP.
     * @param {Object} user - The selected user profile.
     */
    const handleProfileSelected = (user) => {
        setCurrentUser(user);
        setAppState(AppState.ENTER_APP);
        toast.success(t("startup.welcome", { name: user.displayName || user.username }));
    };

    /**
     * Retries the bootstrap process after an error.
     */
    const handleRetry = () => {
        runBootstrap();
    };

    /**
     * Handles user logout.
     * Implements a "Hard Reload" strategy to ensure clean state.
     */
    const handleLogout = useCallback(async () => {
        if (!await signingOut()) return;

        // 1. Show transition screen
        setAppState(AppState.LOGGING_OUT);

        try {
            // 2. Reset autologin preferences
            librepm.setLocalPreferences({ autologinEnabled: false, lastUserId: null });

            try {
                await librepm.bootstrapUpdatePreferences({ autologinEnabled: false });
            } catch (e) {
                console.warn("[App] Resetting the saved preferences failed (ignored):", e);
            }

            // 3. Reset current user state
            librepm.setCurrentUser(null);

            // 4. Wait for visual feedback
            await new Promise(resolve => setTimeout(resolve, 800));

            // 5. HARD RELOAD
            window.location.reload();

        } catch (e) {
            console.error("[App] Sign-out failed:", e);
            window.location.reload();
        }
    }, []);

    // ========================================
    // Render - Loading / Logout
    // ========================================

    if (appState === AppState.LOGGING_OUT) {
        return <SplashScreen />;
    }

    if (appState === AppState.APP_START || appState === AppState.BOOTSTRAP_LOADING) {
        return (
            <div className="jl-root">
                <div className="jl-loading d-flex flex-column align-items-center justify-content-center vh-100">
                    <div className="spinner-border text-primary mb-3" role="status">
                        <span className="visually-hidden">{t("Loading...")}</span>
                    </div>
                    <h5 className="text-muted">
                        {appState === AppState.APP_START ? t("startup.starting") : t("startup.preparing")}
                    </h5>
                    <p className="small text-muted">
                        {t("startup.connecting")}
                    </p>
                </div>
            </div>
        );
    }

    // ========================================
    // Render - Error
    // ========================================

    if (appState === AppState.BOOTSTRAP_ERROR) {
        return (
            <div className="jl-root">
                <div className="jl-error d-flex flex-column align-items-center justify-content-center vh-100">
                    <div className="alert alert-danger text-center" style={{ maxWidth: "31.25rem" }}>
                        <h5 className="alert-heading">
                            <i className="bi bi-exclamation-triangle me-2" aria-hidden="true"></i>
                            {t("startup.connectionError")}
                        </h5>
                        <p className="mb-2">{error}</p>
                        <hr />
                        <p className="small mb-3">
                            {t("startup.tryAgainHint")}
                        </p>
                        <button
                            type="button"
                            className="btn btn-primary"
                            onClick={handleRetry}
                        >
                            <i className="bi bi-arrow-clockwise me-2" aria-hidden="true"></i>
                            {t("Try again")}
                        </button>
                    </div>
                </div>
            </div>
        );
    }

    // ========================================
    // Render - Onboarding
    // ========================================

    if (appState === AppState.ONBOARDING) {
        return (
            <>
                <OnboardingPage
                    bootstrapData={bootstrapData}
                    onProfileSelected={handleProfileSelected}
                    onRetry={handleRetry}
                />
                <ToastContainer
                    position="bottom-right"
                    autoClose={3000}
                    hideProgressBar={false}
                    newestOnTop
                    closeOnClick
                    rtl={false}
                    pauseOnFocusLoss
                    draggable
                    pauseOnHover
                    theme="colored"
                    closeButton={toastClose}
                />
            </>
        );
    }

    // ========================================
    // Render - Main App
    // ========================================

    return (
        <>
            <AppShell
                initialUser={currentUser}
                onLogout={handleLogout}
            />
            <ToastContainer
                position="bottom-right"
                autoClose={3000}
                hideProgressBar={false}
                newestOnTop
                closeOnClick
                rtl={false}
                pauseOnFocusLoss
                draggable
                pauseOnHover
                theme="colored"
                closeButton={toastClose}
            />
        </>
    );
}

export default function App() {
    return new URLSearchParams(window.location.search).get("databaseSettings") === "1"
        ? <DatabaseSettings standalone /> : <ApplicationFlow />;
}

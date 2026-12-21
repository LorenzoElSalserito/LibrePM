import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import App from "./App.jsx";
import { i18nReady } from "./i18n";
import { ModalProvider } from './context/ModalContext'; // Import ModalProvider

/**
 * LibrePM Frontend Entry Point
 * 
 * @author Lorenzo DM
 * @since 0.2.0
 */

// Import Bootstrap CSS
import "bootstrap/dist/css/bootstrap.min.css";
import "bootstrap-icons/font/bootstrap-icons.css";
import "./styles/tokens.css";
import "./styles/index.css";
import "./styles/librepm-shell.css";
import "./styles/premium.css";
import "./styles/shell.css";
import "./styles/workitems.css";
import "./styles/agile.css";
import "./styles/planning.css";
import "./styles/time.css";
import "./styles/finance.css";
import "./styles/grants.css";
import "./styles/meetings.css";
import "./styles/knowledge.css";
import "./styles/notifications.css";
import "./styles/code.css";
import "./styles/imports.css";
import "./styles/dashboard.css";
import "./styles/reports.css";
import "./styles/access.css";
import "./styles/manual.css";

// Import Bootstrap JS
import "bootstrap/dist/js/bootstrap.bundle.min.js";
import { applyZoom, installZoomShortcuts, savedZoom } from "./utils/zoom.js";
import { applyDensity, savedDensity } from "./utils/density.js";

applyZoom(savedZoom());
applyDensity(savedDensity());
installZoomShortcuts();

// Mount React app
const container = document.getElementById("root");
const root = createRoot(container);

// The first paint already speaks the user's language: rendering waits for its dictionary (a local chunk).
i18nReady.finally(() => root.render(
    <StrictMode>
        <ModalProvider>
            <App />
        </ModalProvider>
    </StrictMode>
));

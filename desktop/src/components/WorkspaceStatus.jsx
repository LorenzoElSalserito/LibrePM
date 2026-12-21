import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "../api/librepm.js";
import { storageLabel } from "../utils/workspace-status.js";

export default function WorkspaceStatus({ collapsed }) {
    const { t } = useTranslation();
    const [online, setOnline] = useState(navigator.onLine);
    const [engine, setEngine] = useState(null);
    const [available, setAvailable] = useState(null);

    useEffect(() => {
        let active = true;
        let loading = false;
        let controller;
        const refresh = async () => {
            if (loading) return;
            loading = true;
            controller = new AbortController();
            const timeout = setTimeout(() => controller.abort(), 5000);
            try {
                const [database, health] = await Promise.all([
                    librepm.databaseStatus({ signal: controller.signal }).catch(() => null),
                    librepm.healthCheck({ signal: controller.signal }).catch(() => ({ ok: false })),
                ]);
                if (active) {
                    if (database) setEngine(database.engine);
                    setAvailable(health.ok);
                }
            } finally { clearTimeout(timeout); loading = false; }
        };
        const updateNetwork = () => { setOnline(navigator.onLine); refresh(); };
        refresh();
        const timer = setInterval(refresh, 30000);
        window.addEventListener("online", updateNetwork);
        window.addEventListener("offline", updateNetwork);
        return () => {
            active = false;
            controller?.abort();
            clearInterval(timer);
            window.removeEventListener("online", updateNetwork);
            window.removeEventListener("offline", updateNetwork);
        };
    }, []);

    const storage = storageLabel(engine, librepm.getApiUrl());
    const backend = available === null ? "Checking backend" : available ? "Backend available" : "Backend unavailable";
    const network = online ? "Network available" : "Network unavailable";
    return (
        <div className="small mb-2" role="status" aria-live="polite" data-testid="workspace-status" data-engine={engine || "unknown"}>
            {[["bi-database", storage], [available ? "bi-check-circle" : "bi-exclamation-circle", backend], [online ? "bi-wifi" : "bi-wifi-off", network]].map(([icon, text]) => (
                <div key={text} title={t(text)}>
                    <i className={`bi ${icon} me-1`} aria-hidden="true" />
                    <span className={collapsed ? "visually-hidden" : ""}>{t(text)}</span>
                </div>
            ))}
        </div>
    );
}

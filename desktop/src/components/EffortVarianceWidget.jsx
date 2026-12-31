import React, { useState, useEffect } from "react";
import { librepm } from "@api/librepm.js";
import StatusChip from "./StatusChip.jsx";
import { useTranslation } from "react-i18next";
import { formatMinutes } from "../utils/time-tracking.js";

/**
 * EffortVarianceWidget - Shows estimated vs actual effort per task (PRD-03-FR-002/003).
 * Displays horizontal bars with deviation percentages.
 */
export default function EffortVarianceWidget({ projectId }) {
    const { t } = useTranslation();
    const [variance, setVariance] = useState([]);
    const [loading, setLoading] = useState(true);
    const [failed, setFailed] = useState(false);

    useEffect(() => {
        if (!projectId) {
            setVariance([]);
            setLoading(false);
            return;
        }
        setLoading(true);
        setFailed(false);
        librepm.timeEntriesProjectVariance(projectId)
            .then(data => setVariance(data || []))
            .catch(() => { setVariance([]); setFailed(true); })
            .finally(() => setLoading(false));
    }, [projectId]);

    if (loading) {
        return (
            <div className="card border-0 shadow-sm">
                <div className="card-body text-center py-4">
                    <div className="spinner-border spinner-border-sm text-primary" role="status">
                        <span className="visually-hidden">{t("Loading")}</span>
                    </div>
                </div>
            </div>
        );
    }

    if (variance.length === 0) {
        return (
            <div className="card border-0 shadow-sm">
                <div className="card-body">
                    <h6 className="card-title mb-2">
                        <i className="bi bi-bar-chart me-2"></i>
                        {t("Effort Variance")}
                    </h6>
                    <p className="text-muted small mb-0" role={failed ? "status" : undefined}>{failed ? t("The data could not be loaded.") : t("No estimated tasks yet")}</p>
                </div>
            </div>
        );
    }

    const maxMinutes = Math.max(...variance.map(v => Math.max(v.estimatedMinutes || 0, v.actualMinutes || 0)));

    return (
        <div className="card border-0 shadow-sm">
            <div className="card-body">
                <h6 className="card-title mb-3">
                    <i className="bi bi-bar-chart me-2"></i>
                    {t("Effort Variance")}
                </h6>
                {variance.map(v => {
                    const estPct = maxMinutes > 0 ? ((v.estimatedMinutes || 0) / maxMinutes) * 100 : 0;
                    const actPct = maxMinutes > 0 ? ((v.actualMinutes || 0) / maxMinutes) * 100 : 0;
                    const tone = !v.actualMinutes ? "neutral"
                        : v.deviationPercentage > 20 ? "danger"
                        : v.deviationPercentage > 0 ? "warning"
                        : v.deviationPercentage < -10 ? "success"
                        : "neutral";

                    const devColor = tone === "neutral" ? "var(--text-muted)" : `var(--${tone}-color)`;

                    return (
                        <div key={v.taskId} className="mb-3">
                            <div className="d-flex justify-content-between align-items-center mb-1">
                                <span className="small text-truncate" style={{ maxWidth: "60%" }} title={v.taskTitle}>
                                    {v.taskTitle}
                                </span>
                                <StatusChip tone={tone}>
                                    {v.actualMinutes ? `${v.deviationPercentage > 0 ? "+" : ""}${v.deviationPercentage}%` : t("No hours yet")}
                                </StatusChip>
                            </div>
                            <div className="d-flex gap-1 align-items-center">
                                <div className="flex-grow-1">
                                    <div className="progress" style={{ height: "0.375rem" }}>
                                        <div className="progress-bar bg-primary" style={{ width: `${estPct}%` }}></div>
                                    </div>
                                    <div className="progress mt-1" style={{ height: "0.375rem" }}>
                                        <div className="progress-bar" style={{ width: `${actPct}%`, backgroundColor: devColor }}></div>
                                    </div>
                                </div>
                                <div className="text-end" style={{ minWidth: "5rem" }}>
                                    <div className="small text-primary">{formatMinutes(v.estimatedMinutes || 0, t)} {t("est")}</div>
                                    <div className="small" style={{ color: devColor }}>{formatMinutes(v.actualMinutes || 0, t)} {t("act")}</div>
                                </div>
                            </div>
                        </div>
                    );
                })}
                <div className="mt-2 d-flex gap-3 small text-muted">
                    <span><span className="d-inline-block rounded me-1" style={{ width: "0.625rem", height: "0.625rem", backgroundColor: "#0d6efd" }}></span>{t("Estimated")}</span>
                    <span><span className="d-inline-block rounded me-1" style={{ width: "0.625rem", height: "0.625rem", backgroundColor: "#6c757d" }}></span>{t("Actual")}</span>
                </div>
            </div>
        </div>
    );
}

import React, { useState, useEffect, useCallback } from 'react';
import { librepm } from '@api/librepm.js';
import { Tooltip } from 'react-tooltip';
import { useTranslation } from 'react-i18next';
import { formatMinutes, localDay } from "../utils/time-tracking.js";

const FocusHeatmapWidget = ({ projectId, range = 365 }) => {
    const { t } = useTranslation();
    const [data, setData] = useState([]);
    const [loading, setLoading] = useState(true);
    const [failed, setFailed] = useState(false);

    const loadData = useCallback(async () => {
        try {
            setLoading(true);
            setFailed(false);
            const response = await librepm.analyticsFocusHeatmap(projectId, range);
            setData(response?.data || []);
        } catch {
            setData([]);
            setFailed(true);
        } finally {
            setLoading(false);
        }
    }, [projectId, range]);

    useEffect(() => {
        loadData();
    }, [loadData]);

    // Helper to generate the grid (GitHub style)
    // Simplification: we only show the last 52 weeks (or fewer)
    // Each cell is a day.

    // Empty days take the muted surface; focus time steps up in the success tone, in both themes.
    const LEVELS = ["var(--surface-muted)", "color-mix(in srgb, var(--success-color) 30%, var(--card-bg))",
        "color-mix(in srgb, var(--success-color) 55%, var(--card-bg))", "color-mix(in srgb, var(--success-color) 80%, var(--card-bg))",
        "var(--success-color)"];
    const getColor = (minutes) => LEVELS[minutes === 0 ? 0 : minutes < 30 ? 1 : minutes < 60 ? 2 : minutes < 120 ? 3 : 4];

    if (loading) return <div className="text-center p-3">{t("Loading heatmap...")}</div>;
    if (failed) return <div className="text-center p-3 text-muted" role="status">{t("The data could not be loaded.")}</div>;

    // Transform the data into a map for fast access
    const dataMap = new Map(data.map(d => [d.date, d.totalMinutes]));

    // Generate dates for the last year
    const today = new Date();
    const dates = [];
    for (let i = 364; i >= 0; i--) {
        const d = new Date(today);
        d.setDate(d.getDate() - i);
        dates.push(d);
    }

    // Group by weeks (columns)
    const weeks = [];
    let currentWeek = [];

    // Align to the day of the week (Sunday start)
    const firstDay = dates[0].getDay();
    for(let i=0; i<firstDay; i++) currentWeek.push(null); // Initial padding

    dates.forEach(date => {
        currentWeek.push(date);
        if (currentWeek.length === 7) {
            weeks.push(currentWeek);
            currentWeek = [];
        }
    });
    if (currentWeek.length > 0) weeks.push(currentWeek);

    return (
        <div className="d-flex flex-column align-items-center w-100 overflow-auto">
            <div className="d-flex gap-1">
                {weeks.map((week, wIndex) => (
                    <div key={wIndex} className="d-flex flex-column gap-1">
                        {week.map((date, dIndex) => {
                            if (!date) return <div key={dIndex} style={{ width: "0.75rem", height: "0.75rem" }} />;

                            const dateStr = localDay(date);
                            const minutes = dataMap.get(dateStr) || 0;

                            return (
                                <div
                                    key={dateStr}
                                    data-tooltip-id="heatmap-tooltip"
                                    data-tooltip-content={`${dateStr}: ${formatMinutes(minutes, t)}`}
                                    style={{
                                        width: "0.75rem",
                                        height: "0.75rem",
                                        backgroundColor: getColor(minutes),
                                        borderRadius: 2,
                                        cursor: 'pointer'
                                    }}
                                />
                            );
                        })}
                    </div>
                ))}
            </div>
            <Tooltip id="heatmap-tooltip" />

            <div className="d-flex align-items-center gap-2 mt-2 text-muted small">
                <span>{t("Less")}</span>
                {LEVELS.map((color) => <div key={color} aria-hidden="true" style={{ width: "0.625rem", height: "0.625rem", borderRadius: 2, background: color }} />)}
                <span>{t("More")}</span>
            </div>
        </div>
    );
};

export default FocusHeatmapWidget;

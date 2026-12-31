import React, { useState, useEffect, useCallback } from 'react';
import { librepm } from '@api/librepm.js';
import { Bar } from 'react-chartjs-2';
import { oneDecimal } from "../utils/format.js";
import { useTranslation } from 'react-i18next';
import { themeToken } from '../utils/chart-scale.js';

const short = (title) => title.length > 20 ? `${title.slice(0, 20)}…` : title;
// Functions, so an open chart takes the colours of the theme it is redrawn in.
const estimated = () => themeToken('--info-color');
const longer = () => themeToken('--danger-color');
const shorter = () => themeToken('--success-color');

const EstimatesWidget = ({ projectId }) => {
    const { t } = useTranslation();
    const [data, setData] = useState(null);
    const [loading, setLoading] = useState(true);
    const [failed, setFailed] = useState(false);

    const loadData = useCallback(async () => {
        try {
            setLoading(true);
            setFailed(false);
            const response = await librepm.analyticsEstimates(projectId);
            setData(response);
        } catch {
            setFailed(true);
        } finally {
            setLoading(false);
        }
    }, [projectId]);

    useEffect(() => {
        loadData();
    }, [loadData]);

    if (loading) return <div className="text-center p-3">{t("Loading estimates...")}</div>;
    if (failed) return <div className="text-center p-3 text-muted" role="status">{t("The data could not be loaded.")}</div>;
    if (!data || !data.projectAnalytics || data.projectAnalytics.length === 0) return <div className="text-center p-3 text-muted">{t("No estimate data available.")}</div>;

    // Prepare data for the chart
    // If projectId is selected, show task detail (top outliers)
    // If global, show aggregate by project

    let chartData;
    let summary;
    let options = {
        responsive: true,
        plugins: {
            legend: { position: 'top' },
            title: { display: false }
        }
    };

    if (projectId) {
        // Show Top 5 Underestimated (took longer than expected)
        const items = data.topUnderestimatedTasks;
        summary = items.map((item) => `${item.taskTitle}: ${t("Estimated (min)")} ${item.estimatedMinutes}, ${t("Actual (min)")} ${item.actualMinutes}`);
        chartData = {
            labels: items.map(({ taskTitle }) => short(taskTitle)),
            datasets: [
                {
                    label: t("Estimated (min)"),
                    data: items.map(t => t.estimatedMinutes),
                    backgroundColor: estimated,
                },
                {
                    label: t("Actual (min)"),
                    data: items.map(t => t.actualMinutes),
                    backgroundColor: longer,
                }
            ]
        };
    } else {
        // Show aggregate by project
        const items = data.projectAnalytics.slice(0, 5);
        summary = items.map((item) => `${item.projectName}: ${oneDecimal(item.deviationPercentage)}%`);
        chartData = {
            labels: items.map(p => p.projectName),
            datasets: [
                {
                    label: t("Average Deviation (%)"),
                    data: items.map(p => p.deviationPercentage),
                    backgroundColor: ({ raw }) => raw > 0 ? longer() : shorter(),
                }
            ]
        };
    }

    const deviation = data.globalDeviationPercentage || 0;

    return (
        <div>
            <div className="mb-3 text-center">
                <h3 className={deviation > 0 ? "text-danger" : "text-success"}>
                    {deviation > 0 ? "+" : ""}{oneDecimal(deviation)}%
                </h3>
                <p className="text-muted small">{t("Global average deviation")}</p>
            </div>
            {summary.length > 0
                ? <Bar options={options} data={chartData} aria-label={summary.join("; ")} />
                : <p className="text-center text-muted">{t("No task took longer than estimated.")}</p>}
        </div>
    );
};

export default EstimatesWidget;

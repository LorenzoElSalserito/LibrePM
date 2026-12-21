import { useCallback, useEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { localeTag, labelled } from "../../utils/format.js";
import { money, monthLabel, yearRange } from "../../utils/finance.js";

const percent = (value) => `${Math.round(Number(value) || 0)}%`;
const hours = (value, t) => t("{{hours}} h", { hours: (Number(value) || 0).toLocaleString(localeTag(), { maximumFractionDigits: 2 }) });

/** Costs month by month over a chosen period: recorded costs by category, the cost of recorded time and the total. */
function PeriodReport({ projectId }) {
    const { t } = useTranslation();
    const [period, setPeriod] = useState(yearRange);
    const [report, setReport] = useState(null);
    const [busy, setBusy] = useState(false);

    const run = useCallback(async (range) => {
        setBusy(true);
        try {
            setReport(await librepm.financeReport(projectId, range.from, range.to));
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        } finally {
            setBusy(false);
        }
    }, [projectId, t]);

    useEffect(() => { run(yearRange()); }, [run]);

    const categories = useMemo(() => [...new Set((report?.months || []).flatMap((m) => Object.keys(m.byCategory || {})))].sort(), [report]);
    const currency = report?.currency || "EUR";

    return (
        <section className="time-panel" aria-labelledby="fin-report-title">
            <h2 className="time-panel-title" id="fin-report-title"><i className="bi bi-table" aria-hidden="true"></i>{t("Costs by period")}</h2>
            <form className="fin-period" onSubmit={(e) => { e.preventDefault(); run(period); }}>
                <div>
                    <label className="form-label" htmlFor="fin-report-from">{t("From")}</label>
                    <input id="fin-report-from" type="date" className="form-control form-control-sm" value={period.from} required
                        onChange={(e) => setPeriod((p) => ({ ...p, from: e.target.value }))} />
                </div>
                <div>
                    <label className="form-label" htmlFor="fin-report-to">{t("To")}</label>
                    <input id="fin-report-to" type="date" className="form-control form-control-sm" value={period.to} required
                        onChange={(e) => setPeriod((p) => ({ ...p, to: e.target.value }))} />
                </div>
                <div><button type="submit" className="btn btn-sm btn-primary" disabled={busy}>{t("Show")}</button></div>
            </form>
            {report && (
                <>
                    <div className="table-responsive">
                        <table className="table table-sm align-middle fin-table fin-report">
                            <caption className="visually-hidden">{t("Costs by period")}</caption>
                            <thead>
                                <tr className="small">
                                    <th scope="col">{t("Month")}</th>
                                    {categories.map((c) => <th scope="col" key={c} className="text-end">{t(`finance.category.${c}`)}</th>)}
                                    <th scope="col" className="text-end">{t("Recorded time")}</th>
                                    <th scope="col" className="text-end">{t("Total")}</th>
                                </tr>
                            </thead>
                            <tbody>
                                {report.months.map((m) => (
                                    <tr key={m.month}>
                                        <th scope="row" className="fin-month">{monthLabel(m.month)}</th>
                                        {categories.map((c) => <td key={c} className="fin-amount">{m.byCategory?.[c] ? money(m.byCategory[c], currency) : ""}</td>)}
                                        <td className="fin-amount">{m.labor ? money(m.labor, currency) : ""}</td>
                                        <td className="fin-amount fw-semibold">{money(m.total, currency)}</td>
                                    </tr>
                                ))}
                            </tbody>
                            <tfoot>
                                <tr className="fw-semibold">
                                    <th scope="row">{t("Total")}</th>
                                    {categories.map((c) => <td key={c} className="fin-amount">
                                        {money(report.months.reduce((s, m) => s + (m.byCategory?.[c] || 0), 0), currency)}</td>)}
                                    <td className="fin-amount">{money(report.totalLabor, currency)}</td>
                                    <td className="fin-amount">{money(report.total, currency)}</td>
                                </tr>
                            </tfoot>
                        </table>
                    </div>
                    {report.unratedHours > 0 && (
                        <p className="form-text mb-0">{t("{{hours}} of recorded time in this period have no rate and are not priced.", { hours: hours(report.unratedHours, t) })}</p>
                    )}
                </>
            )}
        </section>
    );
}

/** The figures of the budget in force, the cost of recorded time, funding coverage and the report of a period. */
export default function AnalyticsTab({ projectId }) {
    const { t } = useTranslation();
    const [analytics, setAnalytics] = useState(null);

    useEffect(() => {
        let alive = true;
        librepm.financeAnalytics(projectId)
            .then((a) => { if (alive) setAnalytics(a); })
            .catch((e) => toast.error(labelled(t("Error loading data"), e.message)));
        return () => { alive = false; };
    }, [projectId, t]);

    if (!analytics) return null;
    if (!analytics.hasBudget) {
        return (
            <div className="d-grid gap-4">
                <p className="text-muted mb-0">{t("Create a budget to see analytics")}</p>
                <PeriodReport projectId={projectId} />
            </div>
        );
    }
    const a = analytics;
    const currency = a.currency || "EUR";
    const burn = Math.min(a.burnRate || 0, 100);
    // The same shares as the budget alert: its threshold warns, the whole plan is critical.
    const burnTone = a.burnRate >= 100 ? "is-danger" : a.burnRate >= (a.alertThreshold ?? 80) ? "is-warning" : "is-ok";
    const categories = Object.entries(a.actualByCategory || {});

    return (
        <div className="d-grid gap-4">
            <section className="time-panel" aria-labelledby="fin-force-title">
                <h2 className="time-panel-title" id="fin-force-title"><i className="bi bi-calculator" aria-hidden="true"></i>
                    {t("{{name}}, version {{version}}", { name: a.budgetName, version: a.budgetVersion })}
                    <span className={`fin-status is-${String(a.budgetStatus).toLowerCase()}`}>{t(`finance.budgetStatus.${a.budgetStatus}`)}</span>
                </h2>
                <dl className="fin-summary">
                    <div><dt>{t("Planned")}</dt><dd>{money(a.totalPlanned, currency)}</dd></div>
                    <div><dt>{t("Committed")}</dt><dd>{money(a.totalCommitted, currency)}</dd></div>
                    <div><dt>{t("Spent")}</dt><dd>{money(a.totalActual, currency)}</dd></div>
                    <div className={a.totalAvailable < 0 ? "is-over" : ""}><dt>{t("Available")}</dt><dd>{money(a.totalAvailable, currency)}</dd></div>
                    <div><dt>{t("Forecast")}</dt><dd>{money(a.totalForecast, currency)}</dd></div>
                </dl>
                <div className="fin-burn">
                    <div className="d-flex justify-content-between small">
                        <span id="fin-burn-label">{t("Burn Rate")}</span>
                        <span>{percent(a.burnRate)}</span>
                    </div>
                    <div className="progress" role="progressbar" aria-labelledby="fin-burn-label" aria-valuenow={Math.round(burn)} aria-valuemin="0" aria-valuemax="100">
                        <div className={`progress-bar ${burnTone}`} style={{ width: `${burn}%` }}></div>
                    </div>
                </div>
            </section>

            <div className="fin-columns">
                <section className="time-panel" aria-labelledby="fin-labor-title">
                    <h2 className="time-panel-title" id="fin-labor-title"><i className="bi bi-stopwatch" aria-hidden="true"></i>{t("Cost of recorded time")}</h2>
                    <dl className="fin-pairs">
                        <div><dt>{t("Recorded time")}</dt><dd>{hours(a.laborHours, t)}</dd></div>
                        <div><dt>{t("Cost at the project's rates")}</dt><dd>{money(a.laborCost, currency)}</dd></div>
                        <div><dt>{t("Planned for personnel")}</dt><dd>{money(a.personnelPlanned, currency)}</dd></div>
                    </dl>
                    {a.unratedHours > 0 && <p className="form-text mb-0">{t("{{hours}} of recorded time have no rate: add one in Rates.", { hours: hours(a.unratedHours, t) })}</p>}
                </section>
                <section className="time-panel" aria-labelledby="fin-funding-title">
                    <h2 className="time-panel-title" id="fin-funding-title"><i className="bi bi-cash-stack" aria-hidden="true"></i>{t("Funding Coverage")}</h2>
                    <dl className="fin-pairs">
                        <div><dt>{t("Funding")}</dt><dd>{money(a.totalFunding, currency)}</dd></div>
                        <div><dt>{t("Coverage")}</dt><dd>{percent(a.fundingCoverage)}</dd></div>
                        <div className={a.fundingGap > 0 ? "is-over" : ""}><dt>{t("Gap")}</dt><dd>{money(a.fundingGap, currency)}</dd></div>
                    </dl>
                    {a.fundingInOtherCurrencies > 0 && (
                        <p className="form-text mb-0">{t("Funding sources in other currencies, not counted: {{number}}", { number: a.fundingInOtherCurrencies })}</p>
                    )}
                </section>
                {categories.length > 0 && (
                    <section className="time-panel" aria-labelledby="fin-category-title">
                        <h2 className="time-panel-title" id="fin-category-title"><i className="bi bi-pie-chart" aria-hidden="true"></i>{t("Actual by Category")}</h2>
                        <dl className="fin-pairs">
                            {categories.map(([category, amount]) => (
                                <div key={category}><dt>{t(`finance.category.${category}`)}</dt><dd>{money(amount, currency)}</dd></div>
                            ))}
                        </dl>
                    </section>
                )}
            </div>

            <PeriodReport projectId={projectId} />
        </div>
    );
}

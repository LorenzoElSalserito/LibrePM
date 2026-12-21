import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";
import { money } from "../utils/finance.js";

/**
 * How much of the project's budget its active funding covers, in the budget's currency. Shown only to people who may
 * read the budget; funding in other currencies is counted apart, never converted.
 */
export default function FundingCoverageWidget({ shell, projectId }) {
    const { t } = useTranslation();
    const canRead = useProjectPermissions(projectId, shell?.currentUser?.id)("BUDGET_READ");
    const [summary, setSummary] = useState(null);

    useEffect(() => {
        setSummary(null);
        if (!projectId || !canRead) return undefined;
        let current = true;
        librepm.financeAnalytics(projectId)
            .then((data) => { if (current) setSummary(data); })
            .catch(() => { if (current) setSummary({ failed: true }); });
        return () => { current = false; };
    }, [projectId, canRead]);

    if (!projectId || !canRead || !summary) return null;

    const coverage = Math.round(Number(summary.fundingCoverage) || 0);
    const tone = coverage >= 100 ? "is-ok" : coverage >= 50 ? "is-warning" : "is-danger";
    return (
        <section className="time-panel" aria-labelledby="funding-coverage-title" data-testid="funding-coverage">
            <h2 className="time-panel-title" id="funding-coverage-title">
                <i className="bi bi-cash-stack" aria-hidden="true"></i>{t("Funding Coverage")}
                <button type="button" className="btn btn-sm btn-link ms-auto" onClick={() => shell.navigate("finance", { tab: "funding" })}>
                    {t("Open funding")}
                </button>
            </h2>
            {summary.failed && <p className="text-muted small mb-0" role="status">{t("The data could not be loaded.")}</p>}
            {!summary.failed && !summary.hasBudget && <p className="text-muted small mb-0">{t("No budget yet: coverage is measured against the budget.")}</p>}
            {!summary.failed && summary.hasBudget && (
                <>
                    <dl className="fin-summary">
                        <div><dt>{t("Coverage")}</dt><dd>{coverage}%</dd></div>
                        <div><dt>{t("Funding")}</dt><dd>{money(summary.totalFunding, summary.currency)}</dd></div>
                        <div><dt>{t("Planned")}</dt><dd>{money(summary.totalPlanned, summary.currency)}</dd></div>
                        <div className={summary.fundingGap > 0 ? "is-over" : ""}><dt>{t("Gap")}</dt><dd>{money(summary.fundingGap, summary.currency)}</dd></div>
                    </dl>
                    <div className="fin-burn">
                        <div className="progress" role="progressbar" aria-label={t("Funding Coverage")} aria-valuenow={coverage} aria-valuemin={0} aria-valuemax={100}>
                            <div className={`progress-bar ${tone}`} style={{ width: `${Math.min(coverage, 100)}%` }}></div>
                        </div>
                    </div>
                    {summary.fundingInOtherCurrencies > 0 && (
                        <p className="form-text mb-0">{t("Funding sources in other currencies, not counted: {{number}}", { number: summary.fundingInOtherCurrencies })}</p>
                    )}
                </>
            )}
        </section>
    );
}

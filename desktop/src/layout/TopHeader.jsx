import { useTranslation } from "react-i18next";
import { labelOnly } from "../utils/format.js";

/**
 * Command bar (suite contract §Shell 2.2): breadcrumb to the view, the single h1 of the page and, on the right,
 * the global actions. The page's own actions live in the page body (PageActions), as in AssociaGo.
 */
export default function TopHeader({ title, crumbs = [], reference, globalActions, scrolled = false }) {
    const { t } = useTranslation();
    return (
        <header className={`jl-header${scrolled ? " is-scrolled" : ""}`}>
            <div className="jl-header-title">
                {crumbs.length > 0 && (
                    <nav aria-label={t("Breadcrumb")} className="jl-breadcrumb">
                        <ol>{crumbs.map((crumb, index) => <li key={`${index}-${crumb}`} title={crumb}>{crumb}</li>)}</ol>
                    </nav>
                )}
                <div className="jl-title-row">
                    <h1 title={typeof title === "string" ? title : undefined}>{title}</h1>
                    {reference && (
                        <span className="jl-ref-chip" data-testid="page-reference">
                            <span className="visually-hidden">{labelOnly(t("Project register code"))} </span>{reference}
                        </span>
                    )}
                </div>
            </div>
            <div className="jl-header-global">{globalActions}</div>
        </header>
    );
}

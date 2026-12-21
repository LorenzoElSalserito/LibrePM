import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { localeTag } from "../../utils/format.js";

const FIELDS = {
    name: "Name", category: "Category", quantity: "Quantity", unitCost: "Unit cost", plannedAmount: "Planned",
    committedAmount: "Committed", forecastAmount: "Forecast", totalAmount: "Total", currency: "Currency",
};

const MONEY = new Set(["unitCost", "plannedAmount", "committedAmount", "forecastAmount", "totalAmount"]);

/** A recorded value as the reader writes it: amounts with two decimals, quantities as numbers, categories by name. */
function shown(field, raw, t) {
    if (raw == null || raw === "") return t("empty");
    if (field === "category") return t(`finance.category.${raw}`);
    const number = Number(raw);
    if (MONEY.has(field) && Number.isFinite(number)) return number.toLocaleString(localeTag(), { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    if (field === "quantity" && Number.isFinite(number)) return number.toLocaleString(localeTag());
    return raw;
}

/** One sentence per event, in the reader's language. */
function describe(event, t) {
    const d = event.details || {};
    const field = d.field ? t(FIELDS[d.field] || d.field) : "";
    const value = (raw) => shown(d.field, raw, t);
    switch (event.action) {
        case "CREATED":
            if (d.revisionOf) return t("Revision of version {{version}} created", { version: d.revisionOf });
            if (d.line) return t("Line {{line}} added", { line: d.line });
            return t("Budget created");
        case "UPDATED":
            return d.line
                ? t("{{line}}: {{field}} from {{from}} to {{to}}", { line: d.line, field, from: value(d.oldValue), to: value(d.newValue) })
                : t("{{field}} from {{from}} to {{to}}", { field, from: value(d.oldValue), to: value(d.newValue) });
        case "DELETED":
            return d.line ? t("Line {{line}} deleted", { line: d.line }) : t("Budget deleted");
        case "APPROVAL_GRANTED":
            return t("Approved");
        case "STATUS_CHANGED":
            return t("Replaced by version {{version}}", { version: d.by });
        default:
            return event.action;
    }
}

/** What changed in a budget and in the versions it revises, newest first. */
export default function BudgetHistory({ id, projectId, budgetId, refreshKey }) {
    const { t } = useTranslation();
    const [events, setEvents] = useState(null);
    const [failed, setFailed] = useState(false);

    useEffect(() => {
        let alive = true;
        setFailed(false);
        librepm.financeBudgetHistory(projectId, budgetId)
            .then((list) => { if (alive) setEvents(list || []); })
            .catch(() => { if (alive) setFailed(true); });
        return () => { alive = false; };
    }, [projectId, budgetId, refreshKey]);

    return (
        <section id={id} className="fin-history" aria-labelledby={`${id}-title`}>
            <h3 className="fin-section-title" id={`${id}-title`}><i className="bi bi-clock-history" aria-hidden="true"></i>{t("History")}</h3>
            {failed ? <p className="text-muted mb-0" role="status">{t("The data could not be loaded.")}</p>
                : events == null ? <p className="text-muted mb-0" role="status">{t("Loading")}</p>
                : events.length === 0 ? <p className="text-muted mb-0">{t("No changes recorded yet.")}</p>
                : (
                    <ol className="fin-history-list">
                        {events.map((event) => (
                            <li key={event.id}>
                                <span className="fin-history-what">{describe(event, t)}</span>
                                <span className="fin-history-meta">
                                    {`v${event.version} · `}
                                    <time dateTime={event.timestamp}>{new Date(event.timestamp).toLocaleString(localeTag(), { dateStyle: "medium", timeStyle: "short" })}</time>
                                    {event.userName ? ` · ${event.userName}` : ""}
                                </span>
                            </li>
                        ))}
                    </ol>
                )}
        </section>
    );
}

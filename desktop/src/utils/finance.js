import { localeTag } from "./format.js";

/** An amount in a currency, in the reader's locale; a code the browser does not know is shown after the number. */
export function money(amount, currency = "EUR") {
    const value = Number(amount) || 0;
    try {
        return value.toLocaleString(localeTag(), { style: "currency", currency: currency || "EUR" });
    } catch {
        return `${value.toLocaleString(localeTag(), { minimumFractionDigits: 2, maximumFractionDigits: 2 })} ${currency}`;
    }
}

/** First and last day (YYYY-MM-DD) of the calendar year of {@code date}, in local time. */
export function yearRange(date = new Date()) {
    const year = date.getFullYear();
    return { from: `${year}-01-01`, to: `${year}-12-31` };
}

/** "2031-03" as the month name and year of the reader's locale. */
export function monthLabel(month) {
    const [year, number] = String(month).split("-").map(Number);
    if (!year || !number) return String(month);
    return new Date(year, number - 1, 1).toLocaleDateString(localeTag(), { month: "long", year: "numeric" });
}

/**
 * Cells of a table edited in place, bound to the rows of {@link useInlineRows}. Each one saves when the value changes
 * for good: text and numbers when the cell is left, choices and boxes at once. An emptied date or number is saved as
 * none. Inside {@code ReadOnlyCells} with a true value they only show it.
 */
import { useContext } from "react";
import { ReadOnlyCells } from "../context/readOnlyCells.js";
const cellClass = "form-control form-control-sm fin-cell-input";

export function TextCell({ rows, row, field, label, type = "text", ...rest }) {
    return (
        <input disabled={useContext(ReadOnlyCells)} aria-label={label} type={type} className={cellClass} value={row[field] ?? ""} {...rest}
            onChange={(e) => rows.edit(row.id, { [field]: e.target.value })}
            onBlur={(e) => rows.commit(row.id, field, e.target.value)} />
    );
}

export function DateCell({ rows, row, field, label }) {
    return (
        <input disabled={useContext(ReadOnlyCells)} aria-label={label} type="date" className={cellClass} value={row[field] ?? ""}
            onChange={(e) => rows.edit(row.id, { [field]: e.target.value })}
            onBlur={(e) => rows.commit(row.id, field, e.target.value || null)} />
    );
}

export function AmountCell({ rows, row, field, label }) {
    return (
        <input disabled={useContext(ReadOnlyCells)} aria-label={label} type="number" inputMode="decimal" min="0" step="0.01" className={cellClass} value={row[field] ?? ""}
            onChange={(e) => rows.edit(row.id, { [field]: e.target.value })}
            onBlur={(e) => rows.commit(row.id, field, e.target.value === "" ? null : Number(e.target.value))} />
    );
}

/** A choice among {@code options}; with {@code none} the field can also be left unset. */
export function ChoiceCell({ rows, row, field, label, options, labelOf, none }) {
    return (
        <select disabled={useContext(ReadOnlyCells)} aria-label={label} className="form-select form-select-sm fin-cell-input" value={row[field] ?? ""}
            onChange={(e) => rows.commit(row.id, field, e.target.value || null)}>
            {none && <option value="">{none}</option>}
            {options.map((o) => <option key={o} value={o}>{labelOf(o)}</option>)}
        </select>
    );
}

export function CheckCell({ rows, row, field, label }) {
    return (
        <input disabled={useContext(ReadOnlyCells)} aria-label={label} type="checkbox" className="form-check-input" checked={!!row[field]}
            onChange={(e) => rows.commit(row.id, field, e.target.checked)} />
    );
}

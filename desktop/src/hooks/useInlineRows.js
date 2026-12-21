import { useCallback, useRef, useState } from "react";
import { toast } from "react-toastify";
import { useTranslation } from "react-i18next";
import { labelled } from "../utils/format.js";

/**
 * Rows of a table edited in place. A cell saves when it is left with a changed value; when the server refuses it, the
 * row goes back to what the server holds and the reason is shown.
 * @param {(id: string, change: object) => Promise<object>} update saves one change and returns the saved row
 */
export function useInlineRows(update) {
    const { t } = useTranslation();
    const [rows, setRows] = useState([]);
    const stored = useRef(new Map());

    const keep = useCallback((list) => {
        list.forEach((row) => stored.current.set(row.id, row));
        return list;
    }, []);
    const replace = useCallback((list) => setRows(keep(list || [])), [keep]);
    const put = (row) => setRows((prev) => prev.map((r) => (r.id === row.id ? row : r)));
    const edit = (id, change) => setRows((prev) => prev.map((r) => (r.id === id ? { ...r, ...change } : r)));

    return {
        rows,
        replace,
        /** Changes the cell on screen only. */
        edit,
        /** Shows and saves a changed value; nothing is sent when it is the saved one. */
        commit: async (id, field, value) => {
            edit(id, { [field]: value });
            if ((stored.current.get(id)?.[field] ?? "") === (value ?? "")) return;
            try {
                put(keep([await update(id, { [field]: value })])[0]);
            } catch (e) {
                toast.error(labelled(t("Error"), e.message));
                const saved = stored.current.get(id);
                if (saved) put(saved);
            }
        },
        add: (row) => setRows((prev) => [...prev, ...keep([row])]),
        remove: (id) => {
            stored.current.delete(id);
            setRows((prev) => prev.filter((r) => r.id !== id));
        },
    };
}

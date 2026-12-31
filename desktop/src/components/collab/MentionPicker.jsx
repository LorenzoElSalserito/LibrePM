import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { orEmpty } from "../../utils/load-failed.js";

/**
 * «Mention»: picks a person who reads the project and hands back their @username, for the editor to insert.
 * The people named this way hear of the text when it is saved.
 */
export default function MentionPicker({ projectId, onPick }) {
    const { t } = useTranslation();
    const [open, setOpen] = useState(false);
    const [people, setPeople] = useState([]);
    const [filter, setFilter] = useState("");
    const [active, setActive] = useState(0);
    const root = useRef(null);
    const input = useRef(null);
    const button = useRef(null);
    const id = useId();

    useEffect(() => {
        if (!open || !projectId) return undefined;
        let alive = true;
        librepm.mentionable(projectId).then((list) => { if (alive) setPeople(list || []); }).catch((error) => setPeople(orEmpty([])(error)));
        input.current?.focus();
        const outside = (e) => {
            if (root.current && !root.current.contains(e.target)) { setOpen(false); setFilter(""); setActive(0); }
        };
        document.addEventListener("mousedown", outside);
        return () => { alive = false; document.removeEventListener("mousedown", outside); };
    }, [open, projectId]);

    if (!projectId) return null;

    const needle = filter.trim().toLowerCase();
    const shown = people.filter((p) => !needle || p.displayName.toLowerCase().includes(needle) || p.username.toLowerCase().includes(needle));
    const index = Math.min(active, Math.max(shown.length - 1, 0));

    const close = () => {
        setOpen(false);
        setFilter("");
        setActive(0);
        button.current?.focus();
    };
    const pick = (person) => {
        onPick(`@${person.username}`);
        close();
    };
    const keys = (e) => {
        if (e.key === "ArrowDown") { e.preventDefault(); setActive((index + 1) % Math.max(shown.length, 1)); }
        else if (e.key === "ArrowUp") { e.preventDefault(); setActive((index - 1 + shown.length) % Math.max(shown.length, 1)); }
        else if (e.key === "Enter") { e.preventDefault(); if (shown[index]) pick(shown[index]); }
        else if (e.key === "Escape") { e.preventDefault(); e.stopPropagation(); close(); }
    };

    return (
        <div className="mention-picker" ref={root}>
            <button ref={button} type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={open} aria-haspopup="listbox"
                onClick={() => (open ? close() : setOpen(true))}>
                <i className="bi bi-at" aria-hidden="true"></i> {t("mention.button")}
            </button>
            {open && (
                <div className="mention-popover">
                    <input ref={input} type="text" className="form-control form-control-sm" role="combobox" aria-expanded="true"
                        aria-controls={`${id}-list`} aria-activedescendant={shown[index] ? `${id}-${index}` : undefined}
                        aria-label={t("mention.filter")} placeholder={t("mention.filter")} value={filter}
                        onChange={(e) => { setFilter(e.target.value); setActive(0); }} onKeyDown={keys} />
                    <ul id={`${id}-list`} role="listbox" className="mention-options" aria-label={t("mention.people")}>
                        {shown.map((person, i) => (
                            <li key={person.id} id={`${id}-${i}`} role="option" aria-selected={i === index} className="mention-option"
                                onMouseDown={(e) => e.preventDefault()} onClick={() => pick(person)}>
                                <span>{person.displayName}</span>
                                <small>@{person.username}</small>
                            </li>
                        ))}
                    </ul>
                    {shown.length === 0 && <p className="small text-muted m-0">{t("mention.nobody")}</p>}
                </div>
            )}
        </div>
    );
}

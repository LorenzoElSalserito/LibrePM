import { useCallback, useEffect, useId, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { orEmpty } from "../utils/load-failed.js";
import { openTarget } from "../utils/navigation.js";
import { matches, readRecent, rememberRecent, searchItems } from "../utils/palette.js";
import { useProjectPermissions } from "../hooks/useProjectPermissions.js";

const SEARCH_DELAY_MS = 250;

/**
 * The command palette (Ctrl+K, or «Find a function»): go to any page the person has, run an action (create a task
 * from the typed text, take a task the search found, a new meeting, log time, export), reopen a recent item, or open
 * what the search finds.
 * A combobox with a grouped list: arrows move, Enter runs, Escape closes and gives focus back.
 */
export default function CommandPalette({ shell, pages = [] }) {
    const { t } = useTranslation();
    const id = useId();
    const [isOpen, setIsOpen] = useState(false);
    const [query, setQuery] = useState("");
    const [active, setActive] = useState(0);
    const [found, setFound] = useState([]);
    const [searching, setSearching] = useState(false);
    const [recent, setRecent] = useState([]);
    const inputRef = useRef(null);
    const listRef = useRef(null);
    const returnFocus = useRef(null);
    const userId = shell?.currentUser?.id;
    const project = shell?.currentProject;
    const can = useProjectPermissions(isOpen ? project?.id : null, userId);

    useEffect(() => {
        const keys = (e) => {
            if ((e.ctrlKey || e.metaKey) && e.key === "k") {
                e.preventDefault();
                setIsOpen((open) => !open);
            }
        };
        // The «Find a function» button in the command bar opens the palette too.
        const open = () => setIsOpen(true);
        window.addEventListener("keydown", keys);
        window.addEventListener("librepm:command-palette", open);
        return () => {
            window.removeEventListener("keydown", keys);
            window.removeEventListener("librepm:command-palette", open);
        };
    }, []);

    // Escape closes from anywhere while open, even when a click left the focus outside the input.
    useEffect(() => {
        if (!isOpen) return undefined;
        const close = (e) => { if (e.key === "Escape") setIsOpen(false); };
        window.addEventListener("keydown", close);
        return () => window.removeEventListener("keydown", close);
    }, [isOpen]);

    // Focus the input on open; on close, focus returns to where it was (the «Find a function» button, for one).
    useEffect(() => {
        if (isOpen) {
            returnFocus.current = document.activeElement;
            setQuery("");
            setActive(0);
            setFound([]);
            setRecent(readRecent(userId));
            inputRef.current?.focus();
        } else if (returnFocus.current) {
            if (returnFocus.current.isConnected) returnFocus.current.focus();
            returnFocus.current = null;
        }
    }, [isOpen, userId]);

    // The search waits for a pause in typing; an answer to an older query is dropped.
    useEffect(() => {
        const text = query.trim();
        setFound([]);
        if (!isOpen || text.length < 2) {
            setSearching(false);
            return undefined;
        }
        let current = true;
        setSearching(true);
        const timer = setTimeout(async () => {
            try {
                const data = await librepm.globalSearch(text, null, null, 8);
                if (current) setFound(searchItems(data, t));
            } catch (error) {
                if (current) orEmpty()(error);
            } finally {
                if (current) setSearching(false);
            }
        }, SEARCH_DELAY_MS);
        return () => { current = false; clearTimeout(timer); };
    }, [query, isOpen, t]);

    const createTask = useCallback(async (title) => {
        try {
            const task = await librepm.tasksCreate(project.id, { title });
            toast.success(t("palette.taskCreated", { title }));
            shell.navigate("planner", { taskId: task.id });
        } catch (e) {
            toast.error(e.message || t("Error"));
        }
    }, [project, shell, t]);

    // The person takes a task found by the search; the server checks that they may change it.
    const assignToMe = useCallback(async (task) => {
        try {
            await librepm.tasksUpdate(task.target.projectId, task.target.context.taskId, { assignedToId: userId });
            toast.success(t("palette.assigned", { title: task.label }));
        } catch (e) {
            toast.error(e.message || t("Error"));
        }
    }, [userId, t]);

    const items = useMemo(() => {
        const text = query.trim();
        const actions = [
            text && project && can("TASK_WRITE") && { id: "create-task", icon: "bi-plus-square", label: t("palette.createTask", { title: text }), run: () => createTask(text), always: true },
            { id: "new-project", icon: "bi-folder-plus", label: t("New Project"), run: () => shell.navigate("menu", null, "openNewProjectModal") },
            project && { id: "new-meeting", icon: "bi-calendar-plus", label: t("New meeting"), target: { page: "calendar", context: { mode: "meetings", newMeeting: true } } },
            { id: "log-time", icon: "bi-stopwatch", label: t("palette.logTime"), target: { page: "time-tracking" } },
            { id: "export", icon: "bi-box-arrow-up", label: t("palette.export"), target: { page: "integrations" } },
            ...found.filter((item) => item.id.startsWith("tasks:") && item.target.projectId).slice(0, 3).map((task) => ({
                id: `assign:${task.id}`, icon: "bi-person-check", label: t("palette.assignToMe", { title: task.label }),
                run: () => assignToMe(task), always: true,
            })),
        ].filter(Boolean).map((item) => ({ ...item, group: t("palette.actions") }));
        const goTo = pages.map((page) => ({
            id: `page:${page.id}`, icon: page.icon, group: t("palette.pages"),
            label: t("palette.goTo", { page: page.label }), target: { page: page.id },
        }));
        // Meetings are a view of the calendar, not a page of their own.
        if (pages.some((page) => page.id === "calendar")) {
            goTo.push({ id: "page:meetings", icon: "bi-people", group: t("palette.pages"),
                label: t("palette.goTo", { page: t("Meetings") }), target: { page: "calendar", context: { mode: "meetings" } } });
        }
        const shown = (list) => list.filter((item) => item.always || !text || matches(item.label, text));
        // Pages and actions are shown in the current language; a found record keeps its own title.
        const labels = new Map([...actions, ...goTo].map((item) => [item.id, item.label]));
        const remembered = text ? [] : recent.map((item) => ({
            ...item, label: labels.get(item.id) ?? item.label, id: `recent:${item.id}`, recentOf: item.id, group: t("palette.recent"),
        }));
        return [...shown(actions), ...remembered, ...shown(goTo), ...found];
    }, [query, project, can, pages, recent, found, shell, t, createTask, assignToMe]);

    const index = Math.min(active, Math.max(items.length - 1, 0));

    useEffect(() => {
        listRef.current?.querySelector(`[data-index="${index}"]`)?.scrollIntoView?.({ block: "nearest" });
    }, [index]);

    const run = (item) => {
        setIsOpen(false);
        if (item.target) {
            rememberRecent(userId, { ...item, id: item.recentOf ?? item.id });
            openTarget(shell, item.target);
        } else {
            item.run();
        }
    };

    const keys = (e) => {
        if (e.key === "ArrowDown") {
            e.preventDefault();
            setActive(items.length ? (index + 1) % items.length : 0);
        } else if (e.key === "ArrowUp") {
            e.preventDefault();
            setActive(items.length ? (index - 1 + items.length) % items.length : 0);
        } else if (e.key === "Home" && e.ctrlKey) {
            e.preventDefault();
            setActive(0);
        } else if (e.key === "End" && e.ctrlKey) {
            e.preventDefault();
            setActive(Math.max(items.length - 1, 0));
        } else if (e.key === "Enter") {
            e.preventDefault();
            if (items[index]) run(items[index]);
        }
    };

    // Two stops inside the dialog, the input and the list (which then scrolls with the keys); Tab never leaves it.
    const trapTab = (e) => {
        if (e.key !== "Tab") return;
        e.preventDefault();
        (document.activeElement === inputRef.current ? listRef.current : inputRef.current)?.focus();
    };

    if (!isOpen) return null;

    const groups = [];
    items.forEach((item, position) => {
        const last = groups[groups.length - 1];
        if (last?.name === item.group) last.entries.push({ item, position });
        else groups.push({ name: item.group, entries: [{ item, position }] });
    });
    const optionId = (position) => `${id}-option-${position}`;

    return (
        <div className="cmd-overlay" onClick={() => setIsOpen(false)}>
            <div className="cmd-modal" role="dialog" aria-modal="true" aria-labelledby={`${id}-title`}
                onClick={(e) => e.stopPropagation()} onKeyDown={trapTab}>
                <h2 id={`${id}-title`} className="visually-hidden">{t("palette.title")}</h2>
                <div className="cmd-header">
                    <i className="bi bi-search text-muted me-2" aria-hidden="true"></i>
                    <input ref={inputRef} type="text" className="cmd-input" role="combobox" aria-expanded="true" aria-autocomplete="list"
                        aria-controls={`${id}-list`} aria-activedescendant={items[index] ? optionId(index) : undefined}
                        aria-label={t("Search or type a command...")} placeholder={t("Search or type a command...")}
                        value={query} onChange={(e) => { setQuery(e.target.value); setActive(0); }} onKeyDown={keys} />
                    <kbd className="cmd-kbd">Esc</kbd>
                </div>
                <div className="cmd-body" ref={listRef} tabIndex={0} role="region" aria-label={t("palette.results")}>
                    <div id={`${id}-list`} role="listbox" aria-label={t("palette.title")}>
                        {groups.map((group, g) => (
                            <div key={`${group.name}-${g}`} role="group" aria-labelledby={`${id}-group-${g}`}>
                                <div id={`${id}-group-${g}`} role="presentation" className="cmd-group">{group.name}</div>
                                {group.entries.map(({ item, position }) => (
                                    <div key={item.id} id={optionId(position)} role="option" aria-selected={position === index} data-index={position}
                                        className={`list-group-item list-group-item-action cmd-option ${position === index ? "active" : ""}`}
                                        onClick={() => run(item)} onMouseMove={() => position !== index && setActive(position)}>
                                        <i className={`bi ${item.icon || "bi-dot"} cmd-option-icon`} aria-hidden="true"></i>
                                        <span className="cmd-option-text">
                                            <span>{item.label}</span>
                                            {item.sublabel && <small className="text-muted">{item.sublabel}</small>}
                                        </span>
                                    </div>
                                ))}
                            </div>
                        ))}
                    </div>
                    <p className="cmd-status" role="status">
                        {searching ? t("palette.searching") : items.length === 0 ? t("No results") : ""}
                    </p>
                </div>
            </div>
        </div>
    );
}

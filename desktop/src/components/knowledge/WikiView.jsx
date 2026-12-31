import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import MDEditor from "@uiw/react-md-editor";
import { SAFE_MARKDOWN } from "../../utils/markdown.js";
import { librepm } from "@api/librepm.js";
import NoAccess from "../NoAccess.jsx";
import { useMarkdownToolbar } from "../markdownToolbar.js";
import { useModal } from "../../hooks/useModal.js";
import { dayLabel, localeTag, labelled } from "../../utils/format.js";
import { renderWiki, wikiLinkTarget, wikiTree } from "../../utils/wiki.js";
import { appendMention } from "../../utils/mentions.js";
import MentionPicker from "../collab/MentionPicker.jsx";
import WatchButton from "../collab/WatchButton.jsx";
import { orEmpty, textKept } from "../../utils/load-failed.js";
import { typedTexts } from "../../utils/typed-texts.js";

const pageTexts = typedTexts(async (id, text) => {
    const { projectId, title, content, baseRevision } = text;
    const saved = await librepm.wikiUpdate(projectId, id, { title, content, baseRevision });
    const typedSince = pageTexts.get(id);
    if (typedSince && typedSince !== text) pageTexts.set(id, { ...typedSince, baseRevision: saved.revision });
    return saved;
});

/**
 * The project wiki: pages in a tree, links between pages ([[Title]]) and task lists ({{tasks …}}), every save a
 * version that can be compared with another one and brought back. A page changed by someone else meanwhile is not
 * overwritten: the save is refused and the text being written is kept on screen.
 */
export default function WikiView({ projectId, can, theme, openId = null }) {
    const { t } = useTranslation();
    const markdownToolbar = useMarkdownToolbar();
    const modal = useModal();
    const [pages, setPages] = useState([]);
    const [tasks, setTasks] = useState([]);
    const [selectedId, setSelectedId] = useState(null);
    const [page, setPage] = useState(null);
    const [draft, setDraft] = useState(null);
    const [conflict, setConflict] = useState(false);
    const [history, setHistory] = useState(null);
    const [refused, setRefused] = useState(false);
    // A new page being named: its parent (null at the top level) and its title.
    const [adding, setAdding] = useState(null);
    const canWrite = can("KNOWLEDGE_WRITE");
    const currentUserId = librepm.getCurrentUser();

    const loadPages = useCallback(async () => {
        try {
            setPages((await librepm.wikiPages(projectId)) || []);
        } catch (e) {
            if (e.status === 403) setRefused(true);
            else toast.error(labelled(t("Error loading data"), e.message));
        }
    }, [projectId, t]);

    useEffect(() => { loadPages(); }, [loadPages]);
    useEffect(() => {
        librepm.tasksList(projectId).then((list) => setTasks(list || [])).catch((error) => setTasks(orEmpty([])(error)));
    }, [projectId]);

    const asked = useRef(null);
    const open = useCallback(async (id) => {
        asked.current = id;
        setSelectedId(id);
        setDraft(null);
        setConflict(false);
        setHistory(null);
        if (!id) { setPage(null); return; }
        try {
            // A text left here and not saved yet is tried again: if it is refused, it is back in the editor.
            const refusal = await pageTexts.save(id).then(() => null, (e) => e);
            const found = await librepm.wikiPage(projectId, id);
            if (asked.current !== id) return;
            setPage(found);
            setDraft(pageTexts.get(id) ?? null);
            setConflict(refusal?.status === 409);
        } catch (e) {
            if (asked.current !== id) return;
            setPage(null);
            toast.error(e.message);
        }
    }, [projectId]);

    // The text of a page left with another page, another project or another view is saved.
    const shownId = page?.id;
    useEffect(() => () => {
        pageTexts.save(shownId).then((saved) => {
            if (saved) setPages((list) => list.map((p) => p.id === saved.id ? { ...p, title: saved.title } : p));
        }, textKept);
    }, [shownId]);

    // A page asked for by the navigation (a notification, the search) opens on arrival.
    useEffect(() => { if (openId) open(openId); }, [openId, open]);

    const tree = useMemo(() => wikiTree(pages), [pages]);
    const rendered = useMemo(() => renderWiki(draft ? draft.content : page?.content, {
        pages, tasks, currentUserId, t, formatDate: dayLabel,
    }), [draft, page, pages, tasks, currentUserId, t]);

    if (refused || !can("KNOWLEDGE_READ")) {
        return <NoAccess>{t("Your role in this project does not include the wiki and documents.")}</NoAccess>;
    }

    const create = async (event) => {
        event.preventDefault();
        const title = adding.title.trim();
        if (!title) return;
        try {
            const created = await librepm.wikiCreate(projectId, { title, parentId: adding.parentId, content: "" });
            setAdding(null);
            await loadPages();
            await open(created.id);
            setDraft({ projectId, title: created.title, content: "", baseRevision: created.revision });
        } catch (e) { toast.error(e.message); }
    };

    const type = (change) => {
        const text = { ...draft, ...pageTexts.get(page.id), ...change };
        pageTexts.set(page.id, text);
        setDraft(text);
    };

    const save = async () => {
        try {
            pageTexts.set(page.id, draft);
            const saved = await pageTexts.save(page.id);
            if (saved && asked.current === saved.id) {
                setPage(saved);
                setDraft(pageTexts.get(saved.id) ?? null);
            }
            setConflict(false);
            await loadPages();
            toast.success(t("Page saved"));
        } catch (e) {
            if (e.status === 409) setConflict(true);
            else toast.error(e.message);
        }
    };

    const remove = async () => {
        const ok = await modal.confirm({ title: t("Delete this page?"), name: page.title, danger: true, confirmLabel: t("Delete"),
            message: t("Its versions are deleted too; its subpages move up one level.") });
        if (!ok) return;
        try {
            await librepm.wikiDelete(projectId, page.id);
            pageTexts.drop(page.id);
            await open(null);
            await loadPages();
        } catch (e) { toast.error(e.message); }
    };

    const openHistory = async () => {
        try {
            const list = (await librepm.wikiRevisions(projectId, page.id)) || [];
            const newest = list[0]?.number;
            setHistory({ list, from: list[1]?.number ?? newest, to: newest, lines: null });
        } catch (e) { toast.error(e.message); }
    };

    const compare = async () => {
        try {
            const lines = await librepm.wikiCompare(projectId, page.id, history.from, history.to);
            setHistory((h) => ({ ...h, lines }));
        } catch (e) { toast.error(e.message); }
    };

    const restore = async (number) => {
        const ok = await modal.confirm({ title: t("Bring back version {{number}}?", { number }), confirmLabel: t("Bring back"),
            message: t("It becomes a new version: nothing of the history is lost.") });
        if (!ok) return;
        try {
            const restored = await librepm.wikiRestore(projectId, page.id, number, page.revision);
            setPage(restored);
            setHistory(null);
            await loadPages();
        } catch (e) {
            if (e.status === 409) toast.warn(t("The page changed meanwhile: reload it before bringing back a version."));
            else toast.error(e.message);
        }
    };

    // Links between pages open the page here; other links keep their usual behaviour.
    const followLink = (event) => {
        const anchor = event.target.closest?.("a");
        const target = wikiLinkTarget(anchor?.getAttribute("href"));
        if (!target) return;
        event.preventDefault();
        open(target);
    };

    const locale = localeTag();
    const when = (iso) => (iso ? new Date(iso).toLocaleString(locale, { dateStyle: "medium", timeStyle: "short" }) : "");

    return (
        <div className="grant-layout">
            <section className="grant-list" aria-labelledby="wiki-title">
                <div className="mtg-list-head">
                    <h2 className="fin-section-title" id="wiki-title"><i className="bi bi-book" aria-hidden="true"></i>{t("Wiki")}</h2>
                    {canWrite && (
                        <button type="button" className="btn btn-sm btn-primary" aria-pressed={adding?.parentId === null}
                            onClick={() => setAdding({ parentId: null, title: "" })}>
                            <i className="bi bi-plus-lg me-1" aria-hidden="true"></i>{t("New page")}
                        </button>
                    )}
                </div>
                {adding && (
                    <form className="grant-new" onSubmit={create}>
                        <label className="visually-hidden" htmlFor="wiki-new-title">
                            {adding.parentId ? t("Title of the new subpage") : t("Title of the new page")}
                        </label>
                        <input id="wiki-new-title" className="form-control form-control-sm" maxLength={255} autoFocus
                            placeholder={adding.parentId ? t("Title of the new subpage") : t("Title of the new page")}
                            value={adding.title} onChange={(e) => setAdding((a) => ({ ...a, title: e.target.value }))}
                            onKeyDown={(e) => { if (e.key === "Escape") setAdding(null); }} />
                        <button type="submit" className="btn btn-sm btn-primary" disabled={!adding.title.trim()}>{t("Create")}</button>
                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setAdding(null)}>{t("Cancel")}</button>
                    </form>
                )}
                {pages.length === 0 && <p className="text-muted small mb-0">{t("No pages yet")}</p>}
                <ul className="grant-calls wiki-tree" aria-labelledby="wiki-title">
                    {tree.map((p) => (
                        <li key={p.id} style={{ "--wiki-depth": Math.min(p.depth, 6) }}>
                            <button type="button" className={`grant-call wiki-node ${p.id === selectedId ? "is-selected" : ""}`}
                                aria-current={p.id === selectedId ? "page" : undefined} onClick={() => open(p.id)}>
                                <span className="grant-call-title">
                                    <i className={`bi ${p.depth ? "bi-file-earmark-text" : "bi-journal-text"} me-1`} aria-hidden="true"></i>{p.title}
                                </span>
                            </button>
                        </li>
                    ))}
                </ul>
                <p className="wiki-help">{t("Link a page with [[Title]]; list tasks with {{tasks status=\"In progress\" assignee=me}}.")}</p>
            </section>

            {!page ? (
                <div className="grant-empty text-muted">
                    <i className="bi bi-book fs-1 d-block mb-3" aria-hidden="true"></i>
                    <p className="mb-0">{t("Select a page or create the first one")}</p>
                </div>
            ) : (
                <article className="grant-detail wiki-page" aria-labelledby="wiki-page-title">
                    <header className="wiki-page-head">
                        {draft ? (
                            <input className="form-control wiki-title-input" id="wiki-page-title" aria-label={t("Title")} value={draft.title}
                                maxLength={255} onChange={(e) => type({ title: e.target.value })} />
                        ) : (
                            <h2 className="wiki-page-title" id="wiki-page-title">{page.title}</h2>
                        )}
                        <p className="grant-meta wiki-meta">
                            {t("Version {{number}}", { number: page.revision })}
                            {page.updatedBy && <> · {t("by {{name}}", { name: page.updatedBy })}</>}
                            {page.updatedAt && <> · {when(page.updatedAt)}</>}
                        </p>
                        <div className="wiki-actions">
                            {draft ? (
                                <>
                                    <button type="button" className="btn btn-sm btn-primary" onClick={save} disabled={!draft.title.trim()}>
                                        <i className="bi bi-check-lg me-1" aria-hidden="true"></i>{t("Save")}
                                    </button>
                                    <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => { pageTexts.drop(page.id); setDraft(null); setConflict(false); }}>{t("Cancel")}</button>
                                    <MentionPicker projectId={projectId} onPick={(mention) => type({ content: appendMention(draft.content, mention) })} />
                                </>
                            ) : (
                                <>
                                    {canWrite && (
                                        <button type="button" className="btn btn-sm btn-primary" onClick={() => setDraft({ projectId, title: page.title, content: page.content || "", baseRevision: page.revision })}>
                                            <i className="bi bi-pencil me-1" aria-hidden="true"></i>{t("Edit")}
                                        </button>
                                    )}
                                    {canWrite && (
                                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setAdding({ parentId: page.id, title: "" })}>
                                            <i className="bi bi-node-plus me-1" aria-hidden="true"></i>{t("New subpage")}
                                        </button>
                                    )}
                                    <button type="button" className="btn btn-sm btn-outline-secondary" aria-expanded={!!history}
                                        onClick={() => (history ? setHistory(null) : openHistory())}>
                                        <i className="bi bi-clock-history me-1" aria-hidden="true"></i>{t("History")}
                                    </button>
                                    <WatchButton projectId={projectId} kind="WIKI_PAGE" entityId={page.id} />
                                    {canWrite && (
                                        <button type="button" className="btn btn-sm btn-outline-danger" onClick={remove}>
                                            <i className="bi bi-trash me-1" aria-hidden="true"></i>{t("Delete")}
                                        </button>
                                    )}
                                </>
                            )}
                        </div>
                    </header>

                    {conflict && (
                        <div className="alert alert-warning wiki-conflict" role="alert">
                            <p className="mb-2">{t("Someone saved this page while you were writing. Your text is still here: copy what you need, then reload the page.")}</p>
                            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => { pageTexts.drop(page.id); open(page.id); }}>
                                <i className="bi bi-arrow-clockwise me-1" aria-hidden="true"></i>{t("Reload the page")}
                            </button>
                        </div>
                    )}

                    {history && (
                        <section className="wiki-history" aria-labelledby="wiki-history-title">
                            <h3 className="mtg-group-title" id="wiki-history-title">{t("Versions")}</h3>
                            <ol className="wiki-versions" reversed>
                                {history.list.map((r) => (
                                    <li key={r.number}>
                                        <span className="wiki-version-name">{t("Version {{number}}", { number: r.number })}</span>
                                        <span className="grant-meta">{[r.author, when(r.createdAt)].filter(Boolean).join(" · ")}</span>
                                        {canWrite && r.number !== page.revision && (
                                            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => restore(r.number)}>{t("Bring back")}</button>
                                        )}
                                    </li>
                                ))}
                            </ol>
                            {history.list.length > 1 && (
                                <div className="grant-add">
                                    <div>
                                        <label className="form-label" htmlFor="wiki-compare-from">{t("Compare version")}</label>
                                        <select id="wiki-compare-from" className="form-select form-select-sm" value={history.from}
                                            onChange={(e) => setHistory((h) => ({ ...h, from: Number(e.target.value), lines: null }))}>
                                            {history.list.map((r) => <option key={r.number} value={r.number}>{r.number}</option>)}
                                        </select>
                                    </div>
                                    <div>
                                        <label className="form-label" htmlFor="wiki-compare-to">{t("with version")}</label>
                                        <select id="wiki-compare-to" className="form-select form-select-sm" value={history.to}
                                            onChange={(e) => setHistory((h) => ({ ...h, to: Number(e.target.value), lines: null }))}>
                                            {history.list.map((r) => <option key={r.number} value={r.number}>{r.number}</option>)}
                                        </select>
                                    </div>
                                    <button type="button" className="btn btn-sm btn-primary" onClick={compare}>{t("Compare")}</button>
                                </div>
                            )}
                            {history.lines && (
                                <ul className="wiki-diff" aria-label={t("Differences between the two versions")}>
                                    {history.lines.length === 0 && <li className="wiki-diff-same">{t("The two versions are the same.")}</li>}
                                    {history.lines.map((line, index) => (
                                        <li key={index} className={`wiki-diff-${line.type}`}>
                                            <span className="wiki-diff-mark" aria-hidden="true">{line.type === "added" ? "+" : line.type === "removed" ? "−" : " "}</span>
                                            <span className="visually-hidden">{line.type === "added" ? t("Added line") : line.type === "removed" ? t("Removed line") : ""}</span>
                                            <span className="wiki-diff-text">{line.text || " "}</span>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </section>
                    )}

                    {draft ? (
                        <div className="wiki-editor" data-color-mode={theme === "dark" ? "dark" : "light"}>
                            <MDEditor defaultTabEnable {...markdownToolbar} value={draft.content}
                                onChange={(value) => type({ content: value ?? "" })} preview="edit" height={360}
                                visibleDragbar={false} textareaProps={{ "aria-label": t("Page text") }} previewOptions={SAFE_MARKDOWN} />
                            <h3 className="mtg-group-title">{t("Preview")}</h3>
                        </div>
                    ) : null}
                    {/* Clicks (and Enter) on the links inside are delegated here: the links stay the focusable elements. */}
                    <div className="wiki-content" data-color-mode={theme === "dark" ? "dark" : "light"} onClick={followLink}>
                        {(draft ? draft.content : page.content)
                            ? <MDEditor.Markdown source={rendered} {...SAFE_MARKDOWN} />
                            : <p className="text-muted mb-0">{t("This page is empty.")}</p>}
                    </div>
                </article>
            )}
        </div>
    );
}

import { useCallback, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { localeTag } from "../utils/format.js";
import { notificationTarget, notificationText, notificationTitle, openLabel, REASONS, reasonOf } from "../utils/notifications.js";
import { openTarget } from "../utils/navigation.js";

const PAGE_SIZE = 30;

/**
 * The notification center: every notification of the person, newest first, filtered by reason, project and read
 * state; each opens what it is about, can be marked read or unread again, or removed.
 */
export default function NotificationsPage({ shell }) {
    const { t } = useTranslation();
    const [reason, setReason] = useState("");
    const [projectId, setProjectId] = useState("");
    const [unreadOnly, setUnreadOnly] = useState(false);
    const [items, setItems] = useState([]);
    const [total, setTotal] = useState(0);
    const [loading, setLoading] = useState(true);
    const [failed, setFailed] = useState(false);
    const [confirming, setConfirming] = useState(null);
    // Focus after a removal is confirmed or cancelled: back on the row's trash button, or on the count.
    const trashButtons = useRef(new Map());
    const countRef = useRef(null);
    const cancelRemoval = (id) => {
        setConfirming(null);
        requestAnimationFrame(() => trashButtons.current.get(id)?.focus());
    };

    useEffect(() => {
        shell?.setTitle?.(t("Notifications"));
        shell?.setHeaderActions?.(null);
        return () => shell?.setHeaderActions?.(null);
    }, [shell, t]);

    const filters = useCallback(() => ({
        unread: unreadOnly, types: REASONS.find((r) => r.key === reason)?.types ?? [], projectId: projectId || null, size: PAGE_SIZE,
    }), [reason, projectId, unreadOnly]);

    // The first page, or the ones after the last notification shown: removing or reading some in between skips none.
    const fetchPage = useCallback(async (after) => {
        setLoading(true);
        try {
            const result = await librepm.notificationsList({ ...filters(), after: after?.createdAt, afterId: after?.id });
            setItems((prev) => {
                if (!after) return result.items;
                const shown = new Set(prev.map((x) => x.id));
                return [...prev, ...result.items.filter((x) => !shown.has(x.id))];
            });
            setTotal(result.total);
            setFailed(false);
        } catch {
            setFailed(true);
        } finally {
            setLoading(false);
        }
    }, [filters]);
    const load = useCallback(() => fetchPage(null), [fetchPage]);

    useEffect(() => { load(); }, [load]);

    const change = async (call, update) => {
        try {
            await call();
            update();
        } catch {
            toast.error(t("Error"));
        }
    };

    const setRead = (n, read) => change(
        () => (read ? librepm.notificationsMarkRead(n.id) : librepm.notificationsMarkUnread(n.id)),
        () => setItems((prev) => (unreadOnly && read ? prev.filter((x) => x.id !== n.id) : prev.map((x) => (x.id === n.id ? { ...x, read } : x)))));

    const remove = (n) => change(() => librepm.notificationsDelete(n.id), () => {
        setItems((prev) => prev.filter((x) => x.id !== n.id));
        setTotal((count) => Math.max(0, count - 1));
        setConfirming(null);
        requestAnimationFrame(() => countRef.current?.focus());
    });

    const readAll = () => change(() => librepm.notificationsMarkAllRead(),
        () => (unreadOnly ? load() : setItems((prev) => prev.map((x) => ({ ...x, read: true })))));

    const open = (n) => {
        if (!n.read) librepm.notificationsMarkRead(n.id).catch(() => {});
        openTarget(shell, notificationTarget(n));
    };

    const projectName = (id) => shell?.projects?.find((p) => p.id === id)?.name;

    return (
        <div className="notifications-page">
            <div className="notifications-filters" role="group" aria-label={t("notifications.filters")}>
                <label className="notifications-filter">
                    <span>{t("notifications.reasonLabel")}</span>
                    <select className="form-select form-select-sm" value={reason} onChange={(e) => setReason(e.target.value)}>
                        <option value="">{t("notifications.anyReason")}</option>
                        {REASONS.map((r) => <option key={r.key} value={r.key}>{t(`notifications.reason.${r.key}`)}</option>)}
                    </select>
                </label>
                <label className="notifications-filter">
                    <span>{t("Project")}</span>
                    <select className="form-select form-select-sm" value={projectId} onChange={(e) => setProjectId(e.target.value)}>
                        <option value="">{t("notifications.anyProject")}</option>
                        {(shell?.projects ?? []).map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
                    </select>
                </label>
                <div className="form-check form-switch notifications-unread">
                    <input id="notifications-unread" className="form-check-input" type="checkbox" role="switch"
                        checked={unreadOnly} onChange={(e) => setUnreadOnly(e.target.checked)} />
                    <label className="form-check-label" htmlFor="notifications-unread">{t("notifications.unreadOnly")}</label>
                </div>
                <button type="button" className="btn btn-sm btn-outline-secondary ms-auto" onClick={readAll}>
                    {t("Mark all as read")}
                </button>
            </div>

            <p className="notifications-count" aria-live="polite" ref={countRef} tabIndex={-1}>
                {loading && items.length === 0 ? t("Loading...") : t("notifications.count", { count: total })}
            </p>

            {failed && (
                <div className="alert alert-danger d-flex flex-wrap align-items-center gap-3" role="alert">
                    <span className="flex-grow-1">{t("notifications.loadFailed")}</span>
                    <button type="button" className="btn btn-outline-danger btn-sm" onClick={() => load()}>{t("Try again")}</button>
                </div>
            )}

            {!failed && !loading && items.length === 0 && (
                <div className="notifications-empty">
                    <i className="bi bi-bell-slash" aria-hidden="true"></i>
                    <p>{reason || projectId || unreadOnly ? t("notifications.noneFiltered") : t("notifications.none")}</p>
                </div>
            )}

            <ul className="notifications-list" aria-label={t("Notifications")}>
                {items.map((n) => {
                    const target = notificationTarget(n);
                    const project = projectName(n.projectId);
                    return (
                        <li key={n.id} className={`notification-row ${n.read ? "" : "is-unread"}`} data-testid="notification-row">
                            <i className={`bi ${reasonOf(n.type).icon} notification-row-icon`} aria-hidden="true"></i>
                            <div className="notification-row-body">
                                <p className="notification-row-head">
                                    <span className="notification-row-reason">{notificationTitle(n, t)}</span>
                                    {!n.read && <span className="badge text-bg-primary">{t("notifications.unread")}</span>}
                                </p>
                                <p className="notification-row-text">{notificationText(n, t)}</p>
                                <p className="notification-row-meta">
                                    <time dateTime={n.createdAt}>
                                        {new Date(n.createdAt).toLocaleString(localeTag(), { dateStyle: "medium", timeStyle: "short" })}
                                    </time>
                                    {project && <span>{project}</span>}
                                </p>
                            </div>
                            <div className="notification-row-actions">
                                {confirming === n.id ? (
                                    <>
                                        <span className="notification-row-confirm" id={`confirm-${n.id}`}>{t("notifications.removeQuestion")}</span>
                                        {/* The confirmation takes the focus, its question read as the button's description. */}
                                        <button type="button" className="btn btn-sm btn-danger" onClick={() => remove(n)} autoFocus
                                            aria-describedby={`confirm-${n.id}`}>{t("notifications.remove")}</button>
                                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => cancelRemoval(n.id)}>{t("Cancel")}</button>
                                    </>
                                ) : (
                                    <>
                                        {target && (
                                            <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => open(n)}>{openLabel(n, t)}</button>
                                        )}
                                        <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setRead(n, !n.read)}>
                                            {n.read ? t("notifications.markUnread") : t("Mark as read")}
                                        </button>
                                        <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => setConfirming(n.id)}
                                            ref={(node) => (node ? trashButtons.current.set(n.id, node) : trashButtons.current.delete(n.id))}
                                            aria-label={t("notifications.removeOne", { text: notificationText(n, t) })}>
                                            <i className="bi bi-trash" aria-hidden="true"></i>
                                        </button>
                                    </>
                                )}
                            </div>
                        </li>
                    );
                })}
            </ul>

            {items.length < total && (
                <div className="notifications-more">
                    <button type="button" className="btn btn-sm btn-outline-secondary" disabled={loading} onClick={() => fetchPage(items[items.length - 1])}>
                        {t("notifications.more")}
                    </button>
                </div>
            )}
        </div>
    );
}

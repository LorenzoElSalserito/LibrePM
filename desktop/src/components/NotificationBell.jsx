import React, { useState, useEffect, useRef } from 'react';
import { librepm } from '@api/librepm.js';
import { toast } from 'react-toastify';
import { useTranslation } from 'react-i18next';
import { localeTag } from "../utils/format.js";
import { notificationTarget, notificationText, notificationTitle, openLabel, reasonOf } from "../utils/notifications.js";
import { openTarget } from "../utils/navigation.js";
import { loadFailed } from "../utils/load-failed.js";

export default function NotificationBell({ shell = null }) {
    const { t } = useTranslation();
    const [unreadCount, setUnreadCount] = useState(0);
    const [notifications, setNotifications] = useState([]);
    const [isOpen, setIsOpen] = useState(false);
    const [loading, setLoading] = useState(false);
    const dropdownRef = useRef(null);

    // Polling for the count
    useEffect(() => {
        const fetchCount = async () => {
            try {
                if (librepm.hasCurrentUser()) {
                    const count = await librepm.notificationsCount();
                    setUnreadCount(count);
                }
            } catch (e) {
                console.error("Error fetching notifications:", e);
            }
        };

        fetchCount();
        const interval = setInterval(fetchCount, 30000); // 30 seconds

        return () => clearInterval(interval);
    }, []);

    // Close dropdown if clicking outside
    useEffect(() => {
        const handleClickOutside = (event) => {
            if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
                setIsOpen(false);
            }
        };
        document.addEventListener("mousedown", handleClickOutside);
        return () => document.removeEventListener("mousedown", handleClickOutside);
    }, []);

    // Escape closes the list and gives focus back to the bell.
    const bellRef = useRef(null);
    useEffect(() => {
        if (!isOpen) return undefined;
        const close = (event) => {
            if (event.key !== "Escape") return;
            setIsOpen(false);
            bellRef.current?.focus();
        };
        document.addEventListener("keydown", close);
        return () => document.removeEventListener("keydown", close);
    }, [isOpen]);

    const toggleDropdown = async () => {
        if (!isOpen) {
            setIsOpen(true);
            loadNotifications();
        } else {
            setIsOpen(false);
        }
    };

    const loadNotifications = async () => {
        try {
            setLoading(true);
            const list = await librepm.notificationsUnread();
            setNotifications(list);
        } catch (e) {
            console.error("Error loading notification list:", e);
            loadFailed();
        } finally {
            setLoading(false);
        }
    };

    const markAsRead = async (id) => {
        try {
            await librepm.notificationsMarkRead(id);
            setNotifications(prev => prev.filter(n => n.id !== id));
            setUnreadCount(prev => Math.max(0, prev - 1));
        } catch (e) {
            toast.error(t("Error"));
        }
    };

    const markAllRead = async () => {
        try {
            await librepm.notificationsMarkAllRead();
            setNotifications([]);
            setUnreadCount(0);
            setIsOpen(false);
            toast.success(t("All notifications marked as read"));
        } catch (e) {
            toast.error(t("Error"));
        }
    };

    // Opens what the notification is about, in its project.
    const openNotification = (n) => {
        setIsOpen(false);
        markAsRead(n.id);
        openTarget(shell, notificationTarget(n));
    };

    const showAll = () => {
        setIsOpen(false);
        shell.navigate("notifications");
    };

    return (
        <div className="position-relative" ref={dropdownRef}>
            <button
                ref={bellRef}
                type="button"
                className="btn jl-cmd-btn position-relative"
                onClick={toggleDropdown}
                title={t("Notifications")}
                aria-label={t("Notifications")}
                aria-expanded={isOpen}
            >
                <i className="bi bi-bell" aria-hidden="true"></i>
                {unreadCount > 0 && (
                    <span className="position-absolute badge rounded-pill bg-danger notification-badge">
                        {unreadCount > 99 ? '99+' : unreadCount}
                    </span>
                )}
            </button>

            {isOpen && (
                <div className="card position-absolute end-0 mt-2 notification-popover" role="region" aria-label={t("Notifications")}>
                    <div className="card-header d-flex justify-content-between align-items-center py-2">
                        <h6 className="mb-0 fw-bold small">{t("Notifications")}</h6>
                        {notifications.length > 0 && (
                            <button className="btn btn-link btn-sm p-0 text-decoration-none small" onClick={markAllRead}>
                                {t("Mark all as read")}
                            </button>
                        )}
                    </div>
                    <div className="list-group list-group-flush notification-popover-list">
                        {loading ? (
                            <div className="p-3 text-center text-muted small">{t("Loading...")}</div>
                        ) : notifications.length === 0 ? (
                            <div className="p-3 text-center text-muted small">{t("No new notifications")}</div>
                        ) : (
                            notifications.map(n => (
                                <div key={n.id} className="list-group-item list-group-item-action p-3">
                                    <div className="d-flex w-100 justify-content-between mb-1 align-items-center">
                                        <div className="d-flex align-items-center gap-2">
                                            <i className={`bi ${reasonOf(n.type).icon} notification-icon`} aria-hidden="true"></i>
                                            <small className="fw-bold">{notificationTitle(n, t)}</small>
                                        </div>
                                        <small className="text-muted notification-popover-time">
                                            {new Date(n.createdAt).toLocaleString(localeTag(), {day: 'numeric', month: 'short', hour: '2-digit', minute:'2-digit'})}
                                        </small>
                                    </div>
                                    <p className="mb-1 small text-break ps-4">{notificationText(n, t)}</p>
                                    <div className="mt-2 d-flex justify-content-end gap-2">
                                        {shell && notificationTarget(n) && (
                                            <button type="button" className="btn btn-sm btn-outline-primary notification-popover-action" onClick={(e) => { e.stopPropagation(); openNotification(n); }}>
                                                {openLabel(n, t)}
                                            </button>
                                        )}
                                        <button type="button" className="btn btn-sm btn-outline-secondary notification-popover-action" onClick={(e) => { e.stopPropagation(); markAsRead(n.id); }}>
                                            {t("Mark as read")}
                                        </button>
                                    </div>
                                </div>
                            ))
                        )}
                    </div>
                    {shell && (
                        <div className="card-footer py-2 text-center">
                            <button type="button" className="btn btn-link btn-sm p-0 text-decoration-none small" onClick={showAll}>
                                {t("notifications.all")}
                            </button>
                        </div>
                    )}
                </div>
            )}
        </div>
    );
}

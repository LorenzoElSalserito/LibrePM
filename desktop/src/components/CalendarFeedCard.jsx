import { useCallback, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { localeTag, labelled } from "../utils/format.js";

/**
 * The personal calendar feed (iCal): the link to subscribe to from another calendar, a new link that replaces the
 * old one, and the switch that turns the feed off. A feed that is off answers nothing until a new link is made.
 */
export default function CalendarFeedCard() {
    const { t } = useTranslation();
    const modal = useModal();
    const [feed, setFeed] = useState(null);
    const [busy, setBusy] = useState(false);

    const load = useCallback(async () => {
        try {
            setFeed(await librepm.getCalendarToken());
        } catch (error) {
            toast.error(labelled(t("Could not load the calendar link"), error.message));
        }
    }, [t]);
    useEffect(() => { load(); }, [load]);

    const run = async (call, done) => {
        setBusy(true);
        try {
            setFeed(await call());
            toast.success(done);
        } catch (error) {
            toast.error(labelled(t("The calendar link could not be changed"), error.message));
        } finally {
            setBusy(false);
        }
    };
    const regenerate = async () => {
        if (!feed?.revoked) {
            const ok = await modal.confirm({ title: t("Make a new link?"),
                message: t("The current link stops working: calendars subscribed to it must use the new one."), danger: true, confirmLabel: t("Regenerate Token") });
            if (!ok) return;
        }
        run(() => librepm.regenerateCalendarToken(), feed?.revoked ? t("Calendar feed turned on") : t("Token regenerated"));
    };
    const revoke = async () => {
        const ok = await modal.confirm({ title: t("Turn off the calendar feed?"),
            message: t("The link stops working at once. You can make a new one later."), danger: true, confirmLabel: t("Turn off") });
        if (ok) run(() => librepm.revokeCalendarToken(), t("Calendar feed turned off"));
    };

    const url = feed?.token ? `${librepm.getApiUrl()}/calendar/feed/${feed.token}.ics` : "";
    const copy = async () => {
        try {
            await navigator.clipboard.writeText(url);
            toast.success(t("Copied to clipboard"));
        } catch {
            toast.error(t("Copy failed"));
        }
    };

    return (
        <div className="card mb-4" data-testid="calendar-feed">
            <div className="card-header">
                <h2><i className="bi bi-calendar-check me-2" aria-hidden="true"></i>{t("External Calendar (iCal)")}</h2>
            </div>
            <div className="card-body">
                <p className="small text-muted">
                    {t("Use this link to sync your tasks and the milestones of your projects with Google Calendar, Outlook or Apple Calendar.")}
                </p>
                {feed?.revoked ? (
                    <p className="small mb-3" role="status">{t("The calendar feed is off: no link works.")}</p>
                ) : (
                    <>
                        <div className="input-group mb-2">
                            <input aria-label={t("Calendar link")} type="text" className="form-control" value={url} readOnly
                                onFocus={(e) => e.target.select()} />
                            <button type="button" className="btn btn-outline-secondary" onClick={copy} disabled={!url}>
                                <i className="bi bi-clipboard me-1" aria-hidden="true"></i>{t("Copy")}
                            </button>
                        </div>
                        {feed?.lastAccessedAt && (
                            <p className="small text-muted">
                                {t("Last read by a calendar: {{when}}", { when: new Date(feed.lastAccessedAt).toLocaleString(localeTag()) })}
                            </p>
                        )}
                    </>
                )}
                <div className="d-flex flex-wrap gap-2">
                    <button type="button" className="btn btn-sm btn-outline-primary" onClick={regenerate} disabled={busy || !feed}>
                        <i className="bi bi-arrow-repeat me-1" aria-hidden="true"></i>
                        {feed?.revoked ? t("Turn on with a new link") : t("Regenerate Token")}
                    </button>
                    {feed && !feed.revoked && (
                        <button type="button" className="btn btn-sm btn-outline-danger" onClick={revoke} disabled={busy}>
                            <i className="bi bi-x-circle me-1" aria-hidden="true"></i>{t("Turn off the feed")}
                        </button>
                    )}
                </div>
            </div>
        </div>
    );
}

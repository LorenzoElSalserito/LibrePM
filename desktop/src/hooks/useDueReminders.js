import { useEffect } from "react";
import { toast } from "react-toastify";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { dayLabel } from "../utils/format.js";

const EVERY_MINUTE = 60_000;

/**
 * Asks the backend once a minute for the task and obligation reminders that came due. Each one arrives once: as a system
 * notification in the desktop app and as a message in the window (the bell keeps it too), as the person's
 * notification preferences for deadlines allow.
 */
export function useDueReminders(userId) {
    const { t } = useTranslation();
    useEffect(() => {
        if (!userId) return undefined;
        let stopped = false;
        const check = async () => {
            let due;
            try {
                due = await librepm.remindersDue();
            } catch {
                return; // backend not reachable yet: the next minute tries again
            }
            if (stopped || !Array.isArray(due)) return;
            for (const reminder of due) {
                // The person's notification preferences for deadlines decide where it shows.
                const text = reminder.obligationId
                    ? t("Obligation due on {{date}}: {{title}}", { date: dayLabel(reminder.deadline), title: reminder.title })
                    : t("Reminder: {{title}}", { title: reminder.title });
                if (reminder.desktop) window.librepm?.showNotification?.(t("Reminder"), reminder.obligationId ? text : reminder.title);
                if (reminder.inApp) toast.info(text);
            }
        };
        const first = setTimeout(check, 3_000);
        const timer = setInterval(check, EVERY_MINUTE);
        return () => {
            stopped = true;
            clearTimeout(first);
            clearInterval(timer);
        };
    }, [userId, t]);
}

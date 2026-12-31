import i18n from "../i18n.js";
import { toast } from "react-toastify";

/** Says that something could not be read, once however many reads fail together: an empty list would look like no data. */
export const loadFailed = () => toast.error(i18n.t("Error loading data"), { toastId: "load-failed" });

/** Says that a text left behind could not be saved: it is there again when its record opens. */
export const textKept = (error) => toast.error(i18n.t("textKept", { reason: error.message }));

/** For a read that fills one part of a page. What the person may not read, or is gone, adds nothing; any other failure is said. */
export const orEmpty = (empty) => (error) => {
    if (error.status !== 403 && error.status !== 404) loadFailed();
    return empty;
};

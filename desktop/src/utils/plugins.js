/** What each plugin permission lets the plugin do, as the interface says it. */
export const PERMISSIONS = {
    task_fields: "Add its own fields to tasks",
    task_types: "Add task types built on the existing ones",
    task_views: "Add saved lists of tasks",
};

/** The text of a plugin label in the interface language, or in English. */
export function localized(label, language) {
    if (!label) return "";
    return label[String(language || "en").slice(0, 2)] ?? label.en ?? "";
}

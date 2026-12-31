/** Texts of the templates that come with LibrePM, in the reader's language; other templates keep their author's words. */
export function templateText(t, template, field) {
    return t(`systemTemplate.${template.id}.${field}`, { defaultValue: template[field] || "" });
}

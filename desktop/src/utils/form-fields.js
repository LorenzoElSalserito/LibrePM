// Field descriptors for the generated form renderer (components/SchemaForm.jsx). The metamodel
// (src/generated/metamodel) and the plugin manifests describe their fields in the same shape, so one
// renderer and one validation serve both.

import { localized } from "./plugins.js";

/** The input components the renderer draws; every `ui.component` of the metamodel is one of them. */
export const COMPONENTS = ["TextInput", "TextArea", "MarkdownEditor", "NumberInput", "DateInput", "DatePicker", "DateTimePicker", "Checkbox", "Select"];

const PLUGIN_COMPONENT = { text: "TextInput", number: "NumberInput", date: "DateInput", boolean: "Checkbox", choice: "Select" };
const LONG_TEXT = 200;

/**
 * @typedef {object} FormField
 * @property {string} name
 * @property {string} label
 * @property {string} [help]
 * @property {string} component one of COMPONENTS
 * @property {boolean} required
 * @property {number | null} maxLength
 * @property {number | null} min
 * @property {number | null} max
 * @property {boolean} integer
 * @property {Array<{ value: string, label: string }>} options
 */

/** A field of a generated metamodel schema as the renderer draws it. */
export function fromMetamodel(field, language) {
    return {
        name: field.name,
        label: localized(field.label, language) || field.name,
        component: field.ui?.component ?? "TextInput",
        required: field.required,
        maxLength: field.maxLength,
        min: field.min,
        max: field.max,
        integer: field.type === "integer",
        options: (field.values ?? []).map((value) => ({ value, label: value })),
    };
}

/** A field of a plugin manifest as the renderer draws it. */
export function fromPlugin(field, language) {
    const component = field.type === "text" && field.maxLength > LONG_TEXT ? "TextArea" : PLUGIN_COMPONENT[field.type];
    return {
        name: field.key,
        label: localized(field.label, language),
        help: localized(field.help, language) || undefined,
        component,
        required: false,
        maxLength: field.type === "text" ? field.maxLength : null,
        min: field.min ?? null,
        max: field.max ?? null,
        integer: Boolean(field.integer),
        options: (field.choices ?? []).map((choice) => ({ value: choice.key, label: localized(choice.label, language) })),
    };
}

/**
 * The plugin fields that apply to a task with the given plugin type (null: none): a field listed by some
 * type applies only to tasks of those types, a field in no type to every task.
 */
export function pluginFieldsFor(manifest, typeKey) {
    const typed = new Set((manifest.types ?? []).flatMap((type) => type.fields ?? []));
    const own = new Set((manifest.types ?? []).find((type) => type.key === typeKey)?.fields ?? []);
    return (manifest.fields ?? []).filter((field) => !typed.has(field.key) || own.has(field.key));
}

/** The plugins on in the project that add something to a task of this base type. */
export function pluginsForTask(plugins, baseType) {
    return plugins.filter((plugin) => pluginTypesFor(plugin, baseType).length > 0 || pluginFieldsFor(plugin, null).length > 0);
}

/** The plugin types a task of the given base type can take. */
export function pluginTypesFor(manifest, baseType) {
    return (manifest.types ?? []).filter((type) => type.baseType === baseType);
}

const empty = (value) => value === undefined || value === null || (typeof value === "string" && value.trim() === "");

/**
 * Checks values against their descriptors. Lengths count UTF-16 units, as the backend does.
 * @returns {Record<string, { code: "required" | "maxLength" | "min" | "max" | "integer" | "number" | "values", limit?: number }>}
 */
export function validateFields(fields, values) {
    const errors = {};
    for (const field of fields) {
        const value = values[field.name];
        if (empty(value)) {
            if (field.required) errors[field.name] = { code: "required" };
            continue;
        }
        if (field.component === "NumberInput") {
            if (typeof value !== "number" || !Number.isFinite(value)) errors[field.name] = { code: "number" };
            else if (field.integer && !Number.isInteger(value)) errors[field.name] = { code: "integer" };
            else if (field.min !== null && value < field.min) errors[field.name] = { code: "min", limit: field.min };
            else if (field.max !== null && value > field.max) errors[field.name] = { code: "max", limit: field.max };
        } else if (typeof value === "string" && field.maxLength !== null && value.trim().length > field.maxLength) {
            errors[field.name] = { code: "maxLength", limit: field.maxLength };
        } else if (field.component === "Select" && field.options.length > 0 && !field.options.some((option) => option.value === value)) {
            errors[field.name] = { code: "values" };
        }
    }
    return errors;
}

/** The changes to send for one plugin: only the values that differ from the stored ones, null for a cleared one. */
export function changedValues(fields, stored, draft) {
    const changes = {};
    for (const name of fields) {
        const before = stored[name] ?? null;
        const after = empty(draft[name]) ? null : typeof draft[name] === "string" ? draft[name].trim() : draft[name];
        if (before !== after) changes[name] = after;
    }
    return changes;
}

/** The message of a validation error of utils/form-fields.js. */
export function fieldErrorText(t, error) {
    switch (error?.code) {
        case "required": return t("This field is required.");
        case "maxLength": return t("At most {{limit}} characters.", { limit: error.limit });
        case "min": return t("At least {{limit}}.", { limit: error.limit });
        case "max": return t("At most {{limit}}.", { limit: error.limit });
        case "integer": return t("A whole number.");
        case "number": return t("A number.");
        case "values": return t("Choose one of the options.");
        default: return null;
    }
}

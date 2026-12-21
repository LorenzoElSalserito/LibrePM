// Client-side validation driven by the generated metamodel (src/generated/metamodel). The backend
// applies the same limits through its generated constants, so the two sides cannot drift apart.

/**
 * @typedef {{ code: "required" | "maxLength" | "min" | "max" | "values", limit?: number }} FieldError
 */

/**
 * Checks the given fields of a draft against a generated schema.
 * Text is required when it has non-blank content. Lengths count UTF-16 units, as Jakarta @Size does on
 * the backend, so the client never accepts a value the API rejects.
 * @param {{ fields: ReadonlyArray<{ name: string, type: string, required: boolean, maxLength: number | null,
 *   min: number | null, max: number | null, values: ReadonlyArray<string> }> }} schema
 * @param {Record<string, unknown>} draft
 * @param {ReadonlyArray<string>} names fields to check
 * @returns {Record<string, FieldError>} one error per invalid field
 */
export function validateDraft(schema, draft, names) {
    /** @type {Record<string, FieldError>} */
    const errors = {};
    for (const name of names) {
        const field = schema.fields.find((candidate) => candidate.name === name);
        if (!field) throw new Error(`Unknown schema field: ${name}`);
        const value = draft[name];
        const empty = value === undefined || value === null || (typeof value === "string" && value.trim() === "");
        if (empty) {
            if (field.required) errors[name] = { code: "required" };
            continue;
        }
        if (typeof value === "string" && field.maxLength !== null && value.length > field.maxLength) {
            errors[name] = { code: "maxLength", limit: field.maxLength };
        } else if (typeof value === "number" && field.min !== null && value < field.min) {
            errors[name] = { code: "min", limit: field.min };
        } else if (typeof value === "number" && field.max !== null && value > field.max) {
            errors[name] = { code: "max", limit: field.max };
        } else if (field.values.length > 0 && !field.values.includes(String(value))) {
            errors[name] = { code: "values" };
        }
    }
    return errors;
}

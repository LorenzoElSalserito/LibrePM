package com.lorenzodm.librepm.codegen;

import java.util.List;
import java.util.Map;

/**
 * One field of an {@link EntitySchema}.
 *
 * @param name        API/JSON name (camelCase)
 * @param column      database column (snake_case)
 * @param type        value type
 * @param required    value mandatory on create
 * @param maxLength   maximum characters for textual types, or {@code null}
 * @param min         minimum for numeric types, or {@code null}
 * @param max         maximum for numeric types, or {@code null}
 * @param values      allowed values for {@link FieldType#ENUM}
 * @param target      referenced entity for {@link FieldType#RELATION}
 * @param targetTable referenced table for {@link FieldType#RELATION}
 * @param privacy     privacy class (PRD: {@code personal_data}, {@code project_content}), or {@code null}
 * @param label       display name per language
 * @param ui          form rendering hints
 */
public record FieldSchema(
        String name,
        String column,
        FieldType type,
        boolean required,
        Integer maxLength,
        Long min,
        Long max,
        List<String> values,
        String target,
        String targetTable,
        String privacy,
        Map<String, String> label,
        Ui ui
) {
    /** @param component form control, @param section detail section the control belongs to */
    public record Ui(String component, String section) {}
}

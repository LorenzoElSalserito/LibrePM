package com.lorenzodm.librepm.codegen;

import java.util.List;
import java.util.Map;

/**
 * Declarative description of one LibrePM domain entity, read from {@code schemas/**.yaml}.
 *
 * @param module        functional module, e.g. {@code work_items}
 * @param version       schema format version (only 1 is defined)
 * @param entity        Java-side entity name, e.g. {@code Task}
 * @param workItemType  WorkItem type this entity represents, or {@code null}
 * @param table         database table
 * @param migration     {@link Migration#EXISTING}: the table belongs to the Flyway history and is only
 *                      checked for drift; {@link Migration#CREATE}: the generator writes its DDL
 * @param label         display name per language
 * @param fields        declared fields, in form order
 */
public record EntitySchema(
        String module,
        int version,
        String entity,
        String workItemType,
        String table,
        Migration migration,
        Map<String, String> label,
        List<FieldSchema> fields
) {
    public enum Migration { EXISTING, CREATE }

    public FieldSchema field(String name) {
        return fields.stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(entity + " has no field " + name));
    }
}

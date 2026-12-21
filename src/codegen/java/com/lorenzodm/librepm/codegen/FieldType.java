package com.lorenzodm.librepm.codegen;

import java.util.Locale;

/** Value types a schema field may declare. */
public enum FieldType {
    STRING, TEXT, MARKDOWN, INTEGER, DECIMAL, BOOLEAN, DATE, DATETIME, ENUM, RELATION;

    public boolean textual() {
        return this == STRING || this == TEXT || this == MARKDOWN;
    }

    public boolean numeric() {
        return this == INTEGER || this == DECIMAL;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    static FieldType parse(String raw) {
        for (FieldType type : values()) {
            if (type.key().equals(raw)) return type;
        }
        throw new SchemaException("unknown field type '" + raw + "'");
    }
}

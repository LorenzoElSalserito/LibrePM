package com.lorenzodm.librepm.codegen;

import java.util.stream.Collectors;

/**
 * Emits one deterministic, valid JSON draft per schema. Relations are left out: fixtures must not
 * depend on identifiers of a particular database. Every other field gets a fixed sample that satisfies
 * its constraints (within length and range, first enum value).
 */
final class FixtureGenerator {
    private FixtureGenerator() {}

    static String generate(EntitySchema schema) {
        String body = schema.fields().stream()
                .filter(f -> f.type() != FieldType.RELATION)
                .map(f -> "  " + Names.jsString(f.name()) + ": " + value(f))
                .collect(Collectors.joining(",\n"));
        return "{\n" + body + "\n}\n";
    }

    private static String value(FieldSchema field) {
        return switch (field.type()) {
            case STRING, TEXT, MARKDOWN -> Names.jsString(text(field));
            case INTEGER -> String.valueOf(field.min() != null ? field.min() : field.max() != null ? Math.min(field.max(), 90) : 90);
            case DECIMAL -> decimal(field);
            case BOOLEAN -> "true";
            case DATE -> "\"2026-01-15\"";
            case DATETIME -> "\"2026-01-15T09:30:00\"";
            case ENUM -> Names.jsString(field.values().get(0));
            case RELATION -> throw new IllegalStateException("relations are not part of fixtures");
        };
    }

    /** A fractional value proves the decimal part survives; it is clamped to max when the range is narrower. */
    private static String decimal(FieldSchema field) {
        long base = field.min() != null ? field.min() : field.max() != null ? Math.min(field.max() - 1, 1) : 1;
        double value = base + 0.5;
        if (field.max() != null && value > field.max()) value = field.max();
        return java.math.BigDecimal.valueOf(value).toPlainString();
    }

    /** Accented, escaped and multi-line text proves the round trip keeps characters intact. */
    private static String text(FieldSchema field) {
        String base = field.label().get("it") + " — àèìòù <&> \"citazione\"";
        if (field.type() != FieldType.STRING) base += "\nseconda riga";
        if (field.maxLength() != null && base.length() > field.maxLength()) base = base.substring(0, field.maxLength());
        return base;
    }
}

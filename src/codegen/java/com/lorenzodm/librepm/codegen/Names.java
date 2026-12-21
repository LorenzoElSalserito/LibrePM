package com.lorenzodm.librepm.codegen;

import java.util.Locale;

final class Names {
    private Names() {}

    /** {@code estimatedEffortHours} → {@code ESTIMATED_EFFORT_HOURS}. */
    static String constant(String camel) {
        return camel.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
    }

    /** {@code Task} → {@code task}; {@code RiskNote} → {@code riskNote}. */
    static String fileStem(String entity) {
        return Character.toLowerCase(entity.charAt(0)) + entity.substring(1);
    }

    static String jsString(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }
}

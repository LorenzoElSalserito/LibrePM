package com.lorenzodm.librepm.service.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.Set;

/**
 * A saved report (a saved view of type REPORT): which report, its format, its period and whether it is a favourite.
 * Checked when it is saved so that opening it later asks the server only for what it can serve.
 */
public final class ReportViews {

    private static final Set<String> KINDS = Set.of("budget", "time-cost", "grants", "portfolio");
    private static final Set<String> FIELDS = Set.of("kind", "format", "from", "to", "favorite");
    private static final ObjectMapper JSON = new ObjectMapper();

    private ReportViews() {
    }

    /** The filters as stored: an object with the known fields only; the portfolio has no project, the others one. */
    public static String validate(String filters, String projectId) {
        try {
            JsonNode node = filters == null ? null : JSON.readTree(filters);
            if (!(node instanceof ObjectNode object)) throw invalid();
            for (Iterator<String> names = object.fieldNames(); names.hasNext(); ) if (!FIELDS.contains(names.next())) throw invalid();
            String kind = text(object, "kind");
            if (kind == null || !KINDS.contains(kind)) throw invalid();
            if (kind.equals("portfolio") != (projectId == null)) throw invalid();
            String format = text(object, "format");
            if (format != null) ReportFormat.parse(format);
            LocalDate from = date(object, "from");
            LocalDate to = date(object, "to");
            if (!kind.equals("time-cost") && (from != null || to != null)) throw invalid();
            if (from != null && to != null && to.isBefore(from)) throw invalid();
            if (object.has("favorite") && !object.get("favorite").isBoolean()) throw invalid();
            return JSON.writeValueAsString(object);
        } catch (Exception e) { // unreadable JSON, a wrong type or an unknown format: one answer for all
            throw invalid();
        }
    }

    private static String text(ObjectNode object, String field) {
        JsonNode value = object.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.isTextual()) throw invalid();
        return value.asText();
    }

    private static LocalDate date(ObjectNode object, String field) {
        String value = text(object, field);
        if (value == null) return null;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw invalid();
        }
    }

    private static BadRequestException invalid() {
        return new BadRequestException("REPORT_VIEW_INVALID");
    }
}

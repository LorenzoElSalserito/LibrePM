package com.lorenzodm.librepm.service.report;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * CSV (RFC 4180, UTF-8 with a byte order mark so spreadsheet programs read accents): the title and facts, then each
 * section after an empty line with its title and header. Numbers plain with a dot, percentages in points, dates ISO,
 * the currency in the header; text that a program would run as a formula starts with an apostrophe.
 */
final class CsvReportWriter {

    private CsvReportWriter() {
    }

    static byte[] write(Report report) {
        StringBuilder out = new StringBuilder("﻿");
        line(out, List.of(ReportText.line(report.title())));
        for (Report.Fact fact : report.facts()) line(out, List.of(ReportText.clean(fact.label()), ReportText.clean(fact.value())));
        for (Report.Section section : report.sections()) {
            out.append("\r\n");
            line(out, List.of(ReportText.line(section.title())));
            List<String> header = new ArrayList<>();
            for (Report.Column column : section.columns()) {
                String name = ReportText.line(column.header());
                header.add(switch (column.kind()) {
                    case MONEY -> name + " (" + column.currency() + ")";
                    case PERCENT -> name + " (%)";
                    case HOURS -> name + " (h)";
                    default -> name;
                });
            }
            line(out, header);
            for (List<Object> row : section.rows()) {
                List<String> cells = new ArrayList<>(row.size());
                for (Object cell : row) {
                    cells.add(cell == null ? "" : cell instanceof String text ? ReportText.clean(text)
                            : cell instanceof LocalDate date ? date.toString() : ReportText.plain((Number) cell));
                }
                line(out, cells, row);
            }
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void line(StringBuilder out, List<String> cells) {
        line(out, cells, null);
    }

    /** Text cells (all of them in titles and facts) are neutralised; numbers and dates are written as they are. */
    private static void line(StringBuilder out, List<String> cells, List<Object> source) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) out.append(',');
            boolean text = source == null || source.get(i) instanceof String;
            String value = text ? ReportText.neutral(cells.get(i)) : cells.get(i);
            if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0 || value.indexOf('\n') >= 0) {
                out.append('"').append(value.replace("\"", "\"\"")).append('"');
            } else {
                out.append(value);
            }
        }
        out.append("\r\n");
    }
}

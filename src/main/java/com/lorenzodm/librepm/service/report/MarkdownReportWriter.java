package com.lorenzodm.librepm.service.report;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/**
 * Markdown: a heading, the facts as a list, a table per section with values formatted in the report's language.
 * Characters that would make links, emphasis, HTML or new table cells are escaped; a cell stays on one line.
 */
final class MarkdownReportWriter {

    private MarkdownReportWriter() {
    }

    static byte[] write(Report report, Locale locale) {
        StringBuilder out = new StringBuilder();
        out.append("# ").append(escape(ReportText.line(report.title()))).append("\n\n");
        for (Report.Fact fact : report.facts()) {
            out.append("- **").append(escape(ReportText.line(fact.label()))).append(":** ").append(escape(ReportText.line(fact.value()))).append('\n');
        }
        for (Report.Section section : report.sections()) {
            out.append("\n## ").append(escape(ReportText.line(section.title()))).append("\n\n|");
            for (Report.Column column : section.columns()) out.append(' ').append(escape(ReportText.line(column.header()))).append(" |");
            out.append("\n|");
            for (Report.Column column : section.columns()) out.append(column.kind() == Report.Kind.TEXT ? " --- |" : " ---: |");
            out.append('\n');
            for (List<Object> row : section.rows()) {
                out.append('|');
                for (int i = 0; i < row.size(); i++) {
                    out.append(' ').append(escape(ReportText.human(section.columns().get(i), row.get(i), locale).replace('\n', ' '))).append(" |");
                }
                out.append('\n');
            }
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '&' -> out.append("&amp;");
                case '\\', '`', '*', '_', '[', ']', '(', ')', '#', '|', '!', '~' -> out.append('\\').append(c);
                default -> out.append(c);
            }
        }
        return out.toString();
    }
}

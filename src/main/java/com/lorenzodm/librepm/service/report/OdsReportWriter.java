package com.lorenzodm.librepm.service.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipOutputStream;

/**
 * OpenDocument spreadsheet: a first sheet with the title and the facts, then one sheet per section with its header and
 * typed cells (float, currency, percentage, date). Text is always a string value, never a formula.
 */
final class OdsReportWriter {

    private static final String MIME = "application/vnd.oasis.opendocument.spreadsheet";

    private OdsReportWriter() {
    }

    static byte[] write(Report report) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            ZipParts.stored(zip, "mimetype", MIME);
            ZipParts.text(zip, "META-INF/manifest.xml", out -> out.write("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0" manifest:version="1.3">
                    <manifest:file-entry manifest:full-path="/" manifest:version="1.3" manifest:media-type="%s"/>
                    <manifest:file-entry manifest:full-path="content.xml" manifest:media-type="text/xml"/>
                    <manifest:file-entry manifest:full-path="styles.xml" manifest:media-type="text/xml"/>
                    <manifest:file-entry manifest:full-path="meta.xml" manifest:media-type="text/xml"/>
                    </manifest:manifest>
                    """.formatted(MIME)));
            ZipParts.text(zip, "styles.xml", out -> out.write("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <office:document-styles xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" office:version="1.3"/>
                    """));
            ZipParts.text(zip, "meta.xml", out -> out.write("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <office:document-meta xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:meta="urn:oasis:names:tc:opendocument:xmlns:meta:1.0" office:version="1.3">
                    <office:meta><meta:generator>LibrePM</meta:generator><dc:title>%s</dc:title></office:meta>
                    </office:document-meta>
                    """.formatted(ReportText.xml(ReportText.line(report.title())))));
            ZipParts.text(zip, "content.xml", out -> content(out, report));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    private static void content(Writer out, Report report) throws IOException {
        Set<String> currencies = new LinkedHashSet<>();
        report.sections().forEach(s -> s.columns().forEach(c -> { if (c.currency() != null) currencies.add(c.currency()); }));
        out.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<office:document-content"
                + " xmlns:office=\"urn:oasis:names:tc:opendocument:xmlns:office:1.0\""
                + " xmlns:table=\"urn:oasis:names:tc:opendocument:xmlns:table:1.0\""
                + " xmlns:text=\"urn:oasis:names:tc:opendocument:xmlns:text:1.0\""
                + " xmlns:style=\"urn:oasis:names:tc:opendocument:xmlns:style:1.0\""
                + " xmlns:fo=\"urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0\""
                + " xmlns:number=\"urn:oasis:names:tc:opendocument:xmlns:datastyle:1.0\" office:version=\"1.3\">\n<office:automatic-styles>\n");
        out.write("<number:number-style style:name=\"N-int\"><number:number number:decimal-places=\"0\" number:min-integer-digits=\"1\" number:grouping=\"true\"/></number:number-style>\n");
        out.write("<number:number-style style:name=\"N-dec\"><number:number number:decimal-places=\"2\" number:min-integer-digits=\"1\" number:grouping=\"true\"/></number:number-style>\n");
        out.write("<number:percentage-style style:name=\"N-pct\"><number:number number:decimal-places=\"1\" number:min-integer-digits=\"1\"/><number:text>%</number:text></number:percentage-style>\n");
        out.write("<number:date-style style:name=\"N-date\"><number:year number:style=\"long\"/><number:text>-</number:text><number:month number:style=\"long\"/><number:text>-</number:text><number:day number:style=\"long\"/></number:date-style>\n");
        for (String currency : currencies) {
            out.write("<number:currency-style style:name=\"N-" + currency + "\"><number:number number:decimal-places=\"2\" number:min-integer-digits=\"1\" number:grouping=\"true\"/>"
                    + "<number:text> </number:text><number:currency-symbol>" + currency + "</number:currency-symbol></number:currency-style>\n");
        }
        for (String name : List.of("int", "dec", "pct", "date")) {
            out.write("<style:style style:name=\"C-" + name + "\" style:family=\"table-cell\" style:data-style-name=\"N-" + name + "\"/>\n");
        }
        for (String currency : currencies) {
            out.write("<style:style style:name=\"C-" + currency + "\" style:family=\"table-cell\" style:data-style-name=\"N-" + currency + "\"/>\n");
        }
        out.write("<style:style style:name=\"C-head\" style:family=\"table-cell\"><style:text-properties fo:font-weight=\"bold\"/></style:style>\n");
        out.write("<style:style style:name=\"C-title\" style:family=\"table-cell\"><style:text-properties fo:font-weight=\"bold\" fo:font-size=\"14pt\"/></style:style>\n");
        out.write("<style:style style:name=\"C-note\" style:family=\"table-cell\"><style:text-properties fo:font-style=\"italic\"/></style:style>\n");
        out.write("</office:automatic-styles>\n<office:body><office:spreadsheet>\n");

        List<String> wanted = new ArrayList<>();
        wanted.add(report.title());
        report.sections().forEach(s -> wanted.add(s.title()));
        List<String> names = ReportText.sheetNames(wanted);

        out.write("<table:table table:name=\"" + ReportText.xml(names.get(0)) + "\"><table:table-column table:number-columns-repeated=\"2\"/>\n");
        out.write("<table:table-row>");
        text(out, ReportText.line(report.title()), "C-title");
        out.write("</table:table-row>\n");
        for (Report.Fact fact : report.facts()) {
            out.write("<table:table-row>");
            text(out, ReportText.clean(fact.label()), "C-head");
            text(out, ReportText.clean(fact.value()), null);
            out.write("</table:table-row>\n");
        }
        if (report.notice() != null) {
            Report.Notice notice = report.notice();
            out.write("<table:table-row/>\n<table:table-row>");
            text(out, ReportText.line(notice.heading()), "C-head");
            out.write("</table:table-row>\n");
            for (Report.Fact fact : notice.facts()) {
                out.write("<table:table-row>");
                text(out, ReportText.clean(fact.label()), "C-head");
                text(out, ReportText.clean(fact.value()), null);
                out.write("</table:table-row>\n");
            }
            out.write("<table:table-row>");
            text(out, ReportText.clean(notice.clause()), "C-note");
            out.write("</table:table-row>\n");
        }
        out.write("</table:table>\n");

        for (int s = 0; s < report.sections().size(); s++) {
            Report.Section section = report.sections().get(s);
            out.write("<table:table table:name=\"" + ReportText.xml(names.get(s + 1)) + "\"><table:table-column table:number-columns-repeated=\""
                    + section.columns().size() + "\"/>\n<table:table-header-rows><table:table-row>");
            for (Report.Column column : section.columns()) text(out, ReportText.line(column.header()), "C-head");
            out.write("</table:table-row></table:table-header-rows>\n");
            for (List<Object> row : section.rows()) {
                out.write("<table:table-row>");
                for (int i = 0; i < row.size(); i++) cell(out, section.columns().get(i), row.get(i));
                out.write("</table:table-row>\n");
            }
            out.write("</table:table>\n");
        }
        out.write("</office:spreadsheet></office:body></office:document-content>\n");
    }

    private static void cell(Writer out, Report.Column column, Object value) throws IOException {
        if (value == null) {
            out.write("<table:table-cell/>");
        } else if (value instanceof String text) {
            text(out, ReportText.clean(text), null);
        } else if (value instanceof LocalDate date) {
            out.write("<table:table-cell table:style-name=\"C-date\" office:value-type=\"date\" office:date-value=\"" + date
                    + "\"><text:p>" + date + "</text:p></table:table-cell>");
        } else {
            Number number = (Number) value;
            String shown = ReportText.plain(number);
            switch (column.kind()) {
                case MONEY -> out.write("<table:table-cell table:style-name=\"C-" + column.currency() + "\" office:value-type=\"currency\" office:currency=\""
                        + column.currency() + "\" office:value=\"" + shown + "\"><text:p>" + shown + " " + column.currency() + "</text:p></table:table-cell>");
                case PERCENT -> {
                    String fraction = ReportText.plain(new java.math.BigDecimal(shown).movePointLeft(2));
                    out.write("<table:table-cell table:style-name=\"C-pct\" office:value-type=\"percentage\" office:value=\"" + fraction
                            + "\"><text:p>" + shown + "%</text:p></table:table-cell>");
                }
                default -> out.write("<table:table-cell table:style-name=\"" + (column.kind() == Report.Kind.INTEGER ? "C-int" : "C-dec")
                        + "\" office:value-type=\"float\" office:value=\"" + shown + "\"><text:p>" + shown + "</text:p></table:table-cell>");
            }
        }
    }

    private static void text(Writer out, String text, String style) throws IOException {
        out.write(style == null ? "<table:table-cell office:value-type=\"string\">" : "<table:table-cell table:style-name=\"" + style + "\" office:value-type=\"string\">");
        String[] lines = text.split("\n", -1);
        for (String line : lines) out.write("<text:p>" + ReportText.xml(line) + "</text:p>");
        out.write("</table:table-cell>");
    }
}

package com.lorenzodm.librepm.service.report;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.service.PdfFonts;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;

/**
 * PDF through openhtmltopdf with the embedded fonts: title, facts, a table per section with values in the report's
 * language, numbers aligned right; landscape pages when a section has many columns. A PDF is for reading, so it holds
 * fewer rows than the spreadsheets.
 */
final class PdfReportWriter {

    static final int MAX_ROWS = 5_000;

    private static final String CSS = "body{font-family:" + PdfFonts.FAMILY + ";font-size:9.5pt;color:#1f2937;line-height:1.4}"
            + "h1{font-size:18pt;font-weight:600;margin:0 0 6pt;color:#0f3d63}"
            + "h2{font-size:12.5pt;font-weight:600;color:#0f3d63;border-bottom:1pt solid #cfd8e3;padding-bottom:2pt;margin:14pt 0 6pt}"
            + "table{border-collapse:collapse;width:100%;-fs-table-paginate:paginate}thead{display:table-header-group}"
            + ".facts td{padding:1pt 8pt 1pt 0;vertical-align:top}.facts td:first-child{color:#4b5563;width:30%}"
            + ".data th,.data td{border-bottom:0.5pt solid #e5e7eb;padding:2.5pt 5pt 2.5pt 0;text-align:left;vertical-align:top}"
            + ".data th{font-weight:600;color:#4b5563}.data .num{text-align:right;white-space:nowrap}";

    private PdfReportWriter() {
    }

    static byte[] write(Report report, Locale locale) {
        long rows = report.sections().stream().mapToLong(s -> s.rows().size()).sum();
        if (rows > MAX_ROWS) throw new BadRequestException("REPORT_TOO_LARGE_FOR_PDF");
        boolean wide = report.sections().stream().anyMatch(s -> s.columns().size() > 6);
        StringBuilder h = new StringBuilder();
        h.append("<h1>").append(esc(ReportText.line(report.title()))).append("</h1>");
        if (!report.facts().isEmpty()) {
            h.append("<table class=\"facts\">");
            for (Report.Fact fact : report.facts()) {
                h.append("<tr><td>").append(esc(ReportText.line(fact.label()))).append("</td><td>").append(esc(ReportText.line(fact.value()))).append("</td></tr>");
            }
            h.append("</table>");
        }
        for (Report.Section section : report.sections()) {
            h.append("<h2>").append(esc(ReportText.line(section.title()))).append("</h2><table class=\"data\"><thead><tr>");
            for (Report.Column column : section.columns()) {
                h.append(column.kind() == Report.Kind.TEXT ? "<th>" : "<th class=\"num\">").append(esc(ReportText.line(column.header()))).append("</th>");
            }
            h.append("</tr></thead><tbody>");
            for (List<Object> row : section.rows()) {
                h.append("<tr>");
                for (int i = 0; i < row.size(); i++) {
                    Report.Column column = section.columns().get(i);
                    h.append(column.kind() == Report.Kind.TEXT ? "<td>" : "<td class=\"num\">")
                            .append(esc(ReportText.human(column, row.get(i), locale)).replace("\n", "<br/>")).append("</td>");
                }
                h.append("</tr>");
            }
            h.append("</tbody></table>");
        }
        String page = "@page{size:A4" + (wide ? " landscape" : "") + ";margin:16mm 14mm}";
        String html = "<!DOCTYPE html><html lang=\"" + esc(locale.toLanguageTag()) + "\"><head><meta charset=\"UTF-8\"/><title>"
                + esc(ReportText.line(report.title())) + "</title><style>" + page + CSS + "</style></head><body>" + h + "</body></html>";
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            PdfFonts.register(builder);
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("The report PDF could not be made", e);
        }
    }

    private static String esc(String text) {
        return ReportText.xml(text);
    }
}

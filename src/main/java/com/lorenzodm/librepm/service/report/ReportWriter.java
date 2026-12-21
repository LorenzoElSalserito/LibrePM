package com.lorenzodm.librepm.service.report;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;

/** Writes a report in one of its formats; labels come from the report, numbers and dates follow its language. */
@Service
public class ReportWriter {

    public byte[] write(Report report, ReportFormat format, Locale locale) {
        return switch (format) {
            case ODS -> OdsReportWriter.write(report);
            case XLSX -> XlsxReportWriter.write(report);
            case PDF -> PdfReportWriter.write(report, locale);
            case CSV -> CsvReportWriter.write(report);
            case MARKDOWN -> MarkdownReportWriter.write(report, locale);
        };
    }

    /** A file name safe on every system: the title without accents and symbols, the day and the extension. */
    public static String fileName(String title, java.time.LocalDate day, ReportFormat format) {
        String ascii = Normalizer.normalize(title == null ? "" : title, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "")
                .replaceAll("[^A-Za-z0-9]+", "-").replaceAll("(^-+|-+$)", "").toLowerCase(Locale.ROOT);
        if (ascii.length() > 60) ascii = ascii.substring(0, 60).replaceAll("-+$", "");
        return (ascii.isEmpty() ? "report" : ascii) + "-" + day + "." + format.extension();
    }
}

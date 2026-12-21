package com.lorenzodm.librepm.service.report;

import com.lorenzodm.librepm.api.exception.BadRequestException;

import java.util.Locale;

/** The outputs of a report, all written offline without services or extra libraries. */
public enum ReportFormat {
    ODS("application/vnd.oasis.opendocument.spreadsheet", "ods"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx"),
    PDF("application/pdf", "pdf"),
    CSV("text/csv;charset=UTF-8", "csv"),
    MARKDOWN("text/markdown;charset=UTF-8", "md");

    private final String mediaType;
    private final String extension;

    ReportFormat(String mediaType, String extension) {
        this.mediaType = mediaType;
        this.extension = extension;
    }

    public String mediaType() { return mediaType; }
    public String extension() { return extension; }

    /** The format a request names (case ignored); ODS when none is named, as the open format comes first. */
    public static ReportFormat parse(String name) {
        if (name == null || name.isBlank()) return ODS;
        String wanted = name.strip().toUpperCase(Locale.ROOT);
        if (wanted.equals("MD")) return MARKDOWN;
        for (ReportFormat format : values()) if (format.name().equals(wanted)) return format;
        throw new BadRequestException("REPORT_FORMAT_UNKNOWN");
    }
}

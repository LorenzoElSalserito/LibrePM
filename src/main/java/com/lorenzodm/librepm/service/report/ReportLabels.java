package com.lorenzodm.librepm.service.report;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/** The labels of the reports in one of the interface languages ({@code reports/labels*.properties}); English otherwise. */
public final class ReportLabels {

    static final List<String> LANGUAGES = List.of("en", "it", "de", "es", "fr", "nl", "pl", "pt");
    private static final ResourceBundle.Control NO_FALLBACK = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

    private final Locale locale;
    private final ResourceBundle bundle;

    private ReportLabels(Locale locale) {
        this.locale = locale;
        this.bundle = ResourceBundle.getBundle("reports.labels", locale, NO_FALLBACK);
    }

    public static ReportLabels of(String language) {
        String code = language == null ? "" : language.strip().toLowerCase(Locale.ROOT);
        if (code.length() > 2) code = code.substring(0, 2);
        return new ReportLabels(LANGUAGES.contains(code) ? (code.equals("pt") ? Locale.forLanguageTag("pt-PT") : Locale.forLanguageTag(code)) : Locale.ENGLISH);
    }

    public Locale locale() {
        return locale;
    }

    /** The label of {@code key}; an unknown value of an enumeration (a key not in the file) shows as it is stored. */
    public String get(String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException missing) {
            int dot = key.indexOf('.');
            return dot < 0 ? key : key.substring(dot + 1);
        }
    }

    public String day(LocalDate date) {
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(date);
    }
}

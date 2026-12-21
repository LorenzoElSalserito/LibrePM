package com.lorenzodm.librepm.service.report;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Currency;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What every writer shares: clean text, machine numbers, formatted values and sheet names. */
final class ReportText {

    /** The most characters a spreadsheet cell holds. */
    static final int MAX_CELL_CHARS = 32_767;
    static final int MAX_SHEET_NAME = 31;

    private ReportText() {
    }

    /**
     * Text as a cell or a heading may carry it: line breaks become {@code \n}, tabs a space; other control characters,
     * lone surrogates and non-characters go. Past the cell limit the text is cut, never inside a pair, and ends in "…".
     * One pass that stops at the limit, whatever the length of the input.
     */
    static String clean(String text) {
        if (text == null) return "";
        int limit = MAX_CELL_CHARS - 2;
        StringBuilder out = new StringBuilder(Math.min(text.length(), MAX_CELL_CHARS));
        int n = text.length();
        for (int i = 0; i < n; i++) {
            if (out.length() >= limit) {
                out.append('…');
                break;
            }
            char c = text.charAt(i);
            if (c == '\r') {
                out.append('\n');
                if (i + 1 < n && text.charAt(i + 1) == '\n') i++;
            } else if (c == '\n') {
                out.append('\n');
            } else if (c == '\t') {
                out.append(' ');
            } else if (Character.isHighSurrogate(c)) {
                if (i + 1 < n && Character.isLowSurrogate(text.charAt(i + 1))) out.append(c).append(text.charAt(++i));
            } else if (c >= 0x20 && !(c >= 0x7F && c <= 0x9F) && c != '￾' && c != '￿' && !Character.isLowSurrogate(c)) {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Text on one line (headings, Markdown cells). */
    static String line(String text) {
        return clean(text).replace('\n', ' ');
    }

    /** A text a spreadsheet would run as a formula starts with an apostrophe instead (CSV, read by any program). */
    static String neutral(String text) {
        return !text.isEmpty() && "=+-@＝＋－＠".indexOf(text.charAt(0)) >= 0 ? "'" + text : text;
    }

    static String xml(String text) {
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /** A number as files store it: plain digits, a dot, no exponent, no trailing zeros. */
    static String plain(Number number) {
        BigDecimal value = number instanceof BigDecimal big ? big
                : number instanceof Double || number instanceof Float ? BigDecimal.valueOf(number.doubleValue())
                : BigDecimal.valueOf(number.longValue());
        if (value.signum() == 0) return "0";
        return value.stripTrailingZeros().toPlainString();
    }

    /** A cell as a reader sees it in the report's language (PDF and Markdown); empty cells show a dash. */
    static String human(Report.Column column, Object cell, Locale locale) {
        if (cell == null) return "—";
        if (cell instanceof String text) return clean(text);
        if (cell instanceof LocalDate date) return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date);
        double value = ((Number) cell).doubleValue();
        return switch (column.kind()) {
            case INTEGER -> NumberFormat.getIntegerInstance(locale).format(Math.round(value));
            case HOURS -> decimals(locale, 1).format(value) + " h";
            case PERCENT -> {
                NumberFormat percent = NumberFormat.getPercentInstance(locale);
                percent.setMaximumFractionDigits(1);
                yield percent.format(value / 100);
            }
            case MONEY -> money(value, column.currency(), locale);
            default -> decimals(locale, 2).format(value);
        };
    }

    static String money(double value, String currency, Locale locale) {
        try {
            NumberFormat format = NumberFormat.getCurrencyInstance(locale);
            format.setCurrency(Currency.getInstance(currency));
            return format.format(value);
        } catch (IllegalArgumentException unknown) {
            return decimals(locale, 2).format(value) + " " + currency;
        }
    }

    private static NumberFormat decimals(Locale locale, int digits) {
        NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(digits);
        return format;
    }

    /** Sheet names spreadsheet programs accept: without []*?:/\, not blank, at most 31 characters, each different. */
    static List<String> sheetNames(List<String> wanted) {
        List<String> names = new ArrayList<>();
        Set<String> taken = new HashSet<>();
        for (String name : wanted) {
            String base = line(name).replaceAll("[\\[\\]*?:/\\\\]", " ").strip();
            while (base.startsWith("'")) base = base.substring(1);
            while (base.endsWith("'")) base = base.substring(0, base.length() - 1);
            base = base.strip();
            if (base.isEmpty()) base = "Sheet";
            String candidate = cut(base, MAX_SHEET_NAME);
            for (int n = 2; !taken.add(candidate.toLowerCase(Locale.ROOT)); n++) {
                String suffix = " (" + n + ")";
                candidate = cut(base, MAX_SHEET_NAME - suffix.length()) + suffix;
            }
            names.add(candidate);
        }
        return names;
    }

    private static String cut(String text, int max) {
        if (text.length() <= max) return text;
        int end = Character.isHighSurrogate(text.charAt(max - 1)) ? max - 1 : max;
        return text.substring(0, end).strip();
    }
}

package com.lorenzodm.librepm.util;

import com.lorenzodm.librepm.api.exception.BadRequestException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Validation of loosely typed JSON body values (Map-based controllers): clear 400 errors instead of 500s. */
public final class RequestValues {

    private RequestValues() {
    }

    /** Required, non-blank text. */
    public static String text(Object value, String field) {
        if (!(value instanceof String text) || text.isBlank()) throw new BadRequestException(field + " is required");
        return text.trim();
    }

    /** A finite, non-negative amount. */
    public static double amount(Object value) {
        if (!(value instanceof Number number)) throw new BadRequestException("An amount is required");
        double amount = number.doubleValue();
        if (!Double.isFinite(amount) || amount < 0) throw new BadRequestException("Invalid amount: it must be a number of zero or more");
        return amount;
    }

    /** An ISO date (YYYY-MM-DD). */
    public static LocalDate date(Object value) {
        if (!(value instanceof String text) || text.isBlank()) throw new BadRequestException("A date is required");
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid date: use the YYYY-MM-DD format");
        }
    }

    /** A local date and time to the minute (YYYY-MM-DDTHH:MM; seconds are dropped), as a meeting's start or end. */
    public static LocalDateTime dateTime(Object value, String field) {
        if (!(value instanceof String text) || text.isBlank()) throw new BadRequestException(field + " is required");
        try {
            return LocalDateTime.parse(text.trim()).truncatedTo(java.time.temporal.ChronoUnit.MINUTES);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid " + field + ": use the YYYY-MM-DDTHH:MM format");
        }
    }

    /** An ISO date, or null when the value is absent. */
    public static LocalDate optionalDate(Object value) {
        return value == null ? null : date(value);
    }

    /** One of the constants of an enum, by name. */
    public static <E extends Enum<E>> E choice(Class<E> type, Object value) {
        if (!(value instanceof String text) || text.isBlank()) throw new BadRequestException(type.getSimpleName() + " is required");
        try {
            return Enum.valueOf(type, text.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid " + type.getSimpleName() + ": " + text);
        }
    }

    /** A date range whose end, when both ends are given, is not before its start. */
    public static void range(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) throw new BadRequestException("The end date is before the start date");
    }

    /** A currency code of three letters, in capitals. */
    public static String currency(Object value) {
        String code = text(value, "currency").toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z]{3}")) throw new BadRequestException("Invalid currency: use a three-letter code such as EUR");
        return code;
    }
    /** Optional text: absent or blank is null, anything that is not text is refused. */
    /** A text no longer than {@code max} characters; null passes. */
    public static String limited(String value, String field, int max) {
        if (value != null && value.length() > max) throw new BadRequestException(field + " is longer than " + max + " characters");
        return value;
    }

    public static String optionalText(Object value, String field) {
        if (value == null) return null;
        if (!(value instanceof String text)) throw new BadRequestException(field + " must be text");
        return text.isBlank() ? null : text.trim();
    }

    /** A yes or no; absent is no. */
    public static boolean flag(Object value, String field) {
        if (value == null) return false;
        if (!(value instanceof Boolean yes)) throw new BadRequestException(field + " must be true or false");
        return yes;
    }

    /** A whole number. */
    public static int integer(Object value, String field) {
        if (!(value instanceof Number number) || number.doubleValue() != Math.rint(number.doubleValue())
                || Math.abs(number.doubleValue()) > Integer.MAX_VALUE) {
            throw new BadRequestException(field + " must be a whole number");
        }
        return number.intValue();
    }

    /** An amount with at most two decimals, or null when the value is absent or blank text. */
    public static Double optionalAmount(Object value) {
        if (value == null || value instanceof String text && text.isBlank()) return null;
        return decimal(value).doubleValue();
    }

    /**
     * An exact amount of money with at most two decimals, from decimal text such as "1250.50" or from a JSON number.
     * Text is read as written, never through a binary fraction.
     */
    public static BigDecimal decimal(Object value) {
        BigDecimal amount;
        try {
            if (value instanceof String text && !text.isBlank()) amount = new BigDecimal(text.trim());
            else if (value instanceof Number number) amount = new BigDecimal(number.toString());
            else throw new BadRequestException("An amount is required");
        } catch (NumberFormatException e) {
            throw new BadRequestException("Invalid amount: use a decimal number such as 1250.50");
        }
        if (amount.signum() < 0) throw new BadRequestException("Invalid amount: it must be a number of zero or more");
        if (amount.stripTrailingZeros().scale() > 2) throw new BadRequestException("Invalid amount: use at most two decimals");
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** One of the constants of an enum by name, or null when the value is absent or blank. */
    public static <E extends Enum<E>> String optionalChoice(Class<E> type, Object value) {
        if (value == null || value instanceof String text && text.isBlank()) return null;
        return choice(type, value).name();
    }
}

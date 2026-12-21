package com.lorenzodm.librepm.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Dates read from a transfer file: a value that is missing or not a valid ISO date imports as empty, never as an error. */
final class TransferValues {

    private TransferValues() {
    }

    static Instant instant(String value) {
        if (value == null) return null;
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    static LocalDate date(String value) {
        if (value == null) return null;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}

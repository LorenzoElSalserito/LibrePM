package com.lorenzodm.librepm.core.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;

/**
 * JPA Attribute Converter for Instant <-> String (SQLite TEXT)
 *
 * SQLite has no native TIMESTAMP/DATETIME type and stores everything as TEXT.
 * Hibernate with @UpdateTimestamp/@CreationTimestamp uses Instant, which by default
 * is stored as epoch milliseconds and causes parsing errors.
 *
 * Supported read formats:
 * - yyyy-MM-dd'T'HH:mm:ss'Z' (ISO 8601 UTC)
 * - yyyy-MM-dd'T'HH:mm:ss.SSS'Z' (ISO 8601 UTC with milliseconds)
 * - yyyy-MM-dd HH:mm:ss (SQLite standard)
 * - yyyy-MM-dd HH:mm:ss.SSS (SQLite with milliseconds)
 * - Epoch milliseconds (e.g. "1769607872740")
 *
 * Write format: yyyy-MM-dd HH:mm:ss.SSSSSS (compatible with SQLite and MariaDB DATETIME(6)).
 * Microseconds keep the chronological order of notes and messages written in the same second.
 *
 * @author Lorenzo DM
 * @since 0.3.1
 */
@Converter(autoApply = true)
public class InstantAttributeConverter implements AttributeConverter<Instant, String> {

    private static final Logger log = LoggerFactory.getLogger(InstantAttributeConverter.class);

    private static final DateTimeFormatter SQLITE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SQLITE_FORMAT_US =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS");
    private static final DateTimeFormatter SQLITE_FORMAT_FRACTION = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true).optionalEnd()
            .toFormatter();
    private static final DateTimeFormatter ISO_UTC_FORMAT =
            DateTimeFormatter.ISO_INSTANT;

    @Override
    public String convertToDatabaseColumn(Instant attribute) {
        if (attribute == null) {
            return null;
        }
        LocalDateTime ldt = LocalDateTime.ofInstant(attribute, ZoneOffset.UTC);
        return ldt.format(SQLITE_FORMAT_US);
    }

    @Override
    public Instant convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }

        String trimmed = dbData.trim();

        // 1. Try epoch milliseconds (digits only)
        if (trimmed.matches("^\\d+$")) {
            try {
                long epoch = Long.parseLong(trimmed);
                return Instant.ofEpochMilli(epoch);
            } catch (NumberFormatException e) {
                // Fall through to the other formats
            }
        }

        // 2. Try ISO 8601 UTC (yyyy-MM-dd'T'HH:mm:ss'Z', with or without milliseconds)
        try {
            return Instant.parse(trimmed);
        } catch (DateTimeParseException e) {
            // Fall through to the other formats
        }

        // 3. Try the SQLite format, with or without fractional seconds (up to nanoseconds)
        try {
            LocalDateTime ldt = LocalDateTime.parse(trimmed, SQLITE_FORMAT_FRACTION);
            return ldt.toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            // Fall through
        }

        // 4. Try date only with an implicit time (yyyy-MM-dd)
        try {
            if (trimmed.length() == 10) {
                LocalDateTime ldt = LocalDateTime.parse(trimmed + " 00:00:00", SQLITE_FORMAT);
                return ldt.toInstant(ZoneOffset.UTC);
            }
        } catch (DateTimeParseException e) {
            // Ignora
        }

        // Se tutto fallisce, logga e ritorna null
        log.warn("Unreadable timestamp in the database: '{}'", dbData);
        return null;
    }
}
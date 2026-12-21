package com.lorenzodm.librepm.core.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * JPA Attribute Converter for LocalDateTime <-> String (SQLite TEXT)
 *
 * SQLite has no native DATETIME type and stores everything as TEXT.
 *
 * Supported read formats:
 * - yyyy-MM-dd'T'HH:mm:ss (ISO standard)
 * - yyyy-MM-dd HH:mm:ss (space instead of T)
 * - yyyy-MM-dd HH:mm:ss.SSS (with milliseconds)
 * - yyyy-MM-dd (date only, adds 00:00:00)
 *
 * Write format: yyyy-MM-dd HH:mm:ss (SQLite-compatible)
 *
 * @author Lorenzo DM
 * @since 0.2.1
 */
@Converter(autoApply = true)
public class LocalDateTimeAttributeConverter implements AttributeConverter<LocalDateTime, String> {

    private static final Logger log = LoggerFactory.getLogger(LocalDateTimeAttributeConverter.class);

    private static final DateTimeFormatter SQLITE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SQLITE_FORMAT_MS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter DATE_ONLY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public String convertToDatabaseColumn(LocalDateTime attribute) {
        if (attribute == null) {
            return null;
        }
        return attribute.format(SQLITE_FORMAT);
    }

    @Override
    public LocalDateTime convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }

        String trimmed = dbData.trim();

        // Try the SQLite standard format (yyyy-MM-dd HH:mm:ss)
        try {
            return LocalDateTime.parse(trimmed, SQLITE_FORMAT);
        } catch (DateTimeParseException e) {
            // Fall through to the other formats
        }

        // Try the SQLite format with milliseconds (yyyy-MM-dd HH:mm:ss.SSS)
        try {
            return LocalDateTime.parse(trimmed, SQLITE_FORMAT_MS);
        } catch (DateTimeParseException e) {
            // Fall through
        }

        // Try the ISO format (yyyy-MM-dd'T'HH:mm:ss)
        try {
            return LocalDateTime.parse(trimmed, ISO_FORMAT);
        } catch (DateTimeParseException e) {
            // Fall through
        }

        // Try date only (yyyy-MM-dd), which adds midnight
        try {
            if (trimmed.length() == 10) {
                return java.time.LocalDate.parse(trimmed, DATE_ONLY).atStartOfDay();
            }
        } catch (DateTimeParseException e) {
            // Continua
        }

        // Try with a variable number of milliseconds digits
        try {
            // Strip extra millisecond digits if present
            if (trimmed.contains(".")) {
                String withoutMs = trimmed.substring(0, trimmed.indexOf('.'));
                return LocalDateTime.parse(withoutMs, SQLITE_FORMAT);
            }
        } catch (Exception e) {
            // Ignora
        }

        // Se tutto fallisce, logga e ritorna null
        log.warn("Unreadable date and time in the database: '{}'", dbData);
        return null;
    }
}
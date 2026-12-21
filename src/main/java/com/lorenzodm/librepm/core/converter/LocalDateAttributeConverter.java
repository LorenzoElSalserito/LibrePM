package com.lorenzodm.librepm.core.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * JPA Attribute Converter for LocalDate <-> String (SQLite TEXT)
 *
 * SQLite has no native DATE type and stores everything as TEXT.
 *
 * Supported read formats:
 * - yyyy-MM-dd (ISO standard)
 * - yyyy-MM-dd HH:mm:ss (full datetime, only the date part is used)
 * - yyyy-MM-dd HH:mm:ss.SSS (datetime with milliseconds)
 *
 * Write format: yyyy-MM-dd (ISO standard)
 *
 * @author Lorenzo DM
 * @since 0.2.1
 */
@Converter(autoApply = true)
public class LocalDateAttributeConverter implements AttributeConverter<LocalDate, String> {

    private static final Logger log = LoggerFactory.getLogger(LocalDateAttributeConverter.class);

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ISO_DATE_TIME_MS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    @Override
    public String convertToDatabaseColumn(LocalDate attribute) {
        if (attribute == null) {
            return null;
        }
        return attribute.format(ISO_DATE);
    }

    @Override
    public LocalDate convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }

        String trimmed = dbData.trim();

        // Try the ISO date format (yyyy-MM-dd) first, the most common case
        try {
            return LocalDate.parse(trimmed, ISO_DATE);
        } catch (DateTimeParseException e) {
            // Fall through to the other formats
        }

        // Try datetime with milliseconds (yyyy-MM-dd HH:mm:ss.SSS)
        try {
            return LocalDate.parse(trimmed.substring(0, Math.min(10, trimmed.length())), ISO_DATE);
        } catch (DateTimeParseException | StringIndexOutOfBoundsException e) {
            // Fall through
        }

        // Try datetime without milliseconds (yyyy-MM-dd HH:mm:ss)
        try {
            if (trimmed.length() >= 10) {
                return LocalDate.parse(trimmed.substring(0, 10), ISO_DATE);
            }
        } catch (DateTimeParseException e) {
            // Continua
        }

        // Last attempt: parse as a full ISO_DATE_TIME
        try {
            return java.time.LocalDateTime.parse(trimmed, ISO_DATE_TIME).toLocalDate();
        } catch (DateTimeParseException e) {
            // Ignora
        }

        // Se tutto fallisce, logga e ritorna null
        log.warn("Unreadable date in the database: '{}'", dbData);
        return null;
    }
}
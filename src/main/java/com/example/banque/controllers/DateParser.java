package com.example.banque.controllers;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * Parses the dates sent by GraphQL clients.
 *
 * <p>Both formats used in the lab are accepted: ISO "2024-11-18" and the
 * slash form "2024/11/18".</p>
 */
final class DateParser {

    private static final DateTimeFormatter SLASH = DateTimeFormatter.ofPattern("yyyy/MM/dd");
    private static final DateTimeFormatter DASH = DateTimeFormatter.ISO_LOCAL_DATE;

    private DateParser() {
    }

    /**
     * Returns null when the value is blank, so the caller can fall back to today.
     */
    static Date parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        try {
            LocalDate local = trimmed.contains("/")
                    ? LocalDate.parse(trimmed, SLASH)
                    : LocalDate.parse(trimmed, DASH);
            return Date.from(local.atStartOfDay(ZoneId.systemDefault()).toInstant());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Invalid date '" + value + "', expected yyyy-MM-dd or yyyy/MM/dd");
        }
    }

    static Date parseOrToday(String value) {
        Date parsed = parse(value);
        return parsed != null ? parsed : new Date();
    }
}
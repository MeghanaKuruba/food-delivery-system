package com.ordertracking.verification.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

public final class PanIdentityNormalizer {

    private static final DateTimeFormatter SLASH_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter ISO_DATE =
            DateTimeFormatter.ISO_LOCAL_DATE.withResolverStyle(ResolverStyle.STRICT);

    private PanIdentityNormalizer() {
    }

    public static String normalizeName(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    public static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Date of birth is required.");
        }

        String normalized = value.trim();
        try {
            if (normalized.contains("/")) {
                return LocalDate.parse(normalized, SLASH_DATE);
            }
            return LocalDate.parse(normalized, ISO_DATE);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Date of birth must be a valid date in dd/MM/yyyy or yyyy-MM-dd format.",
                    exception
            );
        }
    }
}
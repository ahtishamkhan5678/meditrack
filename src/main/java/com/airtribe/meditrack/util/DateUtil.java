package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * The single place where dates are parsed and formatted (integration contract: "Dates").
 * The whole app uses {@link LocalDateTime} with the pattern {@value #DATE_TIME_PATTERN}.
 * {@link DateTimeFormatter} is immutable and thread-safe, so the formatters are shared constants.
 *
 * Owner: Vagdevi (Module A).
 */
public final class DateUtil {

    public static final String DATE_TIME_PATTERN = "dd-MM-yyyy HH:mm";
    public static final String DATE_PATTERN = "dd-MM-yyyy";

    // STRICT rejects impossible dates such as 31-02-2026 instead of silently adjusting them.
    // STRICT needs "uuuu" (proleptic year) rather than "yyyy" (year-of-era).
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

    private DateUtil() {
        // utility class: no instances
    }

    /** Parses "dd-MM-yyyy HH:mm", e.g. "15-12-2026 10:30". */
    public static LocalDateTime parseDateTime(String text) {
        String trimmed = Validator.requireNonBlank(text, "Date/time");
        try {
            return LocalDateTime.parse(trimmed, DATE_TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException(
                    "Date/time must look like " + DATE_TIME_PATTERN + ", got: " + trimmed, e);
        }
    }

    /** Parses "dd-MM-yyyy", e.g. "15-12-2026". */
    public static LocalDate parseDate(String text) {
        String trimmed = Validator.requireNonBlank(text, "Date");
        try {
            return LocalDate.parse(trimmed, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException("Date must look like " + DATE_PATTERN + ", got: " + trimmed, e);
        }
    }

    /** Parses the ISO timestamps written to bills.csv, e.g. "2026-12-15T10:30:05". */
    public static LocalDateTime parseTimestamp(String text) {
        String trimmed = Validator.requireNonBlank(text, "Timestamp");
        try {
            return LocalDateTime.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException("Timestamp is not valid: " + trimmed, e);
        }
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DATE_TIME_FORMAT);
    }

    public static String format(LocalDate date) {
        return date == null ? "" : date.format(DATE_FORMAT);
    }

    public static boolean isFuture(LocalDateTime dateTime) {
        return dateTime != null && dateTime.isAfter(LocalDateTime.now());
    }
}

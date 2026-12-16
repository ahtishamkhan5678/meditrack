package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;

import java.util.regex.Pattern;

/**
 * Centralized validation for all entities (encapsulation: setters and constructors
 * delegate here instead of repeating checks). Every failure throws
 * {@link InvalidDataException}; each method returns the cleaned value so callers can
 * validate and assign in one line, e.g. {@code this.name = Validator.validateName(name);}.
 *
 * Owner: Vagdevi (Module A).
 */
public final class Validator {

    public static final int MIN_AGE = 0;
    public static final int MAX_AGE = 120;
    public static final int MAX_NAME_LENGTH = 50;

    /** Indian-style 10-digit mobile number. */
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\d{10}");
    /** Letters, spaces, dots, apostrophes and hyphens (e.g. "Dr. A. O'Neil-Rao"). */
    private static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z][A-Za-z .'-]*");

    private Validator() {
        // utility class: no instances
    }

    /** Fails if the value is null, empty or only whitespace; returns it trimmed. */
    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidDataException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    /** Fails if the object is null; returns it unchanged. */
    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new InvalidDataException(fieldName + " is required");
        }
        return value;
    }

    public static String validateId(String id) {
        return requireNonBlank(id, "ID");
    }

    public static String validateName(String name) {
        String trimmed = requireNonBlank(name, "Name");
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new InvalidDataException("Name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        if (!NAME_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidDataException("Name may contain only letters, spaces, '.', ''' and '-': " + trimmed);
        }
        return trimmed;
    }

    public static int validateAge(int age) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new InvalidDataException("Age must be between " + MIN_AGE + " and " + MAX_AGE + ", got " + age);
        }
        return age;
    }

    public static String validatePhone(String phone) {
        String trimmed = requireNonBlank(phone, "Phone");
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidDataException("Phone must be exactly 10 digits, got: " + trimmed);
        }
        return trimmed;
    }

    public static double validateFee(double fee) {
        // NaN fails every comparison, so check it explicitly.
        if (Double.isNaN(fee) || Double.isInfinite(fee) || fee < 0) {
            throw new InvalidDataException("Fee must be a non-negative number, got " + fee);
        }
        return fee;
    }

    /**
     * Parses user/CSV text into an int. The NumberFormatException is chained as the
     * cause so the original error is not lost (exception chaining).
     */
    public static int parseInt(String text, String fieldName) {
        String trimmed = requireNonBlank(text, fieldName);
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            throw new InvalidDataException(fieldName + " must be a whole number, got: " + trimmed, e);
        }
    }

    /** Parses user/CSV text into a double, chaining the NumberFormatException. */
    public static double parseDouble(String text, String fieldName) {
        String trimmed = requireNonBlank(text, fieldName);
        try {
            return Double.parseDouble(trimmed);
        } catch (NumberFormatException e) {
            throw new InvalidDataException(fieldName + " must be a number, got: " + trimmed, e);
        }
    }

    /** Converts text to an enum constant (case-insensitive), e.g. "cardiologist" -> CARDIOLOGIST. */
    public static <E extends Enum<E>> E parseEnum(Class<E> type, String text, String fieldName) {
        String trimmed = requireNonBlank(text, fieldName);
        try {
            return Enum.valueOf(type, trimmed.toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new InvalidDataException("Unknown " + fieldName + ": " + trimmed, e);
        }
    }
}

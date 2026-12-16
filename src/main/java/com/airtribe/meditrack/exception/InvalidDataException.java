package com.airtribe.meditrack.exception;

/**
 * Thrown when input data fails validation (blank name, negative age, bad fee, ...).
 * Unchecked: invalid input is a programming/usage error caught at the UI boundary.
 */
public class InvalidDataException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidDataException(String message) {
        super(message);
    }

    /** Chaining constructor — wraps the root cause (e.g. NumberFormatException). */
    public InvalidDataException(String message, Throwable cause) {
        super(message, cause);
    }
}

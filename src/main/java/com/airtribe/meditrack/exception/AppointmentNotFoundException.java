package com.airtribe.meditrack.exception;

/**
 * Thrown when an appointment ID does not exist.
 * Checked: callers must explicitly handle a missing appointment.
 */
public class AppointmentNotFoundException extends Exception {

    private static final long serialVersionUID = 1L;

    public AppointmentNotFoundException(String message) {
        super(message);
    }

    /** Chaining constructor — preserves the underlying cause. */
    public AppointmentNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

package com.airtribe.meditrack.util;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.exception.InvalidDataException;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates unique, readable IDs such as {@code P1}, {@code D2}, {@code A3}, {@code B4}.
 *
 * <ul>
 *   <li><b>Singleton (lazy, thread-safe):</b> one shared instance, created on first use with
 *       double-checked locking on a {@code volatile} field, so every service draws from the
 *       same counters and IDs never collide.</li>
 *   <li><b>Static block:</b> builds the fixed prefix table once, when the class is loaded.</li>
 *   <li><b>AtomicInteger:</b> {@code incrementAndGet()} is atomic, so two threads can never
 *       receive the same number without explicit locking.</li>
 * </ul>
 *
 * Owner: Vagdevi (Module A).
 */
public final class IdGenerator {

    /** Prefix -> entity name; read-only after class loading. */
    private static final Map<String, String> PREFIXES;

    static {
        Map<String, String> prefixes = new HashMap<>();
        prefixes.put(Constants.PATIENT_ID_PREFIX, "Patient");
        prefixes.put(Constants.DOCTOR_ID_PREFIX, "Doctor");
        prefixes.put(Constants.APPOINTMENT_ID_PREFIX, "Appointment");
        prefixes.put(Constants.BILL_ID_PREFIX, "Bill");
        PREFIXES = Collections.unmodifiableMap(prefixes);
    }

    /** volatile so a fully constructed instance is visible to every thread. */
    private static volatile IdGenerator instance;

    private final Map<String, AtomicInteger> counters = new HashMap<>();

    private IdGenerator() {
        for (String prefix : PREFIXES.keySet()) {
            counters.put(prefix, new AtomicInteger(0));
        }
    }

    /** Lazy initialization with double-checked locking. */
    public static IdGenerator getInstance() {
        IdGenerator result = instance;
        if (result == null) {
            synchronized (IdGenerator.class) {
                result = instance;
                if (result == null) {
                    instance = result = new IdGenerator();
                }
            }
        }
        return result;
    }

    public String nextPatientId() {
        return next(Constants.PATIENT_ID_PREFIX);
    }

    public String nextDoctorId() {
        return next(Constants.DOCTOR_ID_PREFIX);
    }

    public String nextAppointmentId() {
        return next(Constants.APPOINTMENT_ID_PREFIX);
    }

    public String nextBillId() {
        return next(Constants.BILL_ID_PREFIX);
    }

    private String next(String prefix) {
        return prefix + counterFor(prefix).incrementAndGet();
    }

    /**
     * Records an ID that already exists (e.g. loaded from CSV) so later IDs continue after it
     * instead of reusing it. IDs that do not follow the PREFIX+number format are ignored.
     */
    public void registerExistingId(String id) {
        if (id == null || id.length() < 2) {
            return;
        }
        String prefix = id.substring(0, 1);
        AtomicInteger counter = counters.get(prefix);
        if (counter == null) {
            return;
        }
        int number;
        try {
            number = Integer.parseInt(id.substring(1));
        } catch (NumberFormatException e) {
            return;
        }
        // Atomically raise the counter to at least `number`.
        counter.accumulateAndGet(number, Math::max);
    }

    /** Resets every counter to zero. Intended for tests only. */
    public void reset() {
        counters.values().forEach(counter -> counter.set(0));
    }

    private AtomicInteger counterFor(String prefix) {
        AtomicInteger counter = counters.get(prefix);
        if (counter == null) {
            throw new InvalidDataException("Unknown ID prefix: " + prefix);
        }
        return counter;
    }
}

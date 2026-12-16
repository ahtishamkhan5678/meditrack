package com.airtribe.meditrack.constants;

/**
 * Application-wide constants: rates, file names, clinic hours, CLI flags and ID prefixes.
 */
public final class Constants {

    private Constants() {
        // utility class: no instances
    }

    // ---------- Billing ----------

    /** Tax applied to every bill (18% GST). */
    public static final double TAX_RATE = 0.18;
    /** Extra charge on emergency consultations (25% of the doctor's fee). */
    public static final double EMERGENCY_SURCHARGE_RATE = 0.25;
    /** A follow-up visit costs this fraction of the doctor's fee. */
    public static final double FOLLOW_UP_RATE = 0.50;
    /** Minimum age for the senior-citizen billing plan. */
    public static final int SENIOR_AGE = 60;
    public static final double SENIOR_DISCOUNT_RATE = 0.20;
    /** Share of the bill paid by the insurer on the insurance plan. */
    public static final double INSURANCE_COVERAGE_RATE = 0.50;

    // ---------- Persistence ----------

    /** Default data directory; override with {@code -Dmeditrack.dataDir=...}. */
    public static final String DATA_DIR = "data";
    public static final String PATIENTS_FILE = "patients.csv";
    public static final String DOCTORS_FILE = "doctors.csv";
    public static final String APPOINTMENTS_FILE = "appointments.csv";
    public static final String BILLS_FILE = "bills.csv";
    /** Binary backup written with Java serialization. */
    public static final String BACKUP_FILE = "meditrack-backup.ser";
    public static final String CSV_DELIMITER = ",";

    // ---------- Clinic hours and reminders ----------

    public static final int OPENING_HOUR = 9;
    public static final int CLOSING_HOUR = 17;
    /** Length of one appointment; a doctor cannot have two that overlap. */
    public static final int SLOT_MINUTES = 30;
    /** Reminders are sent for appointments starting within this many hours. */
    public static final int REMINDER_LEAD_HOURS = 24;
    public static final long REMINDER_INTERVAL_MILLIS = 60_000L;

    // ---------- Command line ----------

    /** Loads persisted data on startup. */
    public static final String LOAD_DATA_FLAG = "--loadData";
    /** Starts with a few sample doctors, patients and appointments. */
    public static final String DEMO_FLAG = "--demo";
    public static final String HELP_FLAG = "--help";

    // ---------- ID prefixes (used by IdGenerator) ----------

    public static final String PATIENT_ID_PREFIX = "P";
    public static final String DOCTOR_ID_PREFIX = "D";
    public static final String APPOINTMENT_ID_PREFIX = "A";
    public static final String BILL_ID_PREFIX = "B";
}

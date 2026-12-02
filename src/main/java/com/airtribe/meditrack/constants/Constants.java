package com.airtribe.meditrack.constants;

/**
 * Application-wide constants (tax rate, file paths, CLI flags).
 * Phase 0 shared contract — change only via a reviewed PR.
 */
public final class Constants {

    private Constants() {
        // utility class: no instances
    }

    /** Tax applied to every bill (18% GST). Used by Payable / BillingService. */
    public static final double TAX_RATE = 0.18;

    /** Extra charge on emergency consultations (25% of the doctor's fee). */
    public static final double EMERGENCY_SURCHARGE_RATE = 0.25;

    /** Directory and files used by CSV persistence (Bonus A). */
    public static final String DATA_DIR = "data";
    public static final String PATIENTS_FILE = DATA_DIR + "/patients.csv";
    public static final String DOCTORS_FILE = DATA_DIR + "/doctors.csv";
    public static final String APPOINTMENTS_FILE = DATA_DIR + "/appointments.csv";

    public static final String CSV_DELIMITER = ",";

    /** Command-line argument that loads persisted data on startup. */
    public static final String LOAD_DATA_FLAG = "--loadData";

    /** ID prefixes used by IdGenerator. */
    public static final String PATIENT_ID_PREFIX = "P";
    public static final String DOCTOR_ID_PREFIX = "D";
    public static final String APPOINTMENT_ID_PREFIX = "A";
    public static final String BILL_ID_PREFIX = "B";
}

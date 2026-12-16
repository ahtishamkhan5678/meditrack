package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.Validator;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * An appointment between a Doctor and a Patient.
 * Status is tracked with the AppointmentStatus enum (never free-text strings).
 * Implements Cloneable with deep-copy semantics: nested Doctor and Patient are cloned too.
 */
public class Appointment extends MedicalEntity implements Cloneable {

    private static final long serialVersionUID = 1L;

    /** CSV column order used by {@link #toCsvRow()}. */
    public static final String[] CSV_HEADER =
            {"id", "doctorId", "patientId", "time", "status", "reason"};

    private Doctor doctor;
    private Patient patient;
    private LocalDateTime appointmentTime;
    private String reason;
    /** volatile: the reminder thread reads it while the menu thread changes it. */
    private volatile AppointmentStatus status;

    public Appointment(String id, Doctor doctor, Patient patient,
                       LocalDateTime appointmentTime, String reason) {
        super(id);
        this.doctor = Validator.requireNonNull(doctor, "Doctor");
        this.patient = Validator.requireNonNull(patient, "Patient");
        this.appointmentTime = Validator.requireNonNull(appointmentTime, "Appointment time");
        this.reason = reason == null ? "" : reason.trim();
        this.status = AppointmentStatus.PENDING; // every new appointment starts as PENDING
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public Patient getPatient() {
        return patient;
    }

    public LocalDateTime getAppointmentTime() {
        return appointmentTime;
    }

    public void setAppointmentTime(LocalDateTime appointmentTime) {
        this.appointmentTime = Validator.requireNonNull(appointmentTime, "Appointment time");
    }

    public String getReason() {
        return reason;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = Validator.requireNonNull(status, "Status");
    }

    /** True while the appointment still occupies the doctor's slot. */
    public boolean isActive() {
        return status == AppointmentStatus.PENDING || status == AppointmentStatus.CONFIRMED;
    }

    /** True if a slot starting at {@code otherStart} would overlap this appointment. */
    public boolean overlaps(LocalDateTime otherStart) {
        Duration gap = Duration.between(appointmentTime, otherStart).abs();
        return gap.compareTo(Duration.ofMinutes(Constants.SLOT_MINUTES)) < 0;
    }

    /**
     * Deep copy: the clone gets its own Doctor and Patient objects, so changing the
     * copy's patient (e.g. medical history) never affects the original appointment.
     */
    @Override
    public Appointment clone() {
        Appointment copy = shallowCopy();
        copy.doctor = this.doctor.clone();
        copy.patient = this.patient.clone();
        return copy;
    }

    /**
     * Shallow copy, kept only to demonstrate the difference from clone():
     * the copy shares the same Doctor and Patient objects as the original.
     */
    public Appointment shallowCopy() {
        try {
            return (Appointment) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Appointment implements Cloneable", e);
        }
    }

    @Override
    public String getSummary() {
        return String.format("%s | %s | Dr. %s -> %s | %s | %s",
                getId(), DateUtil.format(appointmentTime), doctor.getName(),
                patient.getName(), status, reason);
    }

    /** Stores the doctor and patient by ID; they are looked up again when loading. */
    public String[] toCsvRow() {
        return new String[]{getId(), doctor.getId(), patient.getId(),
                DateUtil.format(appointmentTime), status.name(), reason};
    }
}

package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.exception.InvalidDataException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * An appointment between a Doctor and a Patient.
 * Status is tracked with the AppointmentStatus enum (never free-text strings).
 * Implements Cloneable with deep-copy semantics: nested Doctor and Patient are cloned too.
 */
public class Appointment extends MedicalEntity implements Cloneable {

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private Doctor doctor;
    private Patient patient;
    private LocalDateTime appointmentTime;
    private String reason;
    private AppointmentStatus status;

    public Appointment(String id, Doctor doctor, Patient patient,
                       LocalDateTime appointmentTime, String reason) {
        super(id);
        // TODO(Module A): move these checks into Validator once it is implemented.
        if (doctor == null || patient == null) {
            throw new InvalidDataException("Appointment needs both a doctor and a patient");
        }
        if (appointmentTime == null) {
            throw new InvalidDataException("Appointment time is required");
        }
        this.doctor = doctor;
        this.patient = patient;
        this.appointmentTime = appointmentTime;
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
        if (appointmentTime == null) {
            throw new InvalidDataException("Appointment time is required");
        }
        this.appointmentTime = appointmentTime;
    }

    public String getReason() {
        return reason;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        if (status == null) {
            throw new InvalidDataException("Status is required");
        }
        this.status = status;
    }

    /** True while the appointment still occupies the doctor's slot. */
    public boolean isActive() {
        return status == AppointmentStatus.PENDING || status == AppointmentStatus.CONFIRMED;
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
                getId(), appointmentTime.format(DISPLAY_FORMAT), doctor.getName(),
                patient.getName(), status, reason);
    }
}

package com.airtribe.meditrack.service;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.DataStore;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Create, view and cancel appointments (plus confirm / complete).
 * Status transitions: PENDING -> CONFIRMED -> COMPLETED, and PENDING/CONFIRMED -> CANCELLED.
 */
public class AppointmentService {

    private final DataStore<Appointment> appointments = new DataStore<>();
    // TODO(Module A): switch to IdGenerator once it is implemented.
    private final AtomicInteger appointmentCounter = new AtomicInteger();

    public Appointment createAppointment(Doctor doctor, Patient patient,
                                         LocalDateTime time, String reason) {
        if (time == null || !time.isAfter(LocalDateTime.now())) {
            throw new InvalidDataException("Appointment time must be in the future");
        }
        if (doctor != null && isDoctorBooked(doctor, time)) {
            throw new InvalidDataException("Dr. " + doctor.getName() + " already has an appointment at that time");
        }
        String id = Constants.APPOINTMENT_ID_PREFIX + appointmentCounter.incrementAndGet();
        Appointment appointment = new Appointment(id, doctor, patient, time, reason);
        appointments.save(appointment);
        return appointment;
    }

    public Appointment getAppointment(String appointmentId) throws AppointmentNotFoundException {
        return appointments.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "No appointment with ID " + appointmentId));
    }

    public List<Appointment> getAllAppointments() {
        return appointments.findAll();
    }

    public List<Appointment> getAppointmentsForDoctor(String doctorId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments.findAll()) {
            if (a.getDoctor().getId().equals(doctorId)) {
                result.add(a);
            }
        }
        return result;
    }

    public List<Appointment> getAppointmentsForPatient(String patientId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments.findAll()) {
            if (a.getPatient().getId().equals(patientId)) {
                result.add(a);
            }
        }
        return result;
    }

    public Appointment confirmAppointment(String appointmentId) throws AppointmentNotFoundException {
        Appointment a = getAppointment(appointmentId);
        requireStatus(a, AppointmentStatus.PENDING, "confirm");
        a.setStatus(AppointmentStatus.CONFIRMED);
        return a;
    }

    public Appointment cancelAppointment(String appointmentId) throws AppointmentNotFoundException {
        Appointment a = getAppointment(appointmentId);
        if (!a.isActive()) {
            throw new InvalidDataException("Cannot cancel appointment " + appointmentId
                    + " because it is " + a.getStatus());
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        return a;
    }

    public Appointment completeAppointment(String appointmentId) throws AppointmentNotFoundException {
        Appointment a = getAppointment(appointmentId);
        requireStatus(a, AppointmentStatus.CONFIRMED, "complete");
        a.setStatus(AppointmentStatus.COMPLETED);
        return a;
    }

    /** Re-adds an appointment loaded from storage (used by persistence). */
    public void addExisting(Appointment appointment) {
        appointments.save(appointment);
    }

    private boolean isDoctorBooked(Doctor doctor, LocalDateTime time) {
        for (Appointment a : appointments.findAll()) {
            if (a.isActive() && a.getDoctor().getId().equals(doctor.getId())
                    && a.getAppointmentTime().equals(time)) {
                return true;
            }
        }
        return false;
    }

    private void requireStatus(Appointment a, AppointmentStatus expected, String action) {
        if (a.getStatus() != expected) {
            throw new InvalidDataException("Cannot " + action + " appointment " + a.getId()
                    + " because it is " + a.getStatus() + " (must be " + expected + ")");
        }
    }
}

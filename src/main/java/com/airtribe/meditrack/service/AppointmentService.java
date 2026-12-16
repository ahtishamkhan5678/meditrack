package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentEvent;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.AppointmentObserver;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Create, view and cancel appointments (plus confirm / complete).
 * Status transitions: PENDING -> CONFIRMED -> COMPLETED, and PENDING/CONFIRMED -> CANCELLED.
 *
 * <p>Registered {@link AppointmentObserver}s are told about every change (Observer pattern).
 * Methods that change appointments are synchronized, so checking a slot and booking it is one
 * step and two threads cannot both take the same slot.
 */
public class AppointmentService {

    private final DataStore<Appointment> appointments;
    private final List<AppointmentObserver> observers = new CopyOnWriteArrayList<>();

    public AppointmentService(DataStore<Appointment> appointments) {
        this.appointments = Validator.requireNonNull(appointments, "Appointment store");
    }

    /** Convenience constructor with its own empty store (handy for tests). */
    public AppointmentService() {
        this(new DataStore<>());
    }

    // ---------- Observers ----------

    public void addObserver(AppointmentObserver observer) {
        observers.add(Validator.requireNonNull(observer, "Observer"));
    }

    public void removeObserver(AppointmentObserver observer) {
        observers.remove(observer);
    }

    void notifyObservers(AppointmentEvent event, Appointment appointment) {
        for (AppointmentObserver observer : observers) {
            observer.onAppointmentEvent(event, appointment);
        }
    }

    // ---------- Create and view ----------

    /** Books a slot. Times are kept to the minute, which is what the menu and CSV use. */
    public synchronized Appointment createAppointment(Doctor doctor, Patient patient,
                                                      LocalDateTime time, String reason) {
        Validator.requireNonNull(doctor, "Doctor");
        Validator.requireNonNull(patient, "Patient");
        if (!DateUtil.isFuture(time)) {
            throw new InvalidDataException("Appointment time must be in the future");
        }
        LocalDateTime start = time.truncatedTo(ChronoUnit.MINUTES);
        if (isDoctorBooked(doctor, start)) {
            throw new InvalidDataException("Dr. " + doctor.getName() + " already has an appointment that overlaps that time");
        }
        Appointment appointment = new Appointment(IdGenerator.getInstance().nextAppointmentId(),
                doctor, patient, start, reason);
        appointments.save(appointment);
        notifyObservers(AppointmentEvent.CREATED, appointment);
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

    // ---------- Status changes ----------

    public synchronized Appointment confirmAppointment(String appointmentId) throws AppointmentNotFoundException {
        Appointment a = getAppointment(appointmentId);
        requireStatus(a, AppointmentStatus.PENDING, "confirm");
        a.setStatus(AppointmentStatus.CONFIRMED);
        notifyObservers(AppointmentEvent.CONFIRMED, a);
        return a;
    }

    public synchronized Appointment cancelAppointment(String appointmentId) throws AppointmentNotFoundException {
        Appointment a = getAppointment(appointmentId);
        if (!a.isActive()) {
            throw new InvalidDataException("Cannot cancel appointment " + appointmentId
                    + " because it is " + a.getStatus());
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        notifyObservers(AppointmentEvent.CANCELLED, a);
        return a;
    }

    public synchronized Appointment completeAppointment(String appointmentId) throws AppointmentNotFoundException {
        Appointment a = getAppointment(appointmentId);
        requireStatus(a, AppointmentStatus.CONFIRMED, "complete");
        a.setStatus(AppointmentStatus.COMPLETED);
        notifyObservers(AppointmentEvent.COMPLETED, a);
        return a;
    }

    private boolean isDoctorBooked(Doctor doctor, LocalDateTime time) {
        for (Appointment a : appointments.findAll()) {
            if (a.isActive() && a.getDoctor().getId().equals(doctor.getId())
                    && a.overlaps(time)) {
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

package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.util.MoneyUtil;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Bonus D — analytics built with Java Streams and lambdas.
 * Stateless: works on whatever doctors/appointments the caller passes in.
 */
public class AnalyticsService {

    /** Doctors with the given specialization, sorted by name. */
    public List<Doctor> filterDoctorsBySpecialization(Collection<Doctor> doctors,
                                                      Specialization specialization) {
        return doctors.stream()
                .filter(d -> d.getSpecialization() == specialization)
                .sorted(Comparator.comparing(Doctor::getName))
                .collect(Collectors.toList());
    }

    /** Average consultation fee across all doctors; 0 when there are none. */
    public double averageConsultationFee(Collection<Doctor> doctors) {
        return doctors.stream()
                .mapToDouble(Doctor::getConsultationFee)
                .average()
                .orElse(0.0);
    }

    /** Average consultation fee for each specialization that has doctors. */
    public Map<Specialization, Double> averageFeeBySpecialization(Collection<Doctor> doctors) {
        return doctors.stream()
                .collect(Collectors.groupingBy(Doctor::getSpecialization,
                        () -> new EnumMap<>(Specialization.class),
                        Collectors.averagingDouble(Doctor::getConsultationFee)));
    }

    /**
     * Number of appointments per doctor (cancelled ones excluded), keyed by
     * "Dr. Name (ID)" and sorted alphabetically.
     */
    public Map<String, Long> appointmentsPerDoctor(Collection<Appointment> appointments) {
        return appointments.stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED)
                .collect(Collectors.groupingBy(
                        a -> "Dr. " + a.getDoctor().getName() + " (" + a.getDoctor().getId() + ")",
                        TreeMap::new,
                        Collectors.counting()));
    }

    /** Percentage of appointments that were cancelled, as a whole number. */
    public int cancellationRate(Collection<Appointment> appointments) {
        long cancelled = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.CANCELLED)
                .count();
        return MoneyUtil.percentage(cancelled, appointments.size());
    }

    /** Total of all paid bills, tax included. */
    public double totalRevenue(Collection<Bill> bills) {
        return MoneyUtil.round(bills.stream()
                .filter(Bill::isPaid)
                .mapToDouble(Bill::calculateTotal)
                .sum());
    }

    /** How many appointments are in each status. */
    public Map<AppointmentStatus, Long> appointmentsByStatus(Collection<Appointment> appointments) {
        return appointments.stream()
                .collect(Collectors.groupingBy(Appointment::getStatus,
                        () -> new EnumMap<>(AppointmentStatus.class),
                        Collectors.counting()));
    }
}

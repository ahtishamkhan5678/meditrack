package com.airtribe.meditrack.service;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillSummary;
import com.airtribe.meditrack.entity.EmergencyBill;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.DataStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates and retrieves bills. Tax is applied by Bill via Constants.TAX_RATE.
 * Rules: one bill per appointment; a cancelled appointment cannot be billed.
 */
public class BillingService {

    private final DataStore<Bill> bills = new DataStore<>();
    // TODO(Module A): switch to IdGenerator once it is implemented.
    private final AtomicInteger billCounter = new AtomicInteger();

    /** Standard consultation bill. */
    public Bill generateBill(Appointment appointment) {
        return generateBill(appointment, false);
    }

    /** Overload: emergency = true adds the emergency surcharge (EmergencyBill). */
    public Bill generateBill(Appointment appointment, boolean emergency) {
        if (appointment == null) {
            throw new InvalidDataException("Appointment is required to generate a bill");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new InvalidDataException("Cannot bill cancelled appointment " + appointment.getId());
        }
        if (getBillForAppointment(appointment.getId()).isPresent()) {
            throw new InvalidDataException("Appointment " + appointment.getId() + " is already billed");
        }
        String id = Constants.BILL_ID_PREFIX + billCounter.incrementAndGet();
        Bill bill = emergency ? new EmergencyBill(id, appointment) : new Bill(id, appointment);
        bills.save(bill);
        return bill;
    }

    public Optional<Bill> getBill(String billId) {
        return bills.findById(billId);
    }

    public Optional<Bill> getBillForAppointment(String appointmentId) {
        for (Bill bill : bills.findAll()) {
            if (bill.getAppointment().getId().equals(appointmentId)) {
                return Optional.of(bill);
            }
        }
        return Optional.empty();
    }

    public List<Bill> getAllBills() {
        return bills.findAll();
    }

    public void markPaid(String billId) {
        Bill bill = bills.findById(billId)
                .orElseThrow(() -> new InvalidDataException("No bill with ID " + billId));
        if (bill.isPaid()) {
            throw new InvalidDataException("Bill " + billId + " is already paid");
        }
        bill.markPaid();
    }

    public Optional<BillSummary> getBillSummary(String billId) {
        return bills.findById(billId).map(BillSummary::from);
    }

    public List<BillSummary> getAllBillSummaries() {
        List<BillSummary> summaries = new ArrayList<>();
        for (Bill bill : bills.findAll()) {
            summaries.add(BillSummary.from(bill));
        }
        return summaries;
    }
}

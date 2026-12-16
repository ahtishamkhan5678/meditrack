package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillSummary;
import com.airtribe.meditrack.entity.BillType;
import com.airtribe.meditrack.entity.BillingPlan;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Generates and retrieves bills. BillFactory picks the bill class, BillingPlan the discount,
 * and Payable adds the tax.
 * Rules: one bill per appointment; a cancelled appointment cannot be billed.
 */
public class BillingService {

    private final DataStore<Bill> bills;

    public BillingService(DataStore<Bill> bills) {
        this.bills = Validator.requireNonNull(bills, "Bill store");
    }

    /** Convenience constructor with its own empty store (handy for tests). */
    public BillingService() {
        this(new DataStore<>());
    }

    /** Standard consultation bill. */
    public Bill generateBill(Appointment appointment) {
        return generateBill(appointment, BillType.CONSULTATION, BillingPlan.STANDARD);
    }

    /** Overload: choose the kind of bill (Factory) and how it is charged (Strategy). */
    public Bill generateBill(Appointment appointment, BillType type, BillingPlan plan) {
        Validator.requireNonNull(appointment, "Appointment");
        Validator.requireNonNull(type, "Bill type");
        Validator.requireNonNull(plan, "Billing plan");
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new InvalidDataException("Cannot bill cancelled appointment " + appointment.getId());
        }
        if (getBillForAppointment(appointment.getId()).isPresent()) {
            throw new InvalidDataException("Appointment " + appointment.getId() + " is already billed");
        }
        if (!plan.isEligible(appointment.getPatient())) {
            throw new InvalidDataException(appointment.getPatient().getName()
                    + " is not eligible for: " + plan.getDescription());
        }
        Bill bill = BillFactory.createBill(type, IdGenerator.getInstance().nextBillId(), appointment, plan);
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

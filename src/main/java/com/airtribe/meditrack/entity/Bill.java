package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.Payable;

/**
 * Standard consultation bill for one appointment.
 * Base amount = doctor's consultation fee at billing time; tax comes from
 * Constants.TAX_RATE through Payable's default methods.
 */
public class Bill extends MedicalEntity implements Payable {

    private final Appointment appointment;
    /** Captured when the bill is created, so a later fee change does not alter it. */
    private final double consultationFee;
    private boolean paid;

    public Bill(String id, Appointment appointment) {
        super(id);
        if (appointment == null) {
            throw new InvalidDataException("A bill must belong to an appointment");
        }
        this.appointment = appointment;
        this.consultationFee = appointment.getDoctor().getConsultationFee();
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public boolean isPaid() {
        return paid;
    }

    public void markPaid() {
        this.paid = true;
    }

    /** Label shown on the bill; subclasses override it. */
    public String getBillType() {
        return "Consultation";
    }

    @Override
    public double calculateBaseAmount() {
        return consultationFee;
    }

    @Override
    public String generateBill() {
        StringBuilder sb = new StringBuilder();
        sb.append("---------------- MediTrack Bill ----------------\n");
        sb.append(String.format("Bill ID     : %s (%s)%n", getId(), getBillType()));
        sb.append(String.format("Appointment : %s%n", appointment.getId()));
        sb.append(String.format("Patient     : %s%n", appointment.getPatient().getName()));
        sb.append(String.format("Doctor      : Dr. %s%n", appointment.getDoctor().getName()));
        sb.append(lineItems());
        sb.append(String.format("Tax (%.0f%%)   : %10.2f%n", Constants.TAX_RATE * 100, calculateTax()));
        sb.append(String.format("TOTAL       : %10.2f%n", calculateTotal()));
        sb.append(String.format("Status      : %s%n", paid ? "PAID" : "UNPAID"));
        sb.append("------------------------------------------------");
        return sb.toString();
    }

    /** Charge lines before tax; subclasses extend this with their own items. */
    protected String lineItems() {
        return String.format("Consultation: %10.2f%n", consultationFee);
    }

    @Override
    public String getSummary() {
        return String.format("%s | %s | %s | Total: %.2f | %s",
                getId(), getBillType(), appointment.getPatient().getName(),
                calculateTotal(), paid ? "PAID" : "UNPAID");
    }
}

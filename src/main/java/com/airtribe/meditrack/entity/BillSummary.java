package com.airtribe.meditrack.entity;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable snapshot of a bill.
 * - final class: cannot be subclassed to add mutable state
 * - all fields private final, set once in the constructor
 * - no setters; only immutable types (String, double, boolean, LocalDateTime)
 * Because nothing can change after construction it is safe to share between threads.
 */
public final class BillSummary {

    private final String billId;
    private final String appointmentId;
    private final String billType;
    private final String patientName;
    private final String doctorName;
    private final double baseAmount;
    private final double tax;
    private final double total;
    private final boolean paid;
    private final LocalDateTime generatedAt;

    public BillSummary(String billId, String appointmentId, String billType,
                       String patientName, String doctorName,
                       double baseAmount, double tax, double total,
                       boolean paid, LocalDateTime generatedAt) {
        this.billId = billId;
        this.appointmentId = appointmentId;
        this.billType = billType;
        this.patientName = patientName;
        this.doctorName = doctorName;
        this.baseAmount = baseAmount;
        this.tax = tax;
        this.total = total;
        this.paid = paid;
        this.generatedAt = generatedAt;
    }

    /** Builds a snapshot of the bill's current state. */
    public static BillSummary from(Bill bill) {
        Appointment a = bill.getAppointment();
        return new BillSummary(bill.getId(), a.getId(), bill.getType().getDisplayName(),
                a.getPatient().getName(), a.getDoctor().getName(),
                bill.calculateBaseAmount(), bill.calculateTax(), bill.calculateTotal(),
                bill.isPaid(), bill.getCreatedAt());
    }

    public String getBillId() {
        return billId;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getBillType() {
        return billType;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public double getBaseAmount() {
        return baseAmount;
    }

    public double getTax() {
        return tax;
    }

    public double getTotal() {
        return total;
    }

    public boolean isPaid() {
        return paid;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BillSummary)) return false;
        BillSummary other = (BillSummary) o;
        return Double.compare(baseAmount, other.baseAmount) == 0
                && Double.compare(tax, other.tax) == 0
                && Double.compare(total, other.total) == 0
                && paid == other.paid
                && billId.equals(other.billId)
                && appointmentId.equals(other.appointmentId)
                && billType.equals(other.billType)
                && patientName.equals(other.patientName)
                && doctorName.equals(other.doctorName)
                && generatedAt.equals(other.generatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(billId, appointmentId, billType, patientName, doctorName,
                baseAmount, tax, total, paid, generatedAt);
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | Dr. %s | Base %.2f + Tax %.2f = %.2f | %s",
                billId, billType, patientName, doctorName, baseAmount, tax, total,
                paid ? "PAID" : "UNPAID");
    }
}

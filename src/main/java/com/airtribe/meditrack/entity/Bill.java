package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.interfaces.Payable;
import com.airtribe.meditrack.util.MoneyUtil;
import com.airtribe.meditrack.util.Validator;

import java.time.LocalDateTime;

/**
 * Standard consultation bill for one appointment.
 *
 * <p>Gross amount (from the bill type) goes through a {@link BillingPlan} strategy to give the
 * base amount; tax is added by {@link Payable}'s default methods.
 * {@link #generateBill()} is a template method: it fixes the layout and calls
 * {@link #getType()} and {@link #lineItems()}, which subclasses override.
 */
public class Bill extends MedicalEntity implements Payable {

    private static final long serialVersionUID = 1L;

    /** CSV column order used by {@link #toCsvRow()}. */
    public static final String[] CSV_HEADER =
            {"id", "appointmentId", "type", "plan", "consultationFee", "paid", "generatedAt"};

    private final Appointment appointment;
    /** Captured when the bill is created, so a later fee change does not alter it. */
    private final double consultationFee;
    private final BillingPlan plan;
    private boolean paid;

    public Bill(String id, Appointment appointment) {
        this(id, appointment, BillingPlan.STANDARD);
    }

    public Bill(String id, Appointment appointment, BillingPlan plan) {
        this(id, appointment, plan,
                Validator.requireNonNull(appointment, "Appointment").getDoctor().getConsultationFee(),
                LocalDateTime.now());
    }

    /** Full constructor, used when a saved bill is loaded with its original fee and time. */
    public Bill(String id, Appointment appointment, BillingPlan plan,
                double consultationFee, LocalDateTime generatedAt) {
        super(id, generatedAt);
        this.appointment = Validator.requireNonNull(appointment, "Appointment");
        this.plan = Validator.requireNonNull(plan, "Billing plan");
        this.consultationFee = Validator.validateFee(consultationFee);
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public BillingPlan getPlan() {
        return plan;
    }

    public boolean isPaid() {
        return paid;
    }

    public void markPaid() {
        this.paid = true;
    }

    /** Subclasses override this to identify themselves. */
    public BillType getType() {
        return BillType.CONSULTATION;
    }

    /** Charge before the billing plan and tax; subclasses override it. */
    public double calculateGrossAmount() {
        return consultationFee;
    }

    @Override
    public double calculateBaseAmount() {
        return plan.apply(calculateGrossAmount());
    }

    @Override
    public String generateBill() {
        StringBuilder sb = new StringBuilder();
        sb.append("---------------- MediTrack Bill ----------------\n");
        sb.append(textLine("Bill ID", getId() + " (" + getType().getDisplayName() + ")"));
        sb.append(textLine("Appointment", appointment.getId()));
        sb.append(textLine("Patient", appointment.getPatient().getName()));
        sb.append(textLine("Doctor", "Dr. " + appointment.getDoctor().getName()));
        sb.append(textLine("Plan", plan.getDescription()));
        sb.append(lineItems());
        double adjustment = calculateBaseAmount() - calculateGrossAmount();
        if (adjustment != 0) {
            sb.append(amountLine("Plan discount", adjustment));
        }
        sb.append(amountLine("Tax (" + Math.round(Constants.TAX_RATE * 100) + "%)", calculateTax()));
        sb.append(amountLine("TOTAL", calculateTotal()));
        sb.append(textLine("Status", paid ? "PAID" : "UNPAID"));
        sb.append("------------------------------------------------");
        return sb.toString();
    }

    /** Charge lines before plan and tax; subclasses add or replace items. */
    protected String lineItems() {
        return amountLine("Consultation", consultationFee);
    }

    protected static String amountLine(String label, double amount) {
        return String.format("%-14s: %10.2f\n", label, MoneyUtil.round(amount));
    }

    private static String textLine(String label, String value) {
        return String.format("%-14s: %s\n", label, value);
    }

    @Override
    public String getSummary() {
        return String.format("%s | %s | %s | %s | Total: %.2f | %s",
                getId(), getType().getDisplayName(), appointment.getId(),
                appointment.getPatient().getName(), calculateTotal(), paid ? "PAID" : "UNPAID");
    }

    /** Stores the inputs (type, plan, fee); totals are recalculated when loading. */
    public String[] toCsvRow() {
        return new String[]{getId(), appointment.getId(), getType().name(), plan.name(),
                String.valueOf(consultationFee), String.valueOf(paid), getCreatedAt().toString()};
    }
}

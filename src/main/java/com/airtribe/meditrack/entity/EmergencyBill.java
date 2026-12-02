package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;

/**
 * Emergency consultation bill: adds a surcharge on top of the doctor's fee.
 * Overrides calculateBaseAmount(), getBillType() and lineItems(), so calling
 * generateBill() on a Bill reference picks this behaviour at runtime (dynamic dispatch).
 */
public class EmergencyBill extends Bill {

    public EmergencyBill(String id, Appointment appointment) {
        super(id, appointment);
    }

    public double getSurcharge() {
        return getConsultationFee() * Constants.EMERGENCY_SURCHARGE_RATE;
    }

    @Override
    public String getBillType() {
        return "Emergency";
    }

    @Override
    public double calculateBaseAmount() {
        return super.calculateBaseAmount() + getSurcharge();
    }

    @Override
    protected String lineItems() {
        return super.lineItems()
                + String.format("Emergency   : %10.2f%n", getSurcharge());
    }
}

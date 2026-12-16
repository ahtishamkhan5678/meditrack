package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.util.MoneyUtil;

import java.time.LocalDateTime;

/** Emergency consultation: adds a surcharge on top of the doctor's fee. */
public class EmergencyBill extends Bill {

    private static final long serialVersionUID = 1L;

    public EmergencyBill(String id, Appointment appointment) {
        super(id, appointment);
    }

    public EmergencyBill(String id, Appointment appointment, BillingPlan plan) {
        super(id, appointment, plan);
    }

    public EmergencyBill(String id, Appointment appointment, BillingPlan plan,
                         double consultationFee, LocalDateTime generatedAt) {
        super(id, appointment, plan, consultationFee, generatedAt);
    }

    public double getSurcharge() {
        return MoneyUtil.round(getConsultationFee() * Constants.EMERGENCY_SURCHARGE_RATE);
    }

    @Override
    public BillType getType() {
        return BillType.EMERGENCY;
    }

    @Override
    public double calculateGrossAmount() {
        return super.calculateGrossAmount() + getSurcharge();
    }

    @Override
    protected String lineItems() {
        return super.lineItems() + amountLine("Emergency fee", getSurcharge());
    }

    /** Overrides the standard bill: same body, marked as priority. */
    @Override
    public String generateBill() {
        return "*** EMERGENCY - PRIORITY ***\n" + super.generateBill();
    }
}

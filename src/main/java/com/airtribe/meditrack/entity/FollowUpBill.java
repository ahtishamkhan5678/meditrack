package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.util.MoneyUtil;

import java.time.LocalDateTime;

/** Follow-up visit: charged at a fraction of the doctor's normal fee. */
public class FollowUpBill extends Bill {

    private static final long serialVersionUID = 1L;

    public FollowUpBill(String id, Appointment appointment, BillingPlan plan) {
        super(id, appointment, plan);
    }

    public FollowUpBill(String id, Appointment appointment, BillingPlan plan,
                        double consultationFee, LocalDateTime generatedAt) {
        super(id, appointment, plan, consultationFee, generatedAt);
    }

    @Override
    public BillType getType() {
        return BillType.FOLLOW_UP;
    }

    @Override
    public double calculateGrossAmount() {
        return MoneyUtil.round(getConsultationFee() * Constants.FOLLOW_UP_RATE);
    }

    @Override
    protected String lineItems() {
        return amountLine("Follow-up", calculateGrossAmount());
    }

    /** Overrides the standard bill: same body plus a note with the normal fee. */
    @Override
    public String generateBill() {
        return super.generateBill()
                + String.format("\nFollow-up rate applied (normal fee: %.2f)", getConsultationFee());
    }
}

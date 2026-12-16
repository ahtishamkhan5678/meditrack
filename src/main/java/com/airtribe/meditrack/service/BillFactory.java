package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillType;
import com.airtribe.meditrack.entity.BillingPlan;
import com.airtribe.meditrack.entity.EmergencyBill;
import com.airtribe.meditrack.entity.FollowUpBill;
import com.airtribe.meditrack.util.Validator;

import java.time.LocalDateTime;

/** Factory pattern: the one place that decides which {@link Bill} class to create. */
public final class BillFactory {

    private BillFactory() {
        // utility class: no instances
    }

    /** New bill at the doctor's current fee. */
    public static Bill createBill(BillType type, String id, Appointment appointment, BillingPlan plan) {
        Validator.requireNonNull(appointment, "Appointment");
        return createBill(type, id, appointment, plan,
                appointment.getDoctor().getConsultationFee(), LocalDateTime.now());
    }

    /** Bill with a known fee and time; used when loading saved bills. */
    public static Bill createBill(BillType type, String id, Appointment appointment, BillingPlan plan,
                                  double consultationFee, LocalDateTime generatedAt) {
        switch (Validator.requireNonNull(type, "Bill type")) {
            case EMERGENCY:
                return new EmergencyBill(id, appointment, plan, consultationFee, generatedAt);
            case FOLLOW_UP:
                return new FollowUpBill(id, appointment, plan, consultationFee, generatedAt);
            default:
                return new Bill(id, appointment, plan, consultationFee, generatedAt);
        }
    }
}

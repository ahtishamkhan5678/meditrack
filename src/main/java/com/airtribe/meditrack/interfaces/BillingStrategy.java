package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.entity.Patient;

/**
 * Strategy pattern: one interchangeable way of turning a gross charge into what the
 * patient pays before tax. Implementations live in {@code BillingPlan}.
 */
public interface BillingStrategy {

    /** Amount the patient pays, before tax, for the given gross charge. */
    double apply(double grossAmount);

    /** Text shown on the bill. */
    String getDescription();

    /** Whether this patient may use the plan; open to everyone unless overridden. */
    default boolean isEligible(Patient patient) {
        return true;
    }
}

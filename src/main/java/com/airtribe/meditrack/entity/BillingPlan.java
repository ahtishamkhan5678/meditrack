package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.interfaces.BillingStrategy;
import com.airtribe.meditrack.util.MoneyUtil;

/**
 * The available billing strategies. Each constant is one {@link BillingStrategy}
 * implementation; using an enum makes them easy to choose in the menu and to store in CSV.
 */
public enum BillingPlan implements BillingStrategy {

    STANDARD("Standard") {
        @Override
        public double apply(double grossAmount) {
            return grossAmount;
        }
    },

    SENIOR_CITIZEN("Senior citizen discount ("
            + MoneyUtil.percentage(Math.round(Constants.SENIOR_DISCOUNT_RATE * 100), 100) + "%)") {
        @Override
        public double apply(double grossAmount) {
            return MoneyUtil.round(grossAmount * (1 - Constants.SENIOR_DISCOUNT_RATE));
        }

        @Override
        public boolean isEligible(Patient patient) {
            return patient.getAge() >= Constants.SENIOR_AGE;
        }
    },

    INSURANCE("Insurance cover ("
            + MoneyUtil.percentage(Math.round(Constants.INSURANCE_COVERAGE_RATE * 100), 100) + "%)") {
        @Override
        public double apply(double grossAmount) {
            return MoneyUtil.round(grossAmount * (1 - Constants.INSURANCE_COVERAGE_RATE));
        }
    };

    private final String description;

    BillingPlan(String description) {
        this.description = description;
    }

    @Override
    public String getDescription() {
        return description;
    }
}

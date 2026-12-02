package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.constants.Constants;

/** Implemented by anything that can be billed. Tax comes from Constants.TAX_RATE. */
public interface Payable {

    /** Amount before tax. */
    double calculateBaseAmount();

    default double calculateTax() {
        return calculateBaseAmount() * Constants.TAX_RATE;
    }

    default double calculateTotal() {
        return calculateBaseAmount() + calculateTax();
    }

    /** Printable bill; each Payable type decides its own layout (overriding). */
    String generateBill();
}

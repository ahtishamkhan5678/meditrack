package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.util.MoneyUtil;

/** Implemented by anything that can be billed. Tax comes from {@link Constants#TAX_RATE}. */
public interface Payable {

    /** Amount before tax. */
    double calculateBaseAmount();

    default double calculateTax() {
        return MoneyUtil.round(calculateBaseAmount() * Constants.TAX_RATE);
    }

    default double calculateTotal() {
        return MoneyUtil.round(calculateBaseAmount() + calculateTax());
    }

    /** Printable bill; each Payable type decides its own layout (overriding). */
    String generateBill();
}

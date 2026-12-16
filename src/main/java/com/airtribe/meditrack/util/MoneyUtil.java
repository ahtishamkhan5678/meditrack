package com.airtribe.meditrack.util;

/** Money arithmetic and percentages; also the project's example of primitive casting. */
public final class MoneyUtil {

    private MoneyUtil() {
        // utility class: no instances
    }

    /** Rounds to 2 decimal places. Dividing by 100.0 widens the long to a double. */
    public static double round(double amount) {
        long paise = Math.round(amount * 100);
        return paise / 100.0;
    }

    /**
     * Whole-number percentage of {@code part} in {@code total}; 0 when total is 0.
     * The (double) cast matters: long / long would truncate 1/3 to 0.
     */
    public static int percentage(long part, long total) {
        if (total == 0) {
            return 0;
        }
        return (int) Math.round((double) part / total * 100); // narrowing long -> int needs a cast
    }
}

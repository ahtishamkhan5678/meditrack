package com.airtribe.meditrack.entity;

/** Kinds of bill that {@code BillFactory} can create. */
public enum BillType {
    CONSULTATION("Consultation"),
    EMERGENCY("Emergency"),
    FOLLOW_UP("Follow-up");

    private final String displayName;

    BillType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

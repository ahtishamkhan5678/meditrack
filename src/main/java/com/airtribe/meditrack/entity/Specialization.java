package com.airtribe.meditrack.entity;

/** Doctor specializations (enum used instead of free-text strings). */
public enum Specialization {
    GENERAL_PHYSICIAN("General Physician"),
    CARDIOLOGIST("Cardiologist"),
    DERMATOLOGIST("Dermatologist"),
    PEDIATRICIAN("Pediatrician"),
    ORTHOPEDIC("Orthopedic"),
    NEUROLOGIST("Neurologist"),
    ENT("ENT Specialist"),
    GYNECOLOGIST("Gynecologist");

    private final String displayName;

    Specialization(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

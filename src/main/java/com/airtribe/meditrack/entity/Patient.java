package com.airtribe.meditrack.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A patient of the clinic (inheritance: Person -> Patient).
 *
 * Phase 0 minimal contract (fields, constructor, accessors, deep-copy clone) so
 * Appointment/Billing can be built in parallel. Owner: Vagdevi (Module A) — still to add:
 * Validator wiring, Searchable, CSV mapping.
 */
public class Patient extends Person implements Cloneable {

    /** Mutable nested state: the reason clone() must deep-copy. */
    private List<String> medicalHistory = new ArrayList<>();

    public Patient(String id, String name, int age, String phone) {
        super(id, name, age, phone);
    }

    public List<String> getMedicalHistory() {
        return Collections.unmodifiableList(medicalHistory);
    }

    public void addMedicalHistory(String entry) {
        medicalHistory.add(entry);
    }

    /** Deep copy: the clone gets its own medical-history list, not a shared reference. */
    @Override
    public Patient clone() {
        try {
            Patient copy = (Patient) super.clone();
            copy.medicalHistory = new ArrayList<>(this.medicalHistory);
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Patient implements Cloneable", e);
        }
    }

    @Override
    public String getSummary() {
        return String.format("%s | %s | Age %d | %s", getId(), getName(), getAge(), getPhone());
    }
}

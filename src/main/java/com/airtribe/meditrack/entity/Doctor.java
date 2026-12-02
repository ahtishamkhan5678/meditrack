package com.airtribe.meditrack.entity;

/**
 * A doctor in the clinic (inheritance: Person -> Doctor).
 *
 * Phase 0 minimal contract (fields, constructor, accessors, clone) so Appointment/Billing
 * can be built in parallel. Owner: Vagdevi (Module A) — still to add: Validator wiring,
 * Searchable, CSV mapping.
 */
public class Doctor extends Person implements Cloneable {

    private Specialization specialization;
    private double consultationFee;

    public Doctor(String id, String name, int age, String phone,
                  Specialization specialization, double consultationFee) {
        super(id, name, age, phone); // constructor chaining to Person -> MedicalEntity
        this.specialization = specialization;
        this.consultationFee = consultationFee;
    }

    public Specialization getSpecialization() {
        return specialization;
    }

    public void setSpecialization(Specialization specialization) {
        this.specialization = specialization;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(double consultationFee) {
        this.consultationFee = consultationFee;
    }

    /** All fields are primitives, Strings or enums, so a field-by-field copy is already deep. */
    @Override
    public Doctor clone() {
        try {
            return (Doctor) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Doctor implements Cloneable", e);
        }
    }

    @Override
    public String getSummary() {
        return String.format("%s | Dr. %s | %s | Fee: %.2f",
                getId(), getName(), specialization.getDisplayName(), consultationFee);
    }
}

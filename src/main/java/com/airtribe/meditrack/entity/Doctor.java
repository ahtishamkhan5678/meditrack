package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.Searchable;
import com.airtribe.meditrack.util.Validator;

import java.util.Comparator;

/**
 * A doctor in the clinic (inheritance: Person -> Doctor).
 *
 * <p>Adds a {@link Specialization} (enum, not free text) and a consultation fee. All writes are
 * validated through {@link Validator}. Implements {@link Searchable} so keyword search can
 * match on name or specialization.
 *
 * Owner: Vagdevi (Module A).
 */
public class Doctor extends Person implements Cloneable, Searchable {

    private static final long serialVersionUID = 1L;

    public static final Comparator<Doctor> BY_NAME =
            Comparator.comparing(Doctor::getName, String.CASE_INSENSITIVE_ORDER);
    /** Cheapest first; doctors with the same fee are ordered by name. */
    public static final Comparator<Doctor> BY_FEE =
            Comparator.comparingDouble(Doctor::getConsultationFee).thenComparing(BY_NAME);

    /** CSV column order used by {@link #toCsvRow()} and {@link #fromCsvRow(String[])}. */
    public static final String[] CSV_HEADER =
            {"id", "name", "age", "phone", "specialization", "consultationFee"};

    private Specialization specialization;
    private double consultationFee;

    public Doctor(String id, String name, int age, String phone,
                  Specialization specialization, double consultationFee) {
        super(id, name, age, phone); // constructor chaining: Doctor -> Person -> MedicalEntity
        setSpecialization(specialization);
        setConsultationFee(consultationFee);
    }

    public Specialization getSpecialization() {
        return specialization;
    }

    public final void setSpecialization(Specialization specialization) {
        this.specialization = Validator.requireNonNull(specialization, "Specialization");
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public final void setConsultationFee(double consultationFee) {
        this.consultationFee = Validator.validateFee(consultationFee);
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

    /** Matches on ID, name and specialization (both enum name and display name). */
    @Override
    public String getSearchableText() {
        return String.join(" ", getId(), getName(), specialization.name(), specialization.getDisplayName());
    }

    @Override
    public String getSummary() {
        return String.format("%s | Dr. %s | %s | Fee: %.2f",
                getId(), getName(), specialization.getDisplayName(), consultationFee);
    }

    // ---------- CSV mapping (Bonus A) ----------

    public String[] toCsvRow() {
        return new String[]{
                getId(), getName(), String.valueOf(getAge()), getPhone(),
                specialization.name(), String.valueOf(consultationFee)
        };
    }

    /** Rebuilds a Doctor from a row written by {@link #toCsvRow()}; validates every field. */
    public static Doctor fromCsvRow(String[] row) {
        if (row == null || row.length != CSV_HEADER.length) {
            throw new InvalidDataException("Doctor row must have " + CSV_HEADER.length + " columns");
        }
        return new Doctor(
                row[0],
                row[1],
                Validator.parseInt(row[2], "Age"),
                row[3],
                Validator.parseEnum(Specialization.class, row[4], "Specialization"),
                Validator.parseDouble(row[5], "Consultation fee"));
    }
}

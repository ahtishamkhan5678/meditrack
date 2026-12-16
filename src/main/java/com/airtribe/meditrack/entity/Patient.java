package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.Searchable;
import com.airtribe.meditrack.util.Validator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * A patient of the clinic (inheritance: Person -> Patient).
 *
 * <p>Holds a mutable medical-history list, which is why {@link #clone()} must make a
 * <b>deep</b> copy: a shallow copy would share the same list, so adding history to the copy
 * would silently change the original. Implements {@link Searchable} for keyword search.
 *
 * Owner: Vagdevi (Module A).
 */
public class Patient extends Person implements Cloneable, Searchable {

    private static final long serialVersionUID = 1L;

    public static final Comparator<Patient> BY_NAME =
            Comparator.comparing(Patient::getName, String.CASE_INSENSITIVE_ORDER);
    public static final Comparator<Patient> BY_AGE =
            Comparator.comparingInt(Patient::getAge).thenComparing(BY_NAME);

    /** CSV column order used by {@link #toCsvRow()} and {@link #fromCsvRow(String[])}. */
    public static final String[] CSV_HEADER = {"id", "name", "age", "phone", "medicalHistory"};

    /** Separates history entries inside the single medicalHistory CSV column. */
    private static final String HISTORY_SEPARATOR = "|";

    /** Mutable nested state: the reason clone() must deep-copy. */
    private List<String> medicalHistory = new ArrayList<>();

    public Patient(String id, String name, int age, String phone) {
        super(id, name, age, phone); // constructor chaining: Patient -> Person -> MedicalEntity
    }

    /** Read-only view, so callers cannot bypass {@link #addMedicalHistory(String)}. */
    public List<String> getMedicalHistory() {
        return Collections.unmodifiableList(medicalHistory);
    }

    public void addMedicalHistory(String entry) {
        medicalHistory.add(Validator.requireNonBlank(entry, "Medical history entry"));
    }

    /**
     * Deep copy: {@code super.clone()} copies the fields (a shallow copy), then the clone gets
     * its own medical-history list instead of sharing this one. Strings are immutable, so
     * copying the list's references is enough.
     */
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

    /** Matches on ID and name. */
    @Override
    public String getSearchableText() {
        return getId() + " " + getName();
    }

    @Override
    public String getSummary() {
        return String.format("%s | %s | Age %d | %s", getId(), getName(), getAge(), getPhone());
    }

    // ---------- CSV mapping (Bonus A) ----------

    public String[] toCsvRow() {
        List<String> safeHistory = new ArrayList<>();
        for (String entry : medicalHistory) {
            safeHistory.add(entry.replace(HISTORY_SEPARATOR, "/"));
        }
        return new String[]{
                getId(), getName(), String.valueOf(getAge()), getPhone(),
                String.join(HISTORY_SEPARATOR, safeHistory)
        };
    }

    /** Rebuilds a Patient from a row written by {@link #toCsvRow()}; validates every field. */
    public static Patient fromCsvRow(String[] row) {
        if (row == null || row.length != CSV_HEADER.length) {
            throw new InvalidDataException("Patient row must have " + CSV_HEADER.length + " columns");
        }
        Patient patient = new Patient(row[0], row[1], Validator.parseInt(row[2], "Age"), row[3]);
        // split() takes a regex, and '|' is a regex metacharacter, so it must be escaped.
        for (String entry : row[4].split("\\" + HISTORY_SEPARATOR)) {
            if (!entry.isBlank()) {
                patient.addMedicalHistory(entry.trim());
            }
        }
        return patient;
    }
}

package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * CRUD and search for patients.
 *
 * <p><b>Method overloading (compile-time polymorphism):</b> {@code searchPatient} has four
 * versions; the compiler picks one from the argument types:
 * <pre>
 *   searchPatient("P3")            -> by ID            -> Optional&lt;Patient&gt;
 *   searchPatient("ravi", true)    -> by name          -> List&lt;Patient&gt;
 *   searchPatient(30)              -> by exact age     -> List&lt;Patient&gt;
 *   searchPatient(20, 40)          -> by age range     -> List&lt;Patient&gt;
 * </pre>
 * Search by ID and search by name both start with a String, and Java cannot overload on
 * return type alone, so the name search takes a second {@code boolean partialMatch} parameter.
 *
 * <p>No-match conventions match {@link DoctorService}: Optional for ID lookup, empty List for
 * searches, exception for updating a missing ID, false for deleting one.
 *
 * Owner: Vagdevi (Module A).
 */
public class PatientService {

    private final DataStore<Patient> patients;
    private final IdGenerator idGenerator = IdGenerator.getInstance();

    public PatientService(DataStore<Patient> patients) {
        this.patients = Validator.requireNonNull(patients, "Patient store");
    }

    /** Convenience constructor with its own empty store (handy for tests). */
    public PatientService() {
        this(new DataStore<>());
    }

    // ---------- Create ----------

    /** Registers a patient with a newly generated ID. */
    public Patient addPatient(String name, int age, String phone) {
        // Validate before taking an ID, so rejected input does not leave a gap in the numbering.
        Validator.validateName(name);
        Validator.validateAge(age);
        Validator.validatePhone(phone);
        Patient patient = new Patient(idGenerator.nextPatientId(), name, age, phone);
        patients.save(patient);
        return patient;
    }

    /** Adds an existing patient (e.g. loaded from CSV), keeping its ID. */
    public Patient addPatient(Patient patient) {
        Validator.requireNonNull(patient, "Patient");
        if (patients.exists(patient.getId())) {
            throw new InvalidDataException("A patient with ID " + patient.getId() + " already exists");
        }
        idGenerator.registerExistingId(patient.getId());
        patients.save(patient);
        return patient;
    }

    // ---------- Read ----------

    /** Same as {@link #searchPatient(String)}; named to match DoctorService.getDoctorById. */
    public Optional<Patient> getPatientById(String id) {
        return searchPatient(id);
    }

    public List<Patient> getAllPatients() {
        return patients.findAll();
    }

    /** All patients in the given order, e.g. {@link Patient#BY_AGE}. */
    public List<Patient> getAllPatients(Comparator<? super Patient> order) {
        return patients.findAll(order);
    }

    // ---------- Update ----------

    /** Replaces a patient's details; validates every value before changing anything. */
    public Patient updatePatient(String id, String name, int age, String phone) {
        Patient patient = requirePatient(id);
        String validName = Validator.validateName(name);
        int validAge = Validator.validateAge(age);
        String validPhone = Validator.validatePhone(phone);

        patient.setName(validName);
        patient.setAge(validAge);
        patient.setPhone(validPhone);
        return patient;
    }

    public Patient addMedicalHistory(String id, String entry) {
        Patient patient = requirePatient(id);
        patient.addMedicalHistory(entry);
        return patient;
    }

    // ---------- Delete ----------

    /** @return true if a patient was removed, false if the ID did not exist */
    public boolean deletePatient(String id) {
        return id != null && patients.delete(id.trim());
    }

    // ---------- Search (overloaded) ----------

    /** By ID (exact). */
    public Optional<Patient> searchPatient(String id) {
        return id == null ? Optional.empty() : patients.findById(id.trim());
    }

    /**
     * By name, case-insensitive.
     *
     * @param partialMatch true: name contains the text ("ra" finds "Ravi Kumar");
     *                     false: whole name must match
     */
    public List<Patient> searchPatient(String name, boolean partialMatch) {
        List<Patient> result = new ArrayList<>();
        if (name == null || name.isBlank()) {
            return result;
        }
        String query = name.trim().toLowerCase();
        for (Patient patient : patients.findAll()) {
            String patientName = patient.getName().toLowerCase();
            boolean match = partialMatch ? patientName.contains(query) : patientName.equals(query);
            if (match) {
                result.add(patient);
            }
        }
        return result;
    }

    /** By exact age. */
    public List<Patient> searchPatient(int age) {
        return searchPatient(age, age);
    }

    /** By age range, both ends inclusive. */
    public List<Patient> searchPatient(int minAge, int maxAge) {
        if (minAge > maxAge) {
            throw new InvalidDataException("Minimum age " + minAge + " is greater than maximum age " + maxAge);
        }
        List<Patient> result = new ArrayList<>();
        for (Patient patient : patients.findAll()) {
            if (patient.getAge() >= minAge && patient.getAge() <= maxAge) {
                result.add(patient);
            }
        }
        return result;
    }

    /** Case-insensitive keyword search over ID and name (via Searchable). */
    public List<Patient> searchByKeyword(String keyword) {
        List<Patient> result = new ArrayList<>();
        for (Patient patient : patients.findAll()) {
            if (patient.matches(keyword)) {
                result.add(patient);
            }
        }
        return result;
    }

    public int count() {
        return patients.size();
    }

    private Patient requirePatient(String id) {
        return searchPatient(id)
                .orElseThrow(() -> new InvalidDataException("No patient with ID " + id));
    }
}

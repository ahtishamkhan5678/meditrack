package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * CRUD and search for doctors.
 *
 * <p>No-match conventions (integration contract: "Search"):
 * <ul>
 *   <li>lookup by ID returns {@link Optional} (empty when not found);</li>
 *   <li>multi-result searches return a {@link List} (empty when nothing matches, never null);</li>
 *   <li>updating a missing ID throws {@link InvalidDataException}; deleting one returns false.</li>
 * </ul>
 * The {@link DataStore} is passed in, so Main and other services can share one store.
 *
 * Owner: Vagdevi (Module A).
 */
public class DoctorService {

    private final DataStore<Doctor> doctors;
    private final IdGenerator idGenerator = IdGenerator.getInstance();

    public DoctorService(DataStore<Doctor> doctors) {
        this.doctors = Validator.requireNonNull(doctors, "Doctor store");
    }

    /** Convenience constructor with its own empty store (handy for tests). */
    public DoctorService() {
        this(new DataStore<>());
    }

    // ---------- Create ----------

    /** Creates a doctor with a newly generated ID. */
    public Doctor addDoctor(String name, int age, String phone,
                            Specialization specialization, double consultationFee) {
        // Validate before taking an ID, so rejected input does not leave a gap in the numbering.
        Validator.validateName(name);
        Validator.validateAge(age);
        Validator.validatePhone(phone);
        Validator.requireNonNull(specialization, "Specialization");
        Validator.validateFee(consultationFee);
        Doctor doctor = new Doctor(idGenerator.nextDoctorId(), name, age, phone,
                specialization, consultationFee);
        doctors.save(doctor);
        return doctor;
    }

    /** Adds an existing doctor (e.g. loaded from CSV), keeping its ID. */
    public Doctor addDoctor(Doctor doctor) {
        Validator.requireNonNull(doctor, "Doctor");
        if (doctors.exists(doctor.getId())) {
            throw new InvalidDataException("A doctor with ID " + doctor.getId() + " already exists");
        }
        idGenerator.registerExistingId(doctor.getId());
        doctors.save(doctor);
        return doctor;
    }

    // ---------- Read ----------

    public Optional<Doctor> getDoctorById(String id) {
        return id == null ? Optional.empty() : doctors.findById(id.trim());
    }

    public List<Doctor> getAllDoctors() {
        return doctors.findAll();
    }

    /** All doctors in the given order, e.g. {@link Doctor#BY_FEE}. */
    public List<Doctor> getAllDoctors(Comparator<? super Doctor> order) {
        return doctors.findAll(order);
    }

    // ---------- Update ----------

    /**
     * Replaces a doctor's details. Every value is validated <i>before</i> anything is changed,
     * so a bad value never leaves the doctor half-updated.
     */
    public Doctor updateDoctor(String id, String name, int age, String phone,
                               Specialization specialization, double consultationFee) {
        Doctor doctor = requireDoctor(id);
        String validName = Validator.validateName(name);
        int validAge = Validator.validateAge(age);
        String validPhone = Validator.validatePhone(phone);
        Specialization validSpecialization = Validator.requireNonNull(specialization, "Specialization");
        double validFee = Validator.validateFee(consultationFee);

        doctor.setName(validName);
        doctor.setAge(validAge);
        doctor.setPhone(validPhone);
        doctor.setSpecialization(validSpecialization);
        doctor.setConsultationFee(validFee);
        return doctor;
    }

    public Doctor updateConsultationFee(String id, double newFee) {
        Doctor doctor = requireDoctor(id);
        doctor.setConsultationFee(newFee);
        return doctor;
    }

    // ---------- Delete ----------

    /** @return true if a doctor was removed, false if the ID did not exist */
    public boolean deleteDoctor(String id) {
        return id != null && doctors.delete(id.trim());
    }

    // ---------- Search ----------

    public List<Doctor> searchBySpecialization(Specialization specialization) {
        List<Doctor> result = new ArrayList<>();
        if (specialization == null) {
            return result;
        }
        for (Doctor doctor : doctors.findAll()) {
            if (doctor.getSpecialization() == specialization) { // enums are singletons: == is safe
                result.add(doctor);
            }
        }
        return result;
    }

    /** Case-insensitive keyword search over ID, name and specialization (via Searchable). */
    public List<Doctor> searchByKeyword(String keyword) {
        List<Doctor> result = new ArrayList<>();
        for (Doctor doctor : doctors.findAll()) {
            if (doctor.matches(keyword)) {
                result.add(doctor);
            }
        }
        return result;
    }

    public int count() {
        return doctors.size();
    }

    private Doctor requireDoctor(String id) {
        return getDoctorById(id)
                .orElseThrow(() -> new InvalidDataException("No doctor with ID " + id));
    }
}

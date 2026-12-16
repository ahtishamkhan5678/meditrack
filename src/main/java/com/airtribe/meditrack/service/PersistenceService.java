package com.airtribe.meditrack.service;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillType;
import com.airtribe.meditrack.entity.BillingPlan;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.MedicalEntity;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.CSVUtil;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Saves and loads the whole clinic: CSV files for everyday use, and a single binary file
 * (Java serialization) as a backup.
 *
 * <p>Loading reads everything first and only then replaces what is in memory, so a file that
 * cannot be read leaves the current data untouched. Bad rows are skipped and reported.
 */
public class PersistenceService {

    /** Only our own classes and the JDK's may be created while reading a backup. */
    private static final ObjectInputFilter BACKUP_FILTER =
            ObjectInputFilter.Config.createFilter("com.airtribe.meditrack.**;java.base/*;!*");

    private final Path directory;
    private final DataStore<Doctor> doctors;
    private final DataStore<Patient> patients;
    private final DataStore<Appointment> appointments;
    private final DataStore<Bill> bills;

    public PersistenceService(Path directory, DataStore<Doctor> doctors, DataStore<Patient> patients,
                              DataStore<Appointment> appointments, DataStore<Bill> bills) {
        this.directory = directory;
        this.doctors = doctors;
        this.patients = patients;
        this.appointments = appointments;
        this.bills = bills;
    }

    // ---------- CSV ----------

    public boolean hasSavedData() {
        return Files.exists(file(Constants.DOCTORS_FILE)) || Files.exists(file(Constants.PATIENTS_FILE));
    }

    /** Writes all four CSV files, replacing their previous content. */
    public void saveAll() {
        write(Constants.DOCTORS_FILE, Doctor.CSV_HEADER, doctors, Doctor::toCsvRow);
        write(Constants.PATIENTS_FILE, Patient.CSV_HEADER, patients, Patient::toCsvRow);
        write(Constants.APPOINTMENTS_FILE, Appointment.CSV_HEADER, appointments, Appointment::toCsvRow);
        write(Constants.BILLS_FILE, Bill.CSV_HEADER, bills, Bill::toCsvRow);
    }

    /**
     * Replaces the data in memory with the saved CSV data.
     *
     * @return one message per row that was skipped; empty if everything loaded
     */
    public List<String> loadAll() {
        List<String> problems = new ArrayList<>();
        DataStore<Doctor> newDoctors = read(Constants.DOCTORS_FILE, Doctor.CSV_HEADER,
                Doctor::fromCsvRow, problems);
        DataStore<Patient> newPatients = read(Constants.PATIENTS_FILE, Patient.CSV_HEADER,
                Patient::fromCsvRow, problems);
        // Appointments need the doctors and patients, and bills need the appointments.
        DataStore<Appointment> newAppointments = read(Constants.APPOINTMENTS_FILE, Appointment.CSV_HEADER,
                row -> toAppointment(row, newDoctors, newPatients), problems);
        DataStore<Bill> newBills = read(Constants.BILLS_FILE, Bill.CSV_HEADER,
                row -> toBill(row, newAppointments), problems);

        replaceData(newDoctors.findAll(), newPatients.findAll(), newAppointments.findAll(), newBills.findAll());
        return problems;
    }

    private static Appointment toAppointment(String[] row, DataStore<Doctor> doctors, DataStore<Patient> patients) {
        Appointment appointment = new Appointment(row[0],
                require(doctors, row[1], "doctor"),
                require(patients, row[2], "patient"),
                DateUtil.parseDateTime(row[3]),
                row[5]);
        appointment.setStatus(Validator.parseEnum(AppointmentStatus.class, row[4], "Status"));
        return appointment;
    }

    private static Bill toBill(String[] row, DataStore<Appointment> appointments) {
        Bill bill = BillFactory.createBill(
                Validator.parseEnum(BillType.class, row[2], "Bill type"),
                row[0],
                require(appointments, row[1], "appointment"),
                Validator.parseEnum(BillingPlan.class, row[3], "Billing plan"),
                Validator.parseDouble(row[4], "Consultation fee"),
                DateUtil.parseTimestamp(row[6]));
        if (Boolean.parseBoolean(row[5])) {
            bill.markPaid();
        }
        return bill;
    }

    private static <T extends MedicalEntity> T require(DataStore<T> store, String id, String name) {
        return store.findById(id)
                .orElseThrow(() -> new InvalidDataException("unknown " + name + " " + id));
    }

    private <T extends MedicalEntity> void write(String name, String[] header, DataStore<T> store,
                                                 Function<T, String[]> toRow) {
        List<String[]> rows = new ArrayList<>();
        for (T item : store) { // DataStore is Iterable
            rows.add(toRow.apply(item));
        }
        CSVUtil.writeRows(file(name).toString(), header, rows);
    }

    private <T extends MedicalEntity> DataStore<T> read(String name, String[] header,
                                                        Function<String[], T> fromRow, List<String> problems) {
        DataStore<T> result = new DataStore<>();
        for (String[] row : CSVUtil.readRows(file(name).toString(), header.length, problems)) {
            try {
                T item = fromRow.apply(row);
                if (result.exists(item.getId())) {
                    throw new InvalidDataException("duplicate ID");
                }
                result.save(item);
            } catch (InvalidDataException e) {
                problems.add(name + ", row " + row[0] + " skipped: " + e.getMessage());
            }
        }
        return result;
    }

    // ---------- Binary backup (Java serialization) ----------

    public boolean hasBackup() {
        return Files.exists(file(Constants.BACKUP_FILE));
    }

    /** Writes everything to one file. Shared references are kept, so the object graph survives. */
    public Path backup() {
        Path target = file(Constants.BACKUP_FILE);
        try {
            Files.createDirectories(directory);
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(target))) {
                out.writeObject(new ArrayList<>(doctors.findAll()));
                out.writeObject(new ArrayList<>(patients.findAll()));
                out.writeObject(new ArrayList<>(appointments.findAll()));
                out.writeObject(new ArrayList<>(bills.findAll()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write backup " + target, e);
        }
        return target;
    }

    /** Replaces the data in memory with the backup. */
    @SuppressWarnings("unchecked") // backup() wrote exactly these four lists, in this order
    public void restore() {
        Path source = file(Constants.BACKUP_FILE);
        if (!Files.exists(source)) {
            throw new InvalidDataException("There is no backup at " + source);
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(source))) {
            in.setObjectInputFilter(BACKUP_FILTER);
            List<Doctor> savedDoctors = (List<Doctor>) in.readObject();
            List<Patient> savedPatients = (List<Patient>) in.readObject();
            List<Appointment> savedAppointments = (List<Appointment>) in.readObject();
            List<Bill> savedBills = (List<Bill>) in.readObject();
            replaceData(savedDoctors, savedPatients, savedAppointments, savedBills);
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new InvalidDataException("Backup " + source + " is damaged or not readable", e);
        }
    }

    // ---------- shared ----------

    private void replaceData(List<Doctor> newDoctors, List<Patient> newPatients,
                             List<Appointment> newAppointments, List<Bill> newBills) {
        doctors.replaceAll(newDoctors);
        patients.replaceAll(newPatients);
        appointments.replaceAll(newAppointments);
        bills.replaceAll(newBills);
        registerIds(doctors);
        registerIds(patients);
        registerIds(appointments);
        registerIds(bills);
    }

    /** New IDs must continue after the loaded ones. */
    private static void registerIds(DataStore<? extends MedicalEntity> store) {
        for (MedicalEntity entity : store) {
            IdGenerator.getInstance().registerExistingId(entity.getId());
        }
    }

    private Path file(String name) {
        return directory.resolve(name);
    }
}

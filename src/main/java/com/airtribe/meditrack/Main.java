package com.airtribe.meditrack;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillType;
import com.airtribe.meditrack.entity.BillingPlan;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.MedicalEntity;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.service.AnalyticsService;
import com.airtribe.meditrack.service.AppointmentService;
import com.airtribe.meditrack.service.BillingService;
import com.airtribe.meditrack.service.ConsoleNotifier;
import com.airtribe.meditrack.service.DoctorService;
import com.airtribe.meditrack.service.PatientService;
import com.airtribe.meditrack.service.PersistenceService;
import com.airtribe.meditrack.service.ReminderService;
import com.airtribe.meditrack.util.AIHelper;
import com.airtribe.meditrack.util.AppConfig;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.Validator;

import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Entry point: the menu-driven console UI. It only reads input and prints results; all rules
 * live in the services.
 *
 * <pre>
 * java -jar target/meditrack-1.0-SNAPSHOT.jar [--loadData | --demo | --help]
 * </pre>
 */
public class Main {

    private static final int SUGGESTED_SLOTS = 5;

    private final Scanner in = new Scanner(System.in);
    private final AppConfig config = AppConfig.getInstance();

    private final DoctorService doctorService;
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final BillingService billingService;
    private final AnalyticsService analyticsService = new AnalyticsService();
    private final PersistenceService persistenceService;
    private final ReminderService reminderService;

    /** True once memory holds everything that is in the CSV files, so saving loses nothing. */
    private boolean inSyncWithFiles;

    public Main() {
        DataStore<Doctor> doctors = new DataStore<>();
        DataStore<Patient> patients = new DataStore<>();
        DataStore<Appointment> appointments = new DataStore<>();
        DataStore<Bill> bills = new DataStore<>();
        doctorService = new DoctorService(doctors);
        patientService = new PatientService(patients);
        appointmentService = new AppointmentService(appointments);
        billingService = new BillingService(bills);
        persistenceService = new PersistenceService(config.getDataDirectory(),
                doctors, patients, appointments, bills);
        reminderService = new ReminderService(appointmentService);
    }

    public static void main(String[] args) {
        List<String> options = Arrays.asList(args);
        for (String option : options) {
            boolean known = option.equals(Constants.LOAD_DATA_FLAG)
                    || option.equals(Constants.DEMO_FLAG) || option.equals(Constants.HELP_FLAG);
            if (!known) {
                System.err.println("Unknown option: " + option);
                printUsage();
                System.exit(2);
            }
        }
        if (options.contains(Constants.HELP_FLAG)) {
            printUsage();
            return;
        }
        new Main().run(options.contains(Constants.LOAD_DATA_FLAG), options.contains(Constants.DEMO_FLAG));
    }

    private static void printUsage() {
        System.out.println("Usage: java -jar meditrack-1.0-SNAPSHOT.jar [options]");
        System.out.println("  --loadData  load the saved CSV data on startup");
        System.out.println("  --demo      add sample doctors, patients and appointments");
        System.out.println("  --help      show this help");
    }

    private void run(boolean loadData, boolean demo) {
        System.out.println("=== " + config.getClinicName() + " - Clinic & Appointment Management ===");
        try {
            if (loadData) {
                attempt(this::loadData);
            }
            if (demo) {
                attempt(this::addDemoData);
            }
            // Registered after the demo data, so startup is not flooded with notifications.
            appointmentService.addObserver(new ConsoleNotifier());
            reminderService.sendDueReminders(); // first check here, so it prints above the menu
            reminderService.start(Constants.REMINDER_INTERVAL_MILLIS);
            mainMenu();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed; exiting without saving.");
        } finally {
            reminderService.stop();
        }
    }

    // ---------- Menus ----------

    private void mainMenu() {
        while (true) {
            int choice = choose("Main menu", "Exit", "Doctors", "Patients", "Appointments", "Billing",
                    "Search", "Analytics", "Smart assistant (symptoms and slots)", "Save / load data");
            switch (choice) {
                case 1: doctorMenu(); break;
                case 2: patientMenu(); break;
                case 3: appointmentMenu(); break;
                case 4: billingMenu(); break;
                case 5: searchMenu(); break;
                case 6: attempt(this::showAnalytics); break;
                case 7: attempt(this::smartAssistant); break;
                case 8: dataMenu(); break;
                default:
                    if (readYesNo("Save data before exiting?") && !attempt(this::saveData)) {
                        System.out.println("Nothing was saved, so you are back at the menu.");
                        break;
                    }
                    System.out.println("Goodbye!");
                    return;
            }
        }
    }

    private void doctorMenu() {
        while (true) {
            switch (choose("Doctors", "Back", "Add", "List by name", "List by fee", "Update", "Delete")) {
                case 1: attempt(this::addDoctor); break;
                case 2: printAll(doctorService.getAllDoctors(Doctor.BY_NAME)); break;
                case 3: printAll(doctorService.getAllDoctors(Doctor.BY_FEE)); break;
                case 4: attempt(this::updateDoctor); break;
                case 5: attempt(this::deleteDoctor); break;
                default: return;
            }
        }
    }

    private void patientMenu() {
        while (true) {
            switch (choose("Patients", "Back", "Add", "List by name", "List by age", "View details",
                    "Update", "Add medical history", "Delete")) {
                case 1: attempt(this::addPatient); break;
                case 2: printAll(patientService.getAllPatients(Patient.BY_NAME)); break;
                case 3: printAll(patientService.getAllPatients(Patient.BY_AGE)); break;
                case 4: attempt(this::viewPatient); break;
                case 5: attempt(this::updatePatient); break;
                case 6: attempt(this::addMedicalHistory); break;
                case 7: attempt(this::deletePatient); break;
                default: return;
            }
        }
    }

    private void appointmentMenu() {
        while (true) {
            switch (choose("Appointments", "Back", "Create", "View all", "View one", "View for a doctor",
                    "View for a patient", "Confirm", "Cancel", "Complete")) {
                case 1: attempt(this::createAppointment); break;
                case 2: printAll(appointmentService.getAllAppointments()); break;
                case 3: attempt(() -> System.out.println(appointmentService.getAppointment(readId("Appointment ID")))); break;
                case 4: attempt(() -> printAll(appointmentService.getAppointmentsForDoctor(readDoctor().getId()))); break;
                case 5: attempt(() -> printAll(appointmentService.getAppointmentsForPatient(readPatient().getId()))); break;
                case 6: attempt(() -> appointmentService.confirmAppointment(readId("Appointment ID"))); break;
                case 7: attempt(this::cancelAppointment); break;
                case 8: attempt(() -> appointmentService.completeAppointment(readId("Appointment ID"))); break;
                default: return;
            }
        }
    }

    private void billingMenu() {
        while (true) {
            switch (choose("Billing", "Back", "Generate bill", "View bill", "List bill summaries", "Mark as paid")) {
                case 1: attempt(this::generateBill); break;
                case 2: attempt(() -> System.out.println(readBill().generateBill())); break;
                case 3: printAll(billingService.getAllBillSummaries()); break;
                case 4: attempt(() -> {
                    String id = readId("Bill ID");
                    billingService.markPaid(id);
                    System.out.println("Bill " + id + " marked as paid.");
                }); break;
                default: return;
            }
        }
    }

    private void searchMenu() {
        while (true) {
            switch (choose("Search", "Back", "Doctors by keyword", "Doctors by specialization",
                    "Patient by ID", "Patients by name", "Patients by age", "Patients by age range")) {
                case 1: printAll(doctorService.searchByKeyword(readText("Name, ID or specialization"))); break;
                case 2: attempt(() -> printAll(doctorService.searchBySpecialization(
                        chooseEnum("Specialization", Specialization.values())))); break;
                // The next four all call an overload of searchPatient().
                case 3: patientService.searchPatient(readId("Patient ID"))
                        .ifPresentOrElse(System.out::println, () -> System.out.println("(none)")); break;
                case 4: printAll(patientService.searchPatient(readText("Name"), true)); break;
                case 5: attempt(() -> printAll(patientService.searchPatient(readInt("Age")))); break;
                case 6: attempt(() -> printAll(patientService.searchPatient(
                        readInt("From age"), readInt("To age")))); break;
                default: return;
            }
        }
    }

    private void dataMenu() {
        while (true) {
            switch (choose("Save / load data", "Back", "Save to CSV", "Load from CSV",
                    "Write binary backup", "Restore binary backup")) {
                case 1: attempt(this::saveData); break;
                case 2: attempt(() -> {
                    if (confirmDiscardMemory()) {
                        loadData();
                    }
                }); break;
                case 3: attempt(this::writeBackup); break;
                case 4: attempt(() -> {
                    if (confirmDiscardMemory()) {
                        persistenceService.restore();
                        inSyncWithFiles = false;
                        System.out.println("Backup restored: " + describeData());
                    }
                }); break;
                default: return;
            }
        }
    }

    // ---------- Doctors and patients ----------

    private void addDoctor() {
        Doctor doctor = doctorService.addDoctor(readText("Name"), readInt("Age"), readText("Phone (10 digits)"),
                chooseEnum("Specialization", Specialization.values()), readDouble("Consultation fee"));
        System.out.println("Added: " + doctor);
    }

    private void updateDoctor() {
        Doctor d = readDoctor();
        System.out.println("Press Enter to keep the current value.");
        String name = readText("Name", d.getName());
        int age = Validator.parseInt(readText("Age", String.valueOf(d.getAge())), "Age");
        String phone = readText("Phone", d.getPhone());
        Specialization specialization = Validator.parseEnum(Specialization.class,
                readText("Specialization", d.getSpecialization().name()), "Specialization");
        double fee = Validator.parseDouble(
                readText("Consultation fee", String.valueOf(d.getConsultationFee())), "Consultation fee");
        System.out.println("Updated: " + doctorService.updateDoctor(d.getId(), name, age, phone, specialization, fee));
    }

    private void deleteDoctor() {
        Doctor d = readDoctor();
        requireNoAppointments(appointmentService.getAppointmentsForDoctor(d.getId()), "Dr. " + d.getName());
        if (readYesNo("Delete " + d + "?")) {
            doctorService.deleteDoctor(d.getId());
            System.out.println("Deleted.");
        }
    }

    private void addPatient() {
        Patient patient = patientService.addPatient(readText("Name"), readInt("Age"), readText("Phone (10 digits)"));
        System.out.println("Added: " + patient);
    }

    private void viewPatient() {
        Patient p = readPatient();
        System.out.println(p);
        System.out.println("Medical history: "
                + (p.getMedicalHistory().isEmpty() ? "(none)" : String.join(", ", p.getMedicalHistory())));
    }

    private void updatePatient() {
        Patient p = readPatient();
        System.out.println("Press Enter to keep the current value.");
        String name = readText("Name", p.getName());
        int age = Validator.parseInt(readText("Age", String.valueOf(p.getAge())), "Age");
        String phone = readText("Phone", p.getPhone());
        System.out.println("Updated: " + patientService.updatePatient(p.getId(), name, age, phone));
    }

    private void addMedicalHistory() {
        Patient p = readPatient();
        patientService.addMedicalHistory(p.getId(), readText("Condition"));
        System.out.println("Medical history: " + String.join(", ", p.getMedicalHistory()));
    }

    private void deletePatient() {
        Patient p = readPatient();
        requireNoAppointments(appointmentService.getAppointmentsForPatient(p.getId()), p.getName());
        if (readYesNo("Delete " + p + "?")) {
            patientService.deletePatient(p.getId());
            System.out.println("Deleted.");
        }
    }

    /** Deleting someone with appointments would leave those records pointing at nobody. */
    private static void requireNoAppointments(List<Appointment> appointments, String name) {
        if (!appointments.isEmpty()) {
            throw new InvalidDataException("Cannot delete " + name + ": "
                    + appointments.size() + " appointment(s) on record");
        }
    }

    // ---------- Appointments and billing ----------

    private void createAppointment() {
        Doctor doctor = readDoctor();
        Patient patient = readPatient();
        List<LocalDateTime> slots = AIHelper.suggestSlots(doctor, appointmentService.getAllAppointments(),
                LocalDateTime.now(), SUGGESTED_SLOTS);
        book(doctor, patient, readTime(slots));
    }

    private void book(Doctor doctor, Patient patient, LocalDateTime time) {
        Appointment a = appointmentService.createAppointment(doctor, patient, time, readText("Reason"));
        System.out.println("Booked: " + a);
    }

    /** Lets the user pick a suggested slot by number or type any other time. */
    private LocalDateTime readTime(List<LocalDateTime> slots) {
        System.out.println("Next free slots:");
        for (int i = 0; i < slots.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + DateUtil.format(slots.get(i)));
        }
        String answer = readText("Slot number, or a time as " + DateUtil.DATE_TIME_PATTERN);
        if (answer.matches("\\d{1,2}")) {
            int number = Integer.parseInt(answer);
            if (number < 1 || number > slots.size()) {
                throw new InvalidDataException("There is no slot " + number);
            }
            return slots.get(number - 1);
        }
        return DateUtil.parseDateTime(answer);
    }

    private void cancelAppointment() throws AppointmentNotFoundException {
        String id = readId("Appointment ID");
        if (billingService.getBillForAppointment(id).isPresent()) {
            throw new InvalidDataException("Appointment " + id + " is already billed and cannot be cancelled");
        }
        appointmentService.cancelAppointment(id);
    }

    private void generateBill() throws AppointmentNotFoundException {
        Appointment a = appointmentService.getAppointment(readId("Appointment ID"));
        BillType type = chooseEnum("Bill type", BillType.values());
        BillingPlan plan = chooseEnum("Billing plan", BillingPlan.values());
        System.out.println(billingService.generateBill(a, type, plan).generateBill());
    }

    // ---------- Analytics and assistant ----------

    private void showAnalytics() {
        List<Doctor> doctors = doctorService.getAllDoctors();
        List<Appointment> appointments = appointmentService.getAllAppointments();
        System.out.println("\n-- Analytics --");
        System.out.printf("Average consultation fee: %.2f%n", analyticsService.averageConsultationFee(doctors));
        System.out.println("Average fee by specialization:");
        analyticsService.averageFeeBySpecialization(doctors).forEach((specialization, fee) ->
                System.out.printf("  %-20s %10.2f%n", specialization.getDisplayName(), fee));
        System.out.println("Appointments per doctor (cancelled excluded):");
        analyticsService.appointmentsPerDoctor(appointments).forEach((doctor, count) ->
                System.out.printf("  %-30s %d%n", doctor, count));
        System.out.println("Appointments by status: " + analyticsService.appointmentsByStatus(appointments));
        System.out.println("Cancellation rate: " + analyticsService.cancellationRate(appointments) + "%");
        System.out.printf("Revenue from paid bills: %.2f%n",
                analyticsService.totalRevenue(billingService.getAllBills()));
    }

    private void smartAssistant() {
        String symptoms = readText("Describe the symptoms");
        System.out.println("Suggested specialization: "
                + AIHelper.recommendSpecialization(symptoms).getDisplayName()
                + " (keyword rules only, not medical advice)");
        List<Doctor> matches = AIHelper.recommendDoctors(symptoms, doctorService.getAllDoctors());
        if (matches.isEmpty()) {
            System.out.println("No suitable doctor is registered.");
            return;
        }
        printAll(matches);
        Doctor best = matches.get(0);
        List<LocalDateTime> slots = AIHelper.suggestSlots(best, appointmentService.getAllAppointments(),
                LocalDateTime.now(), SUGGESTED_SLOTS);
        if (readYesNo("Book with Dr. " + best.getName() + "?")) {
            book(best, readPatient(), readTime(slots));
        } else {
            System.out.println("Next free slots for Dr. " + best.getName() + ":");
            slots.forEach(slot -> System.out.println("  " + DateUtil.format(slot)));
        }
    }

    // ---------- Data ----------

    private void loadData() {
        if (!persistenceService.hasSavedData()) {
            System.out.println("No saved data in '" + config.getDataDirectory() + "' yet.");
            return;
        }
        List<String> problems = persistenceService.loadAll();
        problems.forEach(problem -> System.out.println("WARNING: " + problem));
        // After skipped rows, saving would drop them from the files, so saveData() must ask first.
        inSyncWithFiles = problems.isEmpty();
        System.out.println("Loaded " + describeData());
    }

    private void saveData() {
        if (persistenceService.hasSavedData() && !inSyncWithFiles
                && !readYesNo("The saved files contain data that is not loaded. Replace them?")) {
            throw new InvalidDataException("Not saved; the existing files were kept");
        }
        persistenceService.saveAll();
        inSyncWithFiles = true;
        System.out.println("Saved " + describeData() + " to '" + config.getDataDirectory() + "'");
    }

    private void writeBackup() {
        if (persistenceService.hasBackup() && !readYesNo("Replace the existing backup?")) {
            return;
        }
        System.out.println("Backup written to " + persistenceService.backup());
    }

    private boolean confirmDiscardMemory() {
        boolean empty = doctorService.count() == 0 && patientService.count() == 0;
        return empty || readYesNo("This replaces the data currently in memory. Continue?");
    }

    private String describeData() {
        return String.format("%d doctors, %d patients, %d appointments, %d bills",
                doctorService.count(), patientService.count(),
                appointmentService.getAllAppointments().size(), billingService.getAllBills().size());
    }

    private void addDemoData() {
        Doctor asha = doctorService.addDoctor("Asha Rao", 45, "9876543210", Specialization.CARDIOLOGIST, 1000);
        doctorService.addDoctor("Vikram Shah", 50, "9876543211", Specialization.CARDIOLOGIST, 1500);
        Doctor neha = doctorService.addDoctor("Neha Iyer", 38, "9876543212", Specialization.DERMATOLOGIST, 800);
        doctorService.addDoctor("Anil Mehta", 41, "9876543213", Specialization.GENERAL_PHYSICIAN, 500);
        Patient ravi = patientService.addPatient("Ravi Kumar", 30, "9123456780");
        patientService.addMedicalHistory(ravi.getId(), "Asthma");
        Patient meena = patientService.addPatient("Meena Joshi", 67, "9123456781");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime ashaSlot = AIHelper.suggestSlots(asha, List.of(), now, 1).get(0);
        LocalDateTime nehaSlot = AIHelper.suggestSlots(neha, List.of(), now, 2).get(1);
        appointmentService.createAppointment(asha, ravi, ashaSlot, "Chest pain");
        appointmentService.createAppointment(neha, meena, nehaSlot, "Skin rash");
        System.out.println("Demo data added: " + describeData());
    }

    // ---------- Console helpers ----------

    /** A menu action; may fail with either of the project's exceptions. */
    @FunctionalInterface
    private interface Action {
        void run() throws AppointmentNotFoundException;
    }

    /**
     * Runs an action and prints a friendly message if it fails, so the menu keeps going.
     *
     * @return true if the action succeeded
     */
    private boolean attempt(Action action) {
        try {
            action.run();
            return true;
        } catch (InvalidDataException | AppointmentNotFoundException e) {
            System.out.println("ERROR: " + e.getMessage());
        } catch (UncheckedIOException e) {
            System.out.println("ERROR: " + e.getMessage() + " (" + e.getCause().getMessage() + ")");
        }
        return false;
    }

    /** Shows numbered options plus 0 and repeats until a valid number is typed. */
    private int choose(String title, String zeroOption, String... options) {
        System.out.println("\n== " + title + " ==");
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + ". " + options[i]);
        }
        System.out.println("  0. " + zeroOption);
        while (true) {
            String answer = readText("Choose");
            if (answer.matches("\\d{1,2}") && Integer.parseInt(answer) <= options.length) {
                return Integer.parseInt(answer);
            }
            System.out.println("Please enter a number from 0 to " + options.length + ".");
        }
    }

    private <E extends Enum<E>> E chooseEnum(String title, E[] values) {
        System.out.println(title + ":");
        for (E value : values) {
            System.out.println("  " + (value.ordinal() + 1) + ". " + value.name());
        }
        int number = readInt("Number");
        if (number < 1 || number > values.length) {
            throw new InvalidDataException(title + " must be from 1 to " + values.length);
        }
        return values[number - 1];
    }

    private String readText(String prompt) {
        System.out.print(prompt + ": ");
        return in.nextLine().trim();
    }

    private String readText(String prompt, String currentValue) {
        String answer = readText(prompt + " [" + currentValue + "]");
        return answer.isEmpty() ? currentValue : answer;
    }

    private int readInt(String prompt) {
        return Validator.parseInt(readText(prompt), prompt);
    }

    private double readDouble(String prompt) {
        return Validator.parseDouble(readText(prompt), prompt);
    }

    private boolean readYesNo(String question) {
        while (true) {
            String answer = readText(question + " (y/n)").toLowerCase();
            if (answer.equals("y") || answer.equals("yes")) {
                return true;
            }
            if (answer.equals("n") || answer.equals("no")) {
                return false;
            }
            System.out.println("Please answer y or n.");
        }
    }

    /** IDs are stored in upper case, so "d1" finds D1. */
    private String readId(String prompt) {
        return readText(prompt).toUpperCase();
    }

    private Doctor readDoctor() {
        String id = readId("Doctor ID");
        return doctorService.getDoctorById(id)
                .orElseThrow(() -> new InvalidDataException("No doctor with ID " + id));
    }

    private Patient readPatient() {
        String id = readId("Patient ID");
        return patientService.getPatientById(id)
                .orElseThrow(() -> new InvalidDataException("No patient with ID " + id));
    }

    private Bill readBill() {
        String id = readId("Bill ID");
        return billingService.getBill(id)
                .orElseThrow(() -> new InvalidDataException("No bill with ID " + id));
    }

    private static void printAll(Collection<?> items) {
        if (items.isEmpty()) {
            System.out.println("(none)");
        }
        for (Object item : items) {
            System.out.println(item);
        }
    }
}

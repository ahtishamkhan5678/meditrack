package com.airtribe.meditrack.test;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentEvent;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillSummary;
import com.airtribe.meditrack.entity.BillType;
import com.airtribe.meditrack.entity.BillingPlan;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.EmergencyBill;
import com.airtribe.meditrack.entity.FollowUpBill;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.AppointmentObserver;
import com.airtribe.meditrack.interfaces.Payable;
import com.airtribe.meditrack.service.AnalyticsService;
import com.airtribe.meditrack.service.AppointmentService;
import com.airtribe.meditrack.service.BillFactory;
import com.airtribe.meditrack.service.BillingService;
import com.airtribe.meditrack.service.DoctorService;
import com.airtribe.meditrack.service.PatientService;
import com.airtribe.meditrack.service.PersistenceService;
import com.airtribe.meditrack.service.ReminderService;
import com.airtribe.meditrack.util.AIHelper;
import com.airtribe.meditrack.util.AppConfig;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.MoneyUtil;
import com.airtribe.meditrack.util.Validator;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manual test runner (no JUnit, as required by the brief).
 * Run: java -cp target/classes com.airtribe.meditrack.test.TestRunner
 */
public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=== MediTrack manual tests ===");

        section("Doctor / Patient contract");
        testDoctorInheritance();
        testPatientDeepCopy();

        section("Appointment");
        testAppointmentDefaults();
        testAppointmentValidation();
        testAppointmentDeepVsShallowCopy();

        section("Bill");
        testBillTax();
        testEmergencyBillOverriding();
        testBillFeeIsCaptured();

        section("BillSummary (immutable)");
        testBillSummarySnapshot();
        testBillSummaryIsImmutable();

        section("BillingService");
        testBillingServiceGenerate();
        testBillingServiceRules();
        testBillingServicePayment();

        section("AppointmentService");
        testAppointmentServiceCreateAndView();
        testAppointmentServiceRules();
        testAppointmentServiceStatusFlow();

        section("Analytics (Streams & Lambdas)");
        testAnalyticsDoctors();
        testAnalyticsAppointments();

        section("Validator, DateUtil and exception chaining");
        testValidator();
        testDateUtil();

        section("Primitive types and casting");
        testCasting();

        section("DoctorService / PatientService");
        testDoctorCrudAndSearch();
        testPatientCrudAndOverloadedSearch();

        section("DataStore: generics, iterator, comparators, equals/hashCode");
        testDataStore();

        section("Singleton and concurrency");
        testSingletons();
        testConcurrentIds();
        testConcurrentBooking();

        section("Factory and Strategy");
        testBillFactory();
        testBillingPlans();

        section("Observer and reminders");
        testObserver();
        testReminders();

        section("AI helper");
        testSymptomRules();
        testSlotSuggestions();

        section("Persistence: CSV and serialization");
        testCsvRoundTrip();
        testCsvBadRows();
        testBackup();

        System.out.printf("%nPassed: %d, Failed: %d%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------- helpers shared by tests ----------

    static Doctor sampleDoctor() {
        return new Doctor("D1", "Asha Rao", 45, "9876543210", Specialization.CARDIOLOGIST, 1000.0);
    }

    static Patient samplePatient() {
        Patient p = new Patient("P1", "Ravi Kumar", 30, "9123456780");
        p.addMedicalHistory("Asthma");
        return p;
    }

    // ---------- Doctor / Patient ----------

    static void testDoctorInheritance() {
        Doctor d = sampleDoctor();
        check("Doctor inherits name from Person", "Asha Rao".equals(d.getName()));
        check("Doctor inherits id from MedicalEntity", "D1".equals(d.getId()));
    }

    static void testPatientDeepCopy() {
        Patient original = samplePatient();
        Patient copy = original.clone();
        copy.addMedicalHistory("Diabetes");
        copy.setName("Changed");
        check("Patient clone is a different object", copy != original);
        check("Patient clone has its own history list", original.getMedicalHistory().size() == 1);
        check("Changing clone's name leaves original intact", "Ravi Kumar".equals(original.getName()));
    }

    // ---------- Appointment ----------

    static Appointment sampleAppointment() {
        return new Appointment("A1", sampleDoctor(), samplePatient(),
                LocalDateTime.now().plusDays(1), "Chest pain");
    }

    static void testAppointmentDefaults() {
        Appointment a = sampleAppointment();
        check("New appointment starts as PENDING", a.getStatus() == AppointmentStatus.PENDING);
        check("PENDING appointment is active", a.isActive());
        a.setStatus(AppointmentStatus.CANCELLED);
        check("CANCELLED appointment is not active", !a.isActive());
    }

    static void testAppointmentValidation() {
        check("Appointment without doctor is rejected", throwsInvalidData(() ->
                new Appointment("A2", null, samplePatient(), LocalDateTime.now(), "x")));
        check("Appointment without time is rejected", throwsInvalidData(() ->
                new Appointment("A3", sampleDoctor(), samplePatient(), null, "x")));
        check("Blank appointment ID is rejected", throwsInvalidData(() ->
                new Appointment(" ", sampleDoctor(), samplePatient(), LocalDateTime.now(), "x")));
    }

    static void testAppointmentDeepVsShallowCopy() {
        Appointment original = sampleAppointment();

        Appointment shallow = original.shallowCopy();
        check("Shallow copy shares the same Patient object", shallow.getPatient() == original.getPatient());

        Appointment deep = original.clone();
        check("Deep copy has its own Patient object", deep.getPatient() != original.getPatient());
        check("Deep copy has its own Doctor object", deep.getDoctor() != original.getDoctor());

        deep.getPatient().addMedicalHistory("Hypertension");
        deep.getDoctor().setConsultationFee(5000);
        deep.setStatus(AppointmentStatus.CONFIRMED);
        check("Changing deep copy's patient leaves original intact",
                original.getPatient().getMedicalHistory().size() == 1);
        check("Changing deep copy's doctor leaves original intact",
                original.getDoctor().getConsultationFee() == 1000.0);
        check("Changing deep copy's status leaves original intact",
                original.getStatus() == AppointmentStatus.PENDING);
        check("Deep copy keeps the same ID (equals)", deep.equals(original));
    }

    // ---------- Bill ----------

    static void testBillTax() {
        Bill bill = new Bill("B1", sampleAppointment()); // fee 1000, tax 18%
        check("Bill base amount = doctor's fee", approx(bill.calculateBaseAmount(), 1000.0));
        check("Bill tax = 18% of base", approx(bill.calculateTax(), 180.0));
        check("Bill total = base + tax", approx(bill.calculateTotal(), 1180.0));
        check("New bill is unpaid", !bill.isPaid());
        bill.markPaid();
        check("markPaid() marks the bill paid", bill.isPaid());
        check("Bill without appointment is rejected", throwsInvalidData(() -> new Bill("B2", null)));
    }

    static void testEmergencyBillOverriding() {
        // Declared type is Payable/Bill; the runtime type decides which method runs.
        Payable standard = new Bill("B3", sampleAppointment());
        Payable emergency = new EmergencyBill("B4", sampleAppointment());
        check("Emergency base = fee + 25% surcharge", approx(emergency.calculateBaseAmount(), 1250.0));
        check("Emergency total = 1250 + 18% tax", approx(emergency.calculateTotal(), 1475.0));
        check("Standard bill text has no surcharge line", !standard.generateBill().contains("Emergency fee"));
        check("Emergency bill text has surcharge line (dynamic dispatch)",
                emergency.generateBill().contains("Emergency fee"));
    }

    static void testBillFeeIsCaptured() {
        Appointment a = sampleAppointment();
        Bill bill = new Bill("B5", a);
        a.getDoctor().setConsultationFee(2000);
        check("Later fee change does not alter an existing bill", approx(bill.calculateBaseAmount(), 1000.0));
    }

    // ---------- BillSummary ----------

    static void testBillSummarySnapshot() {
        Bill bill = new Bill("B6", sampleAppointment());
        BillSummary summary = BillSummary.from(bill);
        check("Summary copies bill ID", "B6".equals(summary.getBillId()));
        check("Summary copies patient name", "Ravi Kumar".equals(summary.getPatientName()));
        check("Summary total matches bill total", approx(summary.getTotal(), 1180.0));
        check("Summary tax matches bill tax", approx(summary.getTax(), 180.0));

        bill.markPaid();
        check("Summary does not change when the bill changes later", !summary.isPaid());
        check("A new summary reflects the new state", BillSummary.from(bill).isPaid());
        check("Two summaries of the same state are equal",
                BillSummary.from(bill).equals(BillSummary.from(bill)));
    }

    static void testBillSummaryIsImmutable() {
        Class<BillSummary> c = BillSummary.class;
        check("BillSummary class is final", Modifier.isFinal(c.getModifiers()));

        boolean allFieldsPrivateFinal = true;
        for (Field f : c.getDeclaredFields()) {
            int m = f.getModifiers();
            if (!Modifier.isPrivate(m) || !Modifier.isFinal(m)) {
                allFieldsPrivateFinal = false;
            }
        }
        check("All BillSummary fields are private final", allFieldsPrivateFinal);

        boolean hasSetter = false;
        for (Method method : c.getDeclaredMethods()) {
            if (method.getName().startsWith("set")) {
                hasSetter = true;
            }
        }
        check("BillSummary has no setters", !hasSetter);
    }

    // ---------- BillingService ----------

    static void testBillingServiceGenerate() {
        BillingService billing = new BillingService();
        Appointment a = sampleAppointment();
        Bill bill = billing.generateBill(a);
        check("generateBill() returns a stored bill", billing.getBill(bill.getId()).isPresent());
        check("Bill is found by appointment ID", billing.getBillForAppointment("A1").isPresent());
        check("Generated bill applies tax", approx(bill.calculateTotal(), 1180.0));
        check("Bill IDs use the B prefix", bill.getId().startsWith("B"));

        Bill emergency = billing.generateBill(new Appointment("A9", sampleDoctor(), samplePatient(),
                LocalDateTime.now().plusDays(2), "Accident"), BillType.EMERGENCY, BillingPlan.STANDARD);
        check("Overloaded generateBill(type, plan) creates an EmergencyBill", emergency instanceof EmergencyBill);
        check("Service lists both bills", billing.getAllBills().size() == 2);
        check("Service lists both summaries", billing.getAllBillSummaries().size() == 2);
    }

    static void testBillingServiceRules() {
        BillingService billing = new BillingService();
        Appointment a = sampleAppointment();
        billing.generateBill(a);
        check("Same appointment cannot be billed twice", throwsInvalidData(() -> billing.generateBill(a)));

        Appointment cancelled = new Appointment("A5", sampleDoctor(), samplePatient(),
                LocalDateTime.now().plusDays(1), "x");
        cancelled.setStatus(AppointmentStatus.CANCELLED);
        check("Cancelled appointment cannot be billed", throwsInvalidData(() -> billing.generateBill(cancelled)));
        check("Null appointment cannot be billed", throwsInvalidData(() -> billing.generateBill(null)));
        check("Unknown bill ID returns empty", billing.getBill("B999").isEmpty());
    }

    static void testBillingServicePayment() {
        BillingService billing = new BillingService();
        Bill bill = billing.generateBill(sampleAppointment());
        BillSummary before = billing.getBillSummary(bill.getId()).orElseThrow();
        billing.markPaid(bill.getId());
        check("markPaid() marks the stored bill paid", billing.getBill(bill.getId()).orElseThrow().isPaid());
        check("Earlier summary stays UNPAID (immutable snapshot)", !before.isPaid());
        check("Paying twice is rejected", throwsInvalidData(() -> billing.markPaid(bill.getId())));
        check("Paying an unknown bill is rejected", throwsInvalidData(() -> billing.markPaid("B999")));
    }

    // ---------- AppointmentService ----------

    static void testAppointmentServiceCreateAndView() {
        AppointmentService service = new AppointmentService();
        Doctor d = sampleDoctor();
        Patient p = samplePatient();
        Appointment a = service.createAppointment(d, p, LocalDateTime.now().plusDays(1), "Checkup");
        check("Created appointment gets an A-prefixed ID", a.getId().startsWith("A"));
        check("Created appointment is PENDING", a.getStatus() == AppointmentStatus.PENDING);
        try {
            check("getAppointment() finds it by ID", service.getAppointment(a.getId()) == a);
        } catch (AppointmentNotFoundException e) {
            check("getAppointment() finds it by ID", false);
        }
        check("Listed for its doctor", service.getAppointmentsForDoctor("D1").size() == 1);
        check("Listed for its patient", service.getAppointmentsForPatient("P1").size() == 1);
        check("Not listed for another doctor", service.getAppointmentsForDoctor("D2").isEmpty());

        boolean notFound = false;
        try {
            service.getAppointment("A999");
        } catch (AppointmentNotFoundException e) {
            notFound = true;
        }
        check("Unknown ID throws AppointmentNotFoundException", notFound);
    }

    static void testAppointmentServiceRules() {
        AppointmentService service = new AppointmentService();
        Doctor d = sampleDoctor();
        LocalDateTime slot = LocalDateTime.now().plusDays(1).withNano(0);
        service.createAppointment(d, samplePatient(), slot, "First");
        check("Doctor cannot be double-booked at the same time", throwsInvalidData(() ->
                service.createAppointment(d, new Patient("P2", "Meena", 40, "9000000002"), slot, "Second")));
        check("Past time is rejected", throwsInvalidData(() ->
                service.createAppointment(d, samplePatient(), LocalDateTime.now().minusHours(1), "Late")));
        check("Missing patient is rejected", throwsInvalidData(() ->
                service.createAppointment(d, null, LocalDateTime.now().plusDays(3), "x")));
    }

    static void testAppointmentServiceStatusFlow() {
        AppointmentService service = new AppointmentService();
        Doctor d = sampleDoctor();
        LocalDateTime slot = LocalDateTime.now().plusDays(1).withNano(0);
        try {
            Appointment a = service.createAppointment(d, samplePatient(), slot, "Flow");
            check("Completing a PENDING appointment is rejected",
                    throwsInvalidData(() -> completeQuietly(service, a.getId())));
            service.confirmAppointment(a.getId());
            check("confirm: PENDING -> CONFIRMED", a.getStatus() == AppointmentStatus.CONFIRMED);
            service.cancelAppointment(a.getId());
            check("cancel: CONFIRMED -> CANCELLED", a.getStatus() == AppointmentStatus.CANCELLED);
            check("Cancelling twice is rejected",
                    throwsInvalidData(() -> cancelQuietly(service, a.getId())));

            Appointment rebooked = service.createAppointment(d, samplePatient(), slot, "Rebook");
            check("Cancelled slot can be booked again", rebooked.getStatus() == AppointmentStatus.PENDING);
            service.confirmAppointment(rebooked.getId());
            service.completeAppointment(rebooked.getId());
            check("complete: CONFIRMED -> COMPLETED", rebooked.getStatus() == AppointmentStatus.COMPLETED);
            check("Completed appointment cannot be cancelled",
                    throwsInvalidData(() -> cancelQuietly(service, rebooked.getId())));
        } catch (AppointmentNotFoundException e) {
            check("Status flow ran without AppointmentNotFoundException", false);
        }
    }

    // ---------- Analytics ----------

    static List<Doctor> sampleDoctors() {
        return List.of(
                new Doctor("D1", "Asha Rao", 45, "9000000011", Specialization.CARDIOLOGIST, 1000),
                new Doctor("D2", "Vikram Shah", 50, "9000000012", Specialization.CARDIOLOGIST, 1500),
                new Doctor("D3", "Neha Iyer", 38, "9000000013", Specialization.DERMATOLOGIST, 800),
                new Doctor("D4", "Anil Mehta", 41, "9000000014", Specialization.PEDIATRICIAN, 700));
    }

    static void testAnalyticsDoctors() {
        AnalyticsService analytics = new AnalyticsService();
        List<Doctor> doctors = sampleDoctors();

        List<Doctor> cardio = analytics.filterDoctorsBySpecialization(doctors, Specialization.CARDIOLOGIST);
        check("Filter finds 2 cardiologists", cardio.size() == 2);
        check("Filtered doctors are sorted by name", "Asha Rao".equals(cardio.get(0).getName()));
        check("Filter with no match returns empty",
                analytics.filterDoctorsBySpecialization(doctors, Specialization.ENT).isEmpty());

        check("Average fee = (1000+1500+800+700)/4 = 1000", approx(analytics.averageConsultationFee(doctors), 1000.0));
        check("Average fee of no doctors = 0", approx(analytics.averageConsultationFee(List.of()), 0.0));

        Map<Specialization, Double> bySpec = analytics.averageFeeBySpecialization(doctors);
        check("Average cardiologist fee = 1250", approx(bySpec.get(Specialization.CARDIOLOGIST), 1250.0));
        check("Specializations without doctors are absent", !bySpec.containsKey(Specialization.ENT));
    }

    static void testAnalyticsAppointments() {
        AnalyticsService analytics = new AnalyticsService();
        List<Doctor> doctors = sampleDoctors();
        AppointmentService service = new AppointmentService();
        LocalDateTime base = LocalDateTime.now().plusDays(1).withNano(0);
        service.createAppointment(doctors.get(0), samplePatient(), base, "a");
        service.createAppointment(doctors.get(0), samplePatient(), base.plusHours(1), "b");
        service.createAppointment(doctors.get(2), samplePatient(), base, "c");
        Appointment cancelled = service.createAppointment(doctors.get(2), samplePatient(), base.plusHours(2), "d");
        try {
            service.cancelAppointment(cancelled.getId());
        } catch (AppointmentNotFoundException e) {
            check("Cancel during analytics setup", false);
        }

        Map<String, Long> perDoctor = analytics.appointmentsPerDoctor(service.getAllAppointments());
        check("Dr. Asha Rao has 2 appointments", perDoctor.get("Dr. Asha Rao (D1)") == 2L);
        check("Cancelled appointments are not counted", perDoctor.get("Dr. Neha Iyer (D3)") == 1L);
        check("Doctors without appointments are absent", perDoctor.size() == 2);

        Map<AppointmentStatus, Long> byStatus = analytics.appointmentsByStatus(service.getAllAppointments());
        check("3 PENDING appointments", byStatus.get(AppointmentStatus.PENDING) == 3L);
        check("1 CANCELLED appointment", byStatus.get(AppointmentStatus.CANCELLED) == 1L);
        check("Cancellation rate: 1 of 4 is 25%", analytics.cancellationRate(service.getAllAppointments()) == 25);

        Bill paid = new Bill("B1", sampleAppointment()); // total 1180
        paid.markPaid();
        Bill unpaid = new Bill("B2", sampleAppointment());
        check("Revenue counts paid bills only", approx(analytics.totalRevenue(List.of(paid, unpaid)), 1180));
    }

    static void completeQuietly(AppointmentService s, String id) {
        try {
            s.completeAppointment(id);
        } catch (AppointmentNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    static void cancelQuietly(AppointmentService s, String id) {
        try {
            s.cancelAppointment(id);
        } catch (AppointmentNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean approx(double actual, double expected) {
        return Math.abs(actual - expected) < 0.001;
    }

    static boolean throwsInvalidData(Runnable action) {
        try {
            action.run();
            return false;
        } catch (InvalidDataException e) {
            return true;
        }
    }

    // ---------- Validator / DateUtil ----------

    static void testValidator() {
        check("Blank name is rejected", throwsInvalidData(() -> Validator.validateName("  ")));
        check("Name with digits is rejected", throwsInvalidData(() -> Validator.validateName("R2D2")));
        check("Name is trimmed", "Ravi".equals(Validator.validateName(" Ravi ")));
        check("Ages 0 and 120 are accepted", Validator.validateAge(0) == 0 && Validator.validateAge(120) == 120);
        check("Age -1 is rejected", throwsInvalidData(() -> Validator.validateAge(-1)));
        check("Age 121 is rejected", throwsInvalidData(() -> Validator.validateAge(121)));
        check("9-digit phone is rejected", throwsInvalidData(() -> Validator.validatePhone("987654321")));
        check("Negative and NaN fees are rejected", throwsInvalidData(() -> Validator.validateFee(-1))
                && throwsInvalidData(() -> Validator.validateFee(Double.NaN)));
        check("Setters validate too", throwsInvalidData(() -> samplePatient().setAge(500)));
        try {
            Validator.parseInt("abc", "Age");
            check("parseInt(abc) is rejected", false);
        } catch (InvalidDataException e) {
            check("Exception chaining keeps the NumberFormatException", e.getCause() instanceof NumberFormatException);
        }
    }

    static void testDateUtil() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 15, 10, 30);
        check("Date/time parses", DateUtil.parseDateTime("15-12-2026 10:30").equals(time));
        check("Date/time formats", "15-12-2026 10:30".equals(DateUtil.format(time)));
        check("Impossible date 31-02-2026 is rejected",
                throwsInvalidData(() -> DateUtil.parseDateTime("31-02-2026 10:00")));
    }

    static void testCasting() {
        int fee = 999;
        double widened = fee; // implicit widening int -> double
        check("Widening int to double needs no cast", widened == 999.0);
        check("Narrowing (int) 999.99 truncates to 999", (int) 999.99 == 999);
        check("Money is rounded, not truncated", MoneyUtil.round(179.996) == 180.0);
        check("1 of 3 is 33% (double cast avoids integer division)", MoneyUtil.percentage(1, 3) == 33);
        check("Percentage of nothing is 0, not an error", MoneyUtil.percentage(0, 0) == 0);
    }

    // ---------- DoctorService / PatientService ----------

    static void testDoctorCrudAndSearch() {
        DoctorService service = new DoctorService();
        Doctor asha = service.addDoctor("Asha Rao", 45, "9000000011", Specialization.CARDIOLOGIST, 1000);
        Doctor neha = service.addDoctor("Neha Iyer", 38, "9000000012", Specialization.DERMATOLOGIST, 800);
        check("Create: two doctors with different IDs", service.count() == 2 && !asha.getId().equals(neha.getId()));
        check("Read: found by ID", service.getDoctorById(asha.getId()).orElseThrow() == asha);
        service.updateDoctor(asha.getId(), "Asha Rao", 46, "9000000011", Specialization.CARDIOLOGIST, 1200);
        check("Update: age and fee changed", asha.getAge() == 46 && approx(asha.getConsultationFee(), 1200));
        check("Update with a bad value is rejected", throwsInvalidData(() ->
                service.updateDoctor(asha.getId(), "New Name", 46, "bad", Specialization.ENT, 1)));
        check("A rejected update changes nothing", "Asha Rao".equals(asha.getName()));
        check("Update of unknown ID is rejected", throwsInvalidData(() -> service.updateConsultationFee("D999999", 1)));
        check("Search by keyword ignores case", service.searchByKeyword("DERMA").equals(List.of(neha)));
        check("Search by specialization",
                service.searchBySpecialization(Specialization.CARDIOLOGIST).equals(List.of(asha)));
        check("Sorted by fee", service.getAllDoctors(Doctor.BY_FEE).get(0) == neha);
        check("Delete: removed once, then false",
                service.deleteDoctor(neha.getId()) && !service.deleteDoctor(neha.getId()));
    }

    static void testPatientCrudAndOverloadedSearch() {
        PatientService service = new PatientService();
        Patient ravi = service.addPatient("Ravi Kumar", 30, "9000000021");
        Patient meena = service.addPatient("Meena Joshi", 67, "9000000022");
        IdGenerator.getInstance().reset();
        check("Invalid patient is rejected", throwsInvalidData(() -> service.addPatient("Bad", 999, "9000000024")));
        check("Rejected input does not use up an ID", "P1".equals(IdGenerator.getInstance().nextPatientId()));
        check("searchPatient(String id)", service.searchPatient(ravi.getId()).orElseThrow() == ravi);
        check("searchPatient(String name, boolean partial)", service.searchPatient("kum", true).equals(List.of(ravi)));
        check("searchPatient(int age)", service.searchPatient(67).equals(List.of(meena)));
        check("searchPatient(int min, int max)", service.searchPatient(20, 70).size() == 2);
        check("Reversed age range is rejected", throwsInvalidData(() -> service.searchPatient(70, 20)));
        service.updatePatient(ravi.getId(), "Ravi Verma", 31, "9000000023");
        check("Update: name changed", "Ravi Verma".equals(ravi.getName()));
        check("Delete: patient is gone",
                service.deletePatient(ravi.getId()) && service.searchPatient(ravi.getId()).isEmpty());
    }

    // ---------- DataStore ----------

    static void testDataStore() {
        DataStore<Doctor> store = new DataStore<>();
        sampleDoctors().forEach(store::save);
        Iterator<Doctor> iterator = store.iterator();
        check("Iterator keeps insertion order", "D1".equals(iterator.next().getId()));
        int seen = 0;
        for (Doctor d : store) {
            store.delete(d.getId());
            seen++;
        }
        check("Deleting while looping is safe (snapshot iterator)", seen == 4 && store.size() == 0);

        store.save(sampleDoctor());
        store.save(sampleDoctor());
        check("Same ID is stored once", store.size() == 1);
        check("equals/hashCode: same ID means equal", sampleDoctor().equals(sampleDoctor())
                && sampleDoctor().hashCode() == sampleDoctor().hashCode());
        check("A doctor never equals a patient with the same ID",
                !new Doctor("X1", "Same", 40, "9000000031", Specialization.ENT, 1)
                        .equals(new Patient("X1", "Same", 40, "9000000031")));
    }

    // ---------- Singleton and concurrency ----------

    static void testSingletons() {
        check("AppConfig (eager) has one instance", AppConfig.getInstance() == AppConfig.getInstance());
        check("IdGenerator (lazy) has one instance", IdGenerator.getInstance() == IdGenerator.getInstance());
    }

    static void testConcurrentIds() throws InterruptedException {
        Set<String> ids = ConcurrentHashMap.newKeySet();
        runInThreads(8, () -> {
            for (int i = 0; i < 1000; i++) {
                ids.add(IdGenerator.getInstance().nextPatientId());
            }
        });
        check("8 threads x 1000 IDs gives 8000 unique IDs", ids.size() == 8000);
    }

    static void testConcurrentBooking() throws InterruptedException {
        AppointmentService service = new AppointmentService();
        LocalDateTime slot = LocalDateTime.now().plusDays(2);
        AtomicInteger booked = new AtomicInteger();
        runInThreads(8, () -> {
            try {
                service.createAppointment(sampleDoctor(), samplePatient(), slot, "race");
                booked.incrementAndGet();
            } catch (InvalidDataException e) {
                // expected for every thread but one
            }
        });
        check("8 threads booking one slot: exactly 1 succeeds",
                booked.get() == 1 && service.getAllAppointments().size() == 1);
    }

    /** Starts all threads together and waits for them to finish. */
    static void runInThreads(int count, Runnable task) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Thread t = new Thread(() -> {
                try {
                    start.await();
                    task.run();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            t.start();
            threads.add(t);
        }
        start.countDown();
        for (Thread t : threads) {
            t.join();
        }
    }

    // ---------- Factory and Strategy ----------

    static void testBillFactory() {
        Appointment a = sampleAppointment(); // fee 1000
        Bill standard = BillFactory.createBill(BillType.CONSULTATION, "B1", a, BillingPlan.STANDARD);
        Bill emergency = BillFactory.createBill(BillType.EMERGENCY, "B2", a, BillingPlan.STANDARD);
        Bill followUp = BillFactory.createBill(BillType.FOLLOW_UP, "B3", a, BillingPlan.STANDARD);
        check("Factory creates the class for each type", standard.getClass() == Bill.class
                && emergency instanceof EmergencyBill && followUp instanceof FollowUpBill);
        check("Follow-up total = 500 + 18% tax", approx(followUp.calculateTotal(), 590));
        check("generateBill() is overridden by each subclass", emergency.generateBill().startsWith("*** EMERGENCY")
                && followUp.generateBill().contains("normal fee: 1000.00")
                && standard.generateBill().startsWith("---"));
    }

    static void testBillingPlans() {
        Appointment a = sampleAppointment(); // fee 1000, patient aged 30
        check("Insurance pays half: 500 + 18% tax",
                approx(new Bill("B1", a, BillingPlan.INSURANCE).calculateTotal(), 590));
        check("Senior discount: 800 + 18% tax",
                approx(new Bill("B2", a, BillingPlan.SENIOR_CITIZEN).calculateTotal(), 944));
        check("Strategy and type combine: emergency 1250, insured 625",
                approx(new EmergencyBill("B3", a, BillingPlan.INSURANCE).calculateBaseAmount(), 625));
        check("Senior plan is refused for a 30-year-old", throwsInvalidData(() ->
                new BillingService().generateBill(a, BillType.CONSULTATION, BillingPlan.SENIOR_CITIZEN)));
        a.getPatient().setAge(60);
        check("Senior plan is accepted at 60", approx(new BillingService()
                .generateBill(a, BillType.CONSULTATION, BillingPlan.SENIOR_CITIZEN).calculateTotal(), 944));
    }

    // ---------- Observer and reminders ----------

    static void testObserver() throws AppointmentNotFoundException {
        AppointmentService service = new AppointmentService();
        List<AppointmentEvent> events = new ArrayList<>();
        AppointmentObserver observer = (event, appointment) -> events.add(event);
        service.addObserver(observer);
        Appointment a = service.createAppointment(sampleDoctor(), samplePatient(), LocalDateTime.now().plusDays(3), "x");
        service.confirmAppointment(a.getId());
        service.cancelAppointment(a.getId());
        check("Observer sees CREATED, CONFIRMED, CANCELLED in order", events.equals(List.of(
                AppointmentEvent.CREATED, AppointmentEvent.CONFIRMED, AppointmentEvent.CANCELLED)));
        service.removeObserver(observer);
        service.createAppointment(sampleDoctor(), samplePatient(), LocalDateTime.now().plusDays(4), "x");
        check("Removed observer is not called", events.size() == 3);
    }

    static void testReminders() throws InterruptedException {
        AppointmentService service = new AppointmentService();
        service.createAppointment(sampleDoctor(), samplePatient(), LocalDateTime.now().plusHours(2), "soon");
        service.createAppointment(sampleDoctor(), samplePatient(), LocalDateTime.now().plusDays(5), "later");
        ReminderService reminders = new ReminderService(service);
        check("Only the appointment within 24 hours is due", reminders.sendDueReminders() == 1);
        check("The same reminder is not sent twice", reminders.sendDueReminders() == 0);

        CountDownLatch reminded = new CountDownLatch(1);
        service.addObserver((event, appointment) -> {
            if (event == AppointmentEvent.REMINDER) {
                reminded.countDown();
            }
        });
        ReminderService timed = new ReminderService(service);
        timed.start(50);
        check("TimerTask sends the reminder in the background", reminded.await(5, TimeUnit.SECONDS));
        timed.stop();
    }

    // ---------- AI helper ----------

    static void testSymptomRules() {
        check("Chest pain -> cardiologist",
                AIHelper.recommendSpecialization("Severe CHEST PAIN") == Specialization.CARDIOLOGIST);
        check("'ear' is not found inside 'heart'",
                AIHelper.recommendSpecialization("heart problem") == Specialization.CARDIOLOGIST);
        check("Specialist wins a tie: fever and rashes -> dermatologist",
                AIHelper.recommendSpecialization("fever and rashes") == Specialization.DERMATOLOGIST);
        check("Unknown symptoms -> general physician",
                AIHelper.recommendSpecialization("feeling odd") == Specialization.GENERAL_PHYSICIAN);
        check("Recommended doctors are cheapest first",
                "D1".equals(AIHelper.recommendDoctors("palpitations", sampleDoctors()).get(0).getId()));
    }

    static void testSlotSuggestions() {
        Doctor d = sampleDoctor();
        LocalDateTime monday = LocalDateTime.of(2030, 1, 7, 8, 0); // a Monday, before opening
        Appointment nine = new Appointment("A1", d, samplePatient(), monday.withHour(9), "x");
        List<LocalDateTime> slots = AIHelper.suggestSlots(d, List.of(nine), monday, 2);
        check("Booked 09:00 is skipped; 09:30 and 10:00 are offered",
                slots.equals(List.of(monday.withHour(9).withMinute(30), monday.withHour(10))));
        nine.setStatus(AppointmentStatus.CANCELLED);
        check("A cancelled appointment frees its slot",
                AIHelper.suggestSlots(d, List.of(nine), monday, 1).get(0).equals(monday.withHour(9)));
        LocalDateTime saturdayEvening = LocalDateTime.of(2030, 1, 5, 18, 0);
        check("After closing on Saturday, Sunday is skipped",
                AIHelper.suggestSlots(d, List.of(), saturdayEvening, 1).get(0).equals(monday.withHour(9)));

        AppointmentService service = new AppointmentService();
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        service.createAppointment(d, samplePatient(), start, "x");
        check("An overlapping time (15 minutes later) is refused", throwsInvalidData(() ->
                service.createAppointment(d, samplePatient(), start.plusMinutes(15), "x")));
        check("The next slot (30 minutes later) is accepted",
                service.createAppointment(d, samplePatient(), start.plusMinutes(30), "x") != null);
    }

    // ---------- Persistence ----------

    /** A small clinic with its own stores, saving to the given directory. */
    static class Clinic {
        final DataStore<Doctor> doctors = new DataStore<>();
        final DataStore<Patient> patients = new DataStore<>();
        final DataStore<Appointment> appointments = new DataStore<>();
        final DataStore<Bill> bills = new DataStore<>();
        final PersistenceService persistence;

        Clinic(Path directory) {
            persistence = new PersistenceService(directory, doctors, patients, appointments, bills);
        }

        void fill() {
            Appointment a = sampleAppointment();
            a.setStatus(AppointmentStatus.COMPLETED);
            doctors.save(a.getDoctor());
            patients.save(a.getPatient());
            appointments.save(a);
            Bill bill = new EmergencyBill("B1", a, BillingPlan.INSURANCE);
            bill.markPaid();
            a.getDoctor().setConsultationFee(3000); // the bill must keep its original fee of 1000
            bills.save(bill);
        }
    }

    static void checkSameData(String label, Clinic original, Clinic loaded) {
        Doctor d = loaded.doctors.findById("D1").orElseThrow();
        Patient p = loaded.patients.findById("P1").orElseThrow();
        Appointment a = loaded.appointments.findById("A1").orElseThrow();
        Bill b = loaded.bills.findById("B1").orElseThrow();
        check(label + ": doctor", d.getSummary().equals(original.doctors.findById("D1").orElseThrow().getSummary()));
        check(label + ": patient with history", "Ravi Kumar".equals(p.getName())
                && p.getMedicalHistory().equals(List.of("Asthma")));
        check(label + ": appointment linked to the same doctor and patient objects",
                a.getDoctor() == d && a.getPatient() == p && a.getStatus() == AppointmentStatus.COMPLETED);
        check(label + ": bill keeps type, plan, fee, paid status and time",
                BillSummary.from(b).equals(BillSummary.from(original.bills.findById("B1").orElseThrow())));
    }

    static void testCsvRoundTrip() throws IOException {
        withTempDirectory(dir -> {
            Clinic original = new Clinic(dir);
            check("Nothing saved yet", !original.persistence.hasSavedData());
            original.fill();
            original.persistence.saveAll();
            Clinic loaded = new Clinic(dir);
            check("CSV loads without problems", loaded.persistence.loadAll().isEmpty());
            checkSameData("CSV", original, loaded);

            IdGenerator.getInstance().reset();
            loaded.persistence.loadAll();
            check("New IDs continue after loaded ones", "D2".equals(IdGenerator.getInstance().nextDoctorId()));
        });
    }

    static void testCsvBadRows() throws IOException {
        withTempDirectory(dir -> {
            Files.writeString(dir.resolve("doctors.csv"), "id,name,age,phone,specialization,consultationFee\n"
                    + "D1,Asha Rao,45,9876543210,CARDIOLOGIST,1000\n"
                    + "D1,Copy,45,9876543210,ENT,1000\n"
                    + "D2,Too Old,999,9876543210,ENT,1000\n"
                    + "D3,short row\n");
            Files.writeString(dir.resolve("appointments.csv"), "id,doctorId,patientId,time,status,reason\n"
                    + "A1,D1,P404,15-12-2030 10:00,PENDING,x\n");
            Clinic clinic = new Clinic(dir);
            List<String> problems = clinic.persistence.loadAll();
            check("Good row loads; duplicate, invalid, short and orphan rows are reported",
                    clinic.doctors.size() == 1 && clinic.appointments.size() == 0 && problems.size() == 4);
        });
    }

    static void testBackup() throws IOException {
        withTempDirectory(dir -> {
            Clinic original = new Clinic(dir);
            original.fill();
            check("Restoring a missing backup is rejected", throwsInvalidData(original.persistence::restore));
            Path file = original.persistence.backup();
            Clinic restored = new Clinic(dir);
            restored.persistence.restore();
            checkSameData("Serialization", original, restored);

            Files.writeString(file, "not a backup");
            check("A damaged backup is rejected", throwsInvalidData(restored.persistence::restore));
            check("A failed restore keeps the data in memory", restored.doctors.size() == 1);
        });
    }

    interface DirectoryTest {
        void run(Path directory) throws IOException;
    }

    /** Runs a test in its own temporary directory, so tests never touch the real data folder. */
    static void withTempDirectory(DirectoryTest test) throws IOException {
        Path directory = Files.createTempDirectory("meditrack-test");
        try {
            test.run(directory);
        } finally {
            try (var files = Files.list(directory)) {
                for (Path file : (Iterable<Path>) files::iterator) {
                    Files.delete(file);
                }
            }
            Files.delete(directory);
        }
    }

    // ---------- framework ----------

    static void section(String title) {
        System.out.println("\n-- " + title + " --");
    }

    static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }
}
